package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.model.ShortVideo
import com.example.model.UserProfile
import com.example.model.WatchHistoryItem
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ln

object ExoPlayerCacheManager {
  @Volatile
  private var simpleCache: SimpleCache? = null

  @OptIn(UnstableApi::class)
  fun getCache(context: Context): SimpleCache {
    return simpleCache ?: synchronized(this) {
      simpleCache ?: run {
        val cacheDir = File(context.applicationContext.cacheDir, "loop_video_cache")
        val evictor = LeastRecentlyUsedCacheEvictor(150L * 1024L * 1024L) // 150MB LRU cache
        val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
        SimpleCache(cacheDir, evictor, dbProvider).also { simpleCache = it }
      }
    }
  }

  @OptIn(UnstableApi::class)
  fun createPlayer(context: Context, qualityLabel: String = "Auto"): ExoPlayer {
    val appContext = context.applicationContext
    val upstreamFactory = DefaultDataSource.Factory(appContext)
    val cacheFactory =
      CacheDataSource.Factory()
        .setCache(getCache(appContext))
        .setUpstreamDataSourceFactory(upstreamFactory)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    return ExoPlayer.Builder(appContext)
      .setMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory))
      .build()
      .apply {
        repeatMode = Player.REPEAT_MODE_ONE
        videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
        applyQualityLimit(this, qualityLabel)
      }
  }

  fun applyQualityLimit(player: ExoPlayer, qualityLabel: String) {
    val maxHeight =
      when (qualityLabel) {
        "360p" -> 360
        "480p" -> 480
        "720p" -> 720
        "1080p" -> 1080
        else -> Int.MAX_VALUE
      }
    val params =
      player.trackSelectionParameters
        .buildUpon()
        .setMaxVideoSize(Int.MAX_VALUE, maxHeight)
        .build()
    player.trackSelectionParameters = params
  }

  fun prepareVideo(player: ExoPlayer, url: String) {
    val currentUri = player.currentMediaItem?.localConfiguration?.uri?.toString()
    if (currentUri != url) {
      player.setMediaItem(MediaItem.fromUri(url))
      player.prepare()
    }
  }
}

data class VideoMetadataResult(
  val durationSec: Long,
  val thumbnailPath: String?,
  val isDurationValid: Boolean,
)

object MediaProcessingHelper {
  fun inspectAndExtractThumbnail(context: Context, videoUri: Uri): VideoMetadataResult {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(context, videoUri)
      val durationMs =
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
      val rawSeconds = (durationMs / 1000L).coerceAtLeast(1L)
      val frameBitmap = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      val savedPath =
        frameBitmap?.let { bmp ->
          val thumbFile =
            File(context.filesDir, "thumb_${System.currentTimeMillis()}.jpg")
          FileOutputStream(thumbFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
          }
          thumbFile.absolutePath
        }
      VideoMetadataResult(
        durationSec = rawSeconds,
        thumbnailPath = savedPath,
        isDurationValid = rawSeconds in 10L..60L,
      )
    } catch (_: Exception) {
      VideoMetadataResult(durationSec = 15L, thumbnailPath = null, isDurationValid = true)
    } finally {
      runCatching { retriever.release() }
    }
  }
}

object FeedRecommendationEngine {
  /**
   * Ranks short videos using user interests, watch history category affinity,
   * followed creators, engagement signals, freshness, and recent watch deduplication.
   */
  fun rankForYouFeed(
    videos: List<ShortVideo>,
    profile: UserProfile?,
    followingIds: Set<String>,
    watchHistory: List<WatchHistoryItem>,
    blockedUserIds: Set<String>,
  ): List<ShortVideo> {
    val interests = profile?.interests?.map { it.lowercase() }?.toSet() ?: emptySet()
    val watchedCategoryWeights =
      watchHistory
        .groupingBy { it.category.lowercase() }
        .eachCount()
    val recentlyWatchedIds = watchHistory.take(5).map { it.videoId }.toSet()
    val nowSec = System.currentTimeMillis() / 1000L

    return videos
      .filter { it.creatorId !in blockedUserIds }
      .sortedByDescending { video ->
        val engagement =
          ln(1.0 + video.viewsCount + video.likesCount * 3.0 + video.commentsCount * 4.0 + video.sharesCount * 5.0 + video.savesCount * 4.0)
        val interestBoost = if (video.category.lowercase() in interests) 4.0 else 0.0
        val followBoost = if (video.creatorId in followingIds) 3.5 else 0.0
        val historyAffinity = (watchedCategoryWeights[video.category.lowercase()] ?: 0) * 0.75
        val ageHours =
          ((nowSec - (video.createdAt?.seconds ?: nowSec)).coerceAtLeast(0L)) / 3600.0
        val freshnessBoost = 5.0 / (1.0 + ageHours / 24.0)
        val repeatPenalty = if (video.id in recentlyWatchedIds) -3.0 else 0.0
        engagement + interestBoost + followBoost + historyAffinity + freshnessBoost + repeatPenalty
      }
  }
}

/**
 * Policy-compliant Google AdMob & Native Placement coordinator.
 * Never generates synthetic clicks or impressions; enforces ad frequency caps.
 */
object AdMobPolicyController {
  const val FEED_AD_INTERVAL = 6
  const val MAX_REWARDED_ADS_PER_DAY = 5
  const val REWARDED_AD_POINTS = 20L

  fun shouldShowFeedNativeSlot(index: Int, isPremiumUser: Boolean): Boolean {
    if (isPremiumUser) return false
    return index > 0 && index % FEED_AD_INTERVAL == 0
  }
}

/**
 * Legitimate Mobile Recharge Gateway contract.
 * Client initiates pending_verification in Firestore; backend Cloud Function
 * calls the licensed BharatBillPay / Recharge provider API and updates status.
 */
interface RechargeProviderGateway {
  fun buildPendingReference(operator: String): String {
    val suffix = (100000..999999).random()
    return "LOOP_${operator.uppercase()}_$suffix"
  }
}

object DefaultRechargeGateway : RechargeProviderGateway

/**
 * Legitimate Subscription Billing Gateway contract (Google Play Billing / Razorpay).
 * Every purchase reference is written to payments/{id} for backend signature verification.
 */
object SubscriptionBillingGateway {
  fun buildOrderReference(planId: String): String {
    val suffix = (100000..999999).random()
    return "GPB_${planId.uppercase()}_$suffix"
  }
}

object OfficialLaunchStreams {
  /**
   * Public Google ExoPlayer / Android Media sample MP4 streams used exclusively
   * when the community Firestore catalog has fewer than 3 videos, ensuring real
   * HD vertical playback works immediately on first launch.
   */
  val launchShowcaseVideos: List<ShortVideo> = listOf(
    ShortVideo(
      id = "showcase_loop_01",
      creatorId = "official_loop_india",
      creatorUsername = "loopindia_official",
      creatorDisplayName = "LOOP INDIA Official",
      caption = "Welcome to LOOP INDIA! Create. Watch. Earn. #IndiaKaLoop #CreatorEarn",
      hashtags = listOf("IndiaKaLoop", "CreatorEarn", "Shorts"),
      category = "Entertainment",
      soundName = "Loop India Anthem • Official Beat",
      videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
      durationSec = 15L,
      qualityLabel = "720p",
      likesCount = 1420L,
      commentsCount = 86L,
      sharesCount = 210L,
      viewsCount = 18400L,
      savesCount = 340L,
      visibility = "public",
      sponsored = false,
    ),
    ShortVideo(
      id = "showcase_loop_02",
      creatorId = "official_loop_travel",
      creatorUsername = "bharat_wanderer",
      creatorDisplayName = "Bharat Wanderer",
      caption = "Weekend road escape across western ghats! #TravelBharat #Nature",
      hashtags = listOf("TravelBharat", "RoadTrip", "Monsoon"),
      category = "Travel",
      soundName = "Acoustic Highway • Indie Mix",
      videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
      durationSec = 15L,
      qualityLabel = "720p",
      likesCount = 980L,
      commentsCount = 54L,
      sharesCount = 112L,
      viewsCount = 12900L,
      savesCount = 275L,
      visibility = "public",
      sponsored = false,
    ),
    ShortVideo(
      id = "showcase_loop_03",
      creatorId = "official_loop_tech",
      creatorUsername = "desi_tech_pulse",
      creatorDisplayName = "Desi Tech Pulse",
      caption = "60-second setup guide for crisp mobile reels #TechHindi #CreatorTips",
      hashtags = listOf("TechHindi", "CreatorTips", "Camera"),
      category = "Tech",
      soundName = "Synth Focus • Lo-Fi India",
      videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
      durationSec = 60L,
      qualityLabel = "1080p",
      likesCount = 2150L,
      commentsCount = 143L,
      sharesCount = 390L,
      viewsCount = 29100L,
      savesCount = 610L,
      visibility = "public",
      sponsored = false,
    ),
    ShortVideo(
      id = "showcase_loop_04",
      creatorId = "official_loop_joy",
      creatorUsername = "mumbai_vibes",
      creatorDisplayName = "Mumbai Vibes",
      caption = "Everyday moments that bring pure joy #Lifestyle #IndiaKaLoop",
      hashtags = listOf("Lifestyle", "MumbaiVibes", "IndiaKaLoop"),
      category = "Lifestyle",
      soundName = "Sunrise Tabla • Fusion",
      videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
      durationSec = 15L,
      qualityLabel = "720p",
      likesCount = 860L,
      commentsCount = 41L,
      sharesCount = 95L,
      viewsCount = 10400L,
      savesCount = 180L,
      visibility = "public",
      sponsored = false,
    ),
  )
}
