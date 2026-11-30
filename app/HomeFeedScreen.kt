package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.AdMobPolicyController
import com.example.data.ExoPlayerCacheManager
import com.example.data.FeedRecommendationEngine
import com.example.model.LoopCatalog
import com.example.model.ShortVideo
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VideoComment
import com.example.model.WatchHistoryItem
import com.example.ui.theme.LoopCrimson
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay

enum class FeedTab(val label: String) {
  FOR_YOU("For You"),
  FOLLOWING("Following"),
  TRENDING("Trending"),
  LATEST("Latest"),
  POPULAR_INDIA("Popular in India"),
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
  currentUserId: String,
  userProfile: UserProfile?,
  videosState: UiState<List<ShortVideo>>,
  followingIds: Set<String>,
  bookmarkedIds: Set<String>,
  likedVideoIds: Set<String>,
  blockedUserIds: Set<String>,
  notInterestedIds: Set<String> = emptySet(),
  verifiedCreatorIds: Set<String> = emptySet(),
  watchHistory: List<WatchHistoryItem>,
  realCreatorIds: Set<String>,
  selectedQuality: String,
  isMuted: Boolean,
  commentsState: UiState<List<VideoComment>>,
  activeCommentVideoId: String?,
  onSelectQuality: (String) -> Unit,
  onToggleMute: () -> Unit,
  onCheckLikeStatus: (String) -> Unit,
  onToggleLike: (ShortVideo) -> Unit,
  onToggleBookmark: (ShortVideo, Boolean) -> Unit,
  onToggleFollow: (ShortVideo, Boolean, Boolean) -> Unit,
  onOpenComments: (String?) -> Unit,
  onPostComment: (ShortVideo, String, String?) -> Unit,
  onRecordWatch: (ShortVideo, Long) -> Unit,
  onShareVideo: (ShortVideo) -> Unit,
  onReportVideo: (ShortVideo, String) -> Unit,
  onBlockCreator: (ShortVideo) -> Unit,
  onMarkNotInterested: (ShortVideo) -> Unit = {},
  onNavigateToUpload: () -> Unit,
  onNavigateToPremium: () -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableStateOf(FeedTab.FOR_YOU) }
  var qualityMenuExpanded by remember { mutableStateOf(false) }
  var reportTarget by remember { mutableStateOf<ShortVideo?>(null) }
  var relatedTarget by remember { mutableStateOf<ShortVideo?>(null) }

  if (activeCommentVideoId != null) {
    BackHandler { onOpenComments(null) }
  }
  if (relatedTarget != null) {
    BackHandler { relatedTarget = null }
  }

  val allVideos = (videosState as? UiState.Success)?.data ?: emptyList()
  val displayedVideos =
    remember(allVideos, selectedTab, userProfile, followingIds, watchHistory, blockedUserIds, notInterestedIds) {
      val visible = allVideos.filter { it.creatorId !in blockedUserIds && it.id !in notInterestedIds }
      when (selectedTab) {
        FeedTab.FOR_YOU ->
          FeedRecommendationEngine.rankForYouFeed(
            videos = visible,
            profile = userProfile,
            followingIds = followingIds,
            watchHistory = watchHistory,
            blockedUserIds = blockedUserIds,
          )
        FeedTab.FOLLOWING ->
          visible.filter { it.creatorId in followingIds }
        FeedTab.TRENDING ->
          visible.sortedByDescending {
            it.viewsCount + it.likesCount * 3L + it.commentsCount * 4L + it.sharesCount * 5L
          }
        FeedTab.LATEST ->
          visible.sortedByDescending { it.createdAt?.seconds ?: 0L }
        FeedTab.POPULAR_INDIA ->
          visible.sortedByDescending {
            val indiaBoost = if (it.hashtags.any { h ->
                h.contains("india", ignoreCase = true) || h.contains("bharat", ignoreCase = true) || h.contains("desi", ignoreCase = true)
              }) 5000L else 0L
            indiaBoost + it.viewsCount + it.sharesCount * 6L + it.likesCount * 2L
          }
      }
    }

  // Shared ExoPlayer instance for smooth zero-flicker vertical scrolling
  val exoPlayer = remember(context) {
    ExoPlayerCacheManager.createPlayer(context, selectedQuality)
  }
  DisposableEffect(exoPlayer) {
    onDispose {
      exoPlayer.release()
    }
  }
  LaunchedEffect(selectedQuality) {
    ExoPlayerCacheManager.applyQualityLimit(exoPlayer, selectedQuality)
  }
  LaunchedEffect(isMuted) {
    exoPlayer.volume = if (isMuted) 0f else 1f
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavyDeep)
  ) {
    when {
      videosState is UiState.Loading -> {
        CircularProgressIndicator(
          color = LoopOrange,
          modifier = Modifier.align(Alignment.Center),
        )
      }
      videosState is UiState.Error -> {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .align(Alignment.Center)
            .padding(24.dp),
        ) {
          Text(
            text = videosState.message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
      displayedVideos.isEmpty() -> {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier
            .align(Alignment.Center)
            .padding(32.dp),
        ) {
          Text(
            text = if (selectedTab == FeedTab.FOLLOWING) {
              "No reels from followed creators yet"
            } else {
              "No reels available"
            },
            style = MaterialTheme.typography.titleLarge,
            color = LoopWhite,
          )
          Spacer(Modifier.height(8.dp))
          Text(
            text = "Follow creators in Explore or upload your own 10–60s video!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(16.dp))
          Button(
            onClick = {
              if (selectedTab == FeedTab.FOLLOWING) selectedTab = FeedTab.FOR_YOU
              else onNavigateToUpload()
            },
            colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
          ) {
            Text(if (selectedTab == FeedTab.FOLLOWING) "Browse For You" else "Upload Video")
          }
        }
      }
      else -> {
        val pagerState = rememberPagerState(pageCount = { displayedVideos.size })
        var userPaused by remember { mutableStateOf(false) }

        val currentVideo = displayedVideos.getOrNull(pagerState.currentPage)
        LaunchedEffect(currentVideo?.id, userPaused) {
          val vid = currentVideo ?: return@LaunchedEffect
          userPaused = false
          ExoPlayerCacheManager.prepareVideo(exoPlayer, vid.videoUrl)
          exoPlayer.playWhenReady = true
          onCheckLikeStatus(vid.id)
          // Count legitimate watch after 10 seconds of viewing
          delay(10_000L)
          onRecordWatch(vid, 10L)
        }

        LaunchedEffect(userPaused) {
          exoPlayer.playWhenReady = !userPaused
        }

        VerticalPager(
          state = pagerState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("video_vertical_pager"),
        ) { page ->
          val video = displayedVideos[page]
          val isCurrentPage = page == pagerState.currentPage
          val isLiked = video.id in likedVideoIds
          val isSaved = video.id in bookmarkedIds
          val isFollowing = video.creatorId in followingIds
          val isOwnVideo = video.creatorId == currentUserId
          val showNativeAdBanner =
            AdMobPolicyController.shouldShowFeedNativeSlot(
              index = page,
              isPremiumUser = userProfile?.premiumActive == true,
            )

          VideoFeedPage(
            video = video,
            isCurrentPage = isCurrentPage,
            isPaused = userPaused,
            isMuted = isMuted,
            isLiked = isLiked,
            isSaved = isSaved,
            isFollowing = isFollowing,
            isOwnVideo = isOwnVideo,
            isVerifiedCreator = video.id.startsWith("showcase_") || video.creatorId in verifiedCreatorIds,
            showNativeAdCard = showNativeAdBanner,
            exoPlayer = exoPlayer,
            onTogglePlayPause = {
              userPaused = !userPaused
            },
            onToggleMute = onToggleMute,
            onToggleLike = { onToggleLike(video) },
            onToggleBookmark = { onToggleBookmark(video, isSaved) },
            onToggleFollow = {
              onToggleFollow(video, isFollowing, video.creatorId in realCreatorIds)
            },
            onOpenComments = { onOpenComments(video.id) },
            onShare = {
              onShareVideo(video)
              val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                  Intent.EXTRA_TEXT,
                  "Watch @${video.creatorUsername} on LOOP INDIA: ${video.caption} #LoopIndia"
                )
              }
              context.startActivity(Intent.createChooser(shareIntent, "Share LOOP INDIA Reel"))
            },
            onReport = { reportTarget = video },
            onBlock = { onBlockCreator(video) },
            onNotInterested = { onMarkNotInterested(video) },
            onRelatedVideos = { relatedTarget = video },
            onGoPremium = onNavigateToPremium,
          )
        }
      }
    }

    // Top Feed Bar Overlay (For You / Following / Trending / Latest / Popular in India + Quality Selector)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        items(FeedTab.entries) { tab ->
          val active = selectedTab == tab
          Surface(
            color = if (active) LoopOrange else LoopNavyDeep.copy(alpha = 0.6f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable { selectedTab = tab }
              .testTag("feed_tab_${tab.name.lowercase()}"),
          ) {
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelMedium,
              color = LoopWhite,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        }
      }

      Box {
        Surface(
          color = LoopNavyDeep.copy(alpha = 0.72f),
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { qualityMenuExpanded = true }
            .testTag("quality_selector_button"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.HighQuality,
              contentDescription = stringResource(R.string.cd_quality_select),
              tint = LoopOrange,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = selectedQuality,
              style = MaterialTheme.typography.labelMedium,
              color = LoopWhite,
            )
          }
        }
        DropdownMenu(
          expanded = qualityMenuExpanded,
          onDismissRequest = { qualityMenuExpanded = false },
        ) {
          LoopCatalog.videoQualities.forEach { quality ->
            DropdownMenuItem(
              text = { Text("$quality Playback") },
              onClick = {
                onSelectQuality(quality)
                qualityMenuExpanded = false
              },
            )
          }
        }
      }
    }
  }

  // Comments Bottom Sheet
  if (activeCommentVideoId != null) {
    val activeVideo = allVideos.firstOrNull { it.id == activeCommentVideoId }
    if (activeVideo != null) {
      CommentsBottomSheet(
        video = activeVideo,
        commentsState = commentsState,
        onDismiss = { onOpenComments(null) },
        onSendComment = { text, parentId -> onPostComment(activeVideo, text, parentId) },
      )
    }
  }

  // Report Video Dialog
  reportTarget?.let { target ->
    var reason by remember { mutableStateOf("Spam or misleading") }
    val reasons = listOf(
      "Spam or misleading",
      "Harassment or hate speech",
      "Unsafe or inappropriate content",
      "Copyright / impersonation",
    )
    AlertDialog(
      onDismissRequest = { reportTarget = null },
      title = { Text("Report Video") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Select a reason to report @${target.creatorUsername}'s reel:",
            style = MaterialTheme.typography.bodyMedium,
          )
          reasons.forEach { option ->
            val selected = reason == option
            Surface(
              color = if (selected) LoopOrange.copy(alpha = 0.2f) else LoopNavySurface,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { reason = option },
            ) {
              Text(
                text = option,
                color = if (selected) LoopOrange else LoopWhite,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onReportVideo(target, reason)
            reportTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) {
          Text("Submit Report")
        }
      },
      dismissButton = {
        TextButton(onClick = { reportTarget = null }) {
          Text("Cancel")
        }
      },
    )
  // Related Videos Bottom Sheet
  relatedTarget?.let { target ->
    val related = remember(target.id, allVideos, blockedUserIds) {
      allVideos
        .filter { it.id != target.id && it.creatorId !in blockedUserIds }
        .filter {
          it.category.equals(target.category, ignoreCase = true) ||
            it.hashtags.any { tag -> target.hashtags.contains(tag) }
        }
        .take(8)
    }
    ModalBottomSheet(
      onDismissRequest = { relatedTarget = null },
      containerColor = LoopNavySurface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .navigationBarsPadding(),
      ) {
        Text(
          text = "Related in ${target.category}",
          style = MaterialTheme.typography.titleLarge,
          color = LoopWhite,
        )
        Spacer(Modifier.height(10.dp))
        if (related.isEmpty()) {
          Text(
            text = "No related reels available yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp),
          )
        } else {
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(260.dp),
          ) {
            items(related, key = { it.id }) { item ->
              Surface(
                color = LoopNavy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.padding(12.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.caption, style = MaterialTheme.typography.titleMedium, color = LoopWhite, maxLines = 1)
                    Text(
                      "@${item.creatorUsername} • ${formatCompactCount(item.viewsCount)} views",
                      style = MaterialTheme.typography.labelSmall,
                      color = LoopOrange,
                    )
                  }
                  Text("${item.durationSec}s", style = MaterialTheme.typography.labelMedium, color = LoopGold)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoFeedPage(
  video: ShortVideo,
  isCurrentPage: Boolean,
  isPaused: Boolean,
  isMuted: Boolean,
  isLiked: Boolean,
  isSaved: Boolean,
  isFollowing: Boolean,
  isOwnVideo: Boolean,
  isVerifiedCreator: Boolean,
  showNativeAdCard: Boolean,
  exoPlayer: androidx.media3.exoplayer.ExoPlayer,
  onTogglePlayPause: () -> Unit,
  onToggleMute: () -> Unit,
  onToggleLike: () -> Unit,
  onToggleBookmark: () -> Unit,
  onToggleFollow: () -> Unit,
  onOpenComments: () -> Unit,
  onShare: () -> Unit,
  onReport: () -> Unit,
  onBlock: () -> Unit,
  onNotInterested: () -> Unit,
  onRelatedVideos: () -> Unit,
  onGoPremium: () -> Unit,
) {
  var moreMenuExpanded by remember { mutableStateOf(false) }
  var showHeartBurst by remember { mutableStateOf(false) }
  var playbackProgress by remember(video.id) { mutableStateOf(0f) }

  LaunchedEffect(showHeartBurst) {
    if (showHeartBurst) {
      delay(650L)
      showHeartBurst = false
    }
  }

  LaunchedEffect(isCurrentPage, isPaused, video.id) {
    while (isCurrentPage) {
      val duration = exoPlayer.duration.takeIf { it > 0L } ?: (video.durationSec * 1000L)
      playbackProgress = (exoPlayer.currentPosition.toFloat() / duration.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
      delay(200L)
    }
  }

  val heartScale by animateFloatAsState(
    targetValue = if (showHeartBurst) 1.25f else 0.3f,
    animationSpec = tween(durationMillis = 260),
    label = "double_tap_heart",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(video.id, isLiked) {
        detectTapGestures(
          onTap = { onTogglePlayPause() },
          onDoubleTap = {
            showHeartBurst = true
            if (!isLiked) onToggleLike()
          },
        )
      },
  ) {
    if (isCurrentPage) {
      AndroidView(
        factory = { ctx ->
          PlayerView(ctx).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            player = exoPlayer
          }
        },
        update = { view ->
          if (view.player !== exoPlayer) {
            view.player = exoPlayer
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(LoopNavyDeep),
      )
    }

    // Readability gradient overlay
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color.Black.copy(alpha = 0.35f),
              Color.Transparent,
              Color.Black.copy(alpha = 0.78f),
            )
          )
        )
    )

    // Double-Tap Heart Burst Animation
    AnimatedVisibility(
      visible = showHeartBurst,
      modifier = Modifier.align(Alignment.Center),
    ) {
      Icon(
        imageVector = Icons.Rounded.Favorite,
        contentDescription = null,
        tint = LoopCrimson.copy(alpha = 0.92f),
        modifier = Modifier
          .size(96.dp)
          .scale(heartScale),
      )
    }

    // Center Play/Pause indicator
    AnimatedVisibility(
      visible = isPaused && isCurrentPage && !showHeartBurst,
      modifier = Modifier.align(Alignment.Center),
    ) {
      Surface(
        color = LoopNavyDeep.copy(alpha = 0.7f),
        shape = CircleShape,
      ) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = "Resume video",
          tint = LoopWhite,
          modifier = Modifier
            .padding(16.dp)
            .size(44.dp),
        )
      }
    }

    // Policy-compliant AdMob Native Ad Placement card (opt-out with Loop Gold)
    if (showNativeAdCard) {
      Surface(
        color = LoopNavy.copy(alpha = 0.92f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .padding(top = 56.dp, start = 16.dp, end = 16.dp)
          .fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "SPONSORED • AdMob Native Slot",
              style = MaterialTheme.typography.labelSmall,
              color = LoopGold,
            )
            Text(
              text = "Upgrade to Loop Gold (₹49/mo) for an ad-free feed.",
              style = MaterialTheme.typography.bodyMedium,
              color = LoopWhite,
            )
          }
          TextButton(onClick = onGoPremium) {
            Text("Go Ad-Free", color = LoopOrange)
          }
        }
      }
    }

    // Right Action Rail
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(end = 12.dp, bottom = 22.dp),
    ) {
      FeedActionButton(
        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        label = formatCompactCount(video.likesCount),
        tint = if (isLiked) LoopCrimson else LoopWhite,
        contentDesc = stringResource(R.string.cd_like_video),
        tag = "like_button_${video.id}",
        onClick = onToggleLike,
      )
      FeedActionButton(
        icon = Icons.Rounded.ChatBubbleOutline,
        label = formatCompactCount(video.commentsCount),
        tint = LoopWhite,
        contentDesc = stringResource(R.string.cd_comment_video),
        tag = "comment_button_${video.id}",
        onClick = onOpenComments,
      )
      FeedActionButton(
        icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
        label = formatCompactCount(video.savesCount),
        tint = if (isSaved) LoopOrange else LoopWhite,
        contentDesc = stringResource(R.string.cd_save_video),
        tag = "save_button_${video.id}",
        onClick = onToggleBookmark,
      )
      FeedActionButton(
        icon = Icons.Rounded.Share,
        label = formatCompactCount(video.sharesCount),
        tint = LoopWhite,
        contentDesc = stringResource(R.string.cd_share_video),
        tag = "share_button_${video.id}",
        onClick = onShare,
      )
      IconButton(
        onClick = onToggleMute,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
          contentDescription = stringResource(R.string.cd_mute_audio),
          tint = LoopWhite,
        )
      }
      Box {
        IconButton(
          onClick = { moreMenuExpanded = true },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.cd_report_video),
            tint = LoopWhite,
          )
        }
        DropdownMenu(
          expanded = moreMenuExpanded,
          onDismissRequest = { moreMenuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text("Related Videos") },
            leadingIcon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null) },
            onClick = {
              moreMenuExpanded = false
              onRelatedVideos()
            },
          )
          DropdownMenuItem(
            text = { Text("Not Interested") },
            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
            onClick = {
              moreMenuExpanded = false
              onNotInterested()
            },
          )
          DropdownMenuItem(
            text = { Text("Report Video") },
            leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
            onClick = {
              moreMenuExpanded = false
              onReport()
            },
          )
          if (!isOwnVideo && !video.id.startsWith("showcase_")) {
            DropdownMenuItem(
              text = { Text("Block @${video.creatorUsername}") },
              onClick = {
                moreMenuExpanded = false
                onBlock()
              },
            )
          }
        }
      }
    }

    // Bottom Left Creator Info, Captions, Hashtags, Sound & Stats
    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .navigationBarsPadding()
        .padding(start = 16.dp, end = 88.dp, bottom = 24.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = LoopOrange,
          shape = CircleShape,
          modifier = Modifier.size(36.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = video.creatorDisplayName.take(1).uppercase(),
              style = MaterialTheme.typography.titleMedium,
              color = LoopWhite,
            )
          }
        }
        Text(
          text = "@${video.creatorUsername}",
          style = MaterialTheme.typography.titleMedium,
          color = LoopWhite,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (isVerifiedCreator) {
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Verified Creator",
            tint = LoopOrange,
            modifier = Modifier.size(16.dp),
          )
        }
        if (!isOwnVideo) {
          Surface(
            color = if (isFollowing) LoopNavySurface.copy(alpha = 0.85f) else LoopOrange,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable(onClick = onToggleFollow)
              .testTag("follow_button_${video.creatorId}"),
          ) {
            Text(
              text = if (isFollowing) "Following" else "Follow",
              style = MaterialTheme.typography.labelSmall,
              color = LoopWhite,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Text(
        text = video.caption,
        style = MaterialTheme.typography.bodyLarge,
        color = LoopWhite,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )

      if (video.hashtags.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text(
          text = video.hashtags.joinToString(" ") { "#${it.removePrefix("#")}" },
          style = MaterialTheme.typography.labelLarge,
          color = LoopOrange,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(Modifier.height(10.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = LoopNavyDeep.copy(alpha = 0.65f),
          shape = RoundedCornerShape(50),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = LoopOrange,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = video.soundName,
              style = MaterialTheme.typography.labelSmall,
              color = LoopWhite,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Text(
          text = "${formatCompactCount(video.viewsCount)} views • ${video.durationSec}s",
          style = MaterialTheme.typography.labelSmall,
          color = LoopWhite.copy(alpha = 0.85f),
        )
      }
    }

    if (isCurrentPage) {
      LinearProgressIndicator(
        progress = { playbackProgress },
        color = LoopOrange,
        trackColor = LoopWhite.copy(alpha = 0.18f),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(2.dp),
      )
    }
  }
}

@Composable
private fun FeedActionButton(
  icon: ImageVector,
  label: String,
  tint: Color,
  contentDesc: String,
  tag: String,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(4.dp)
      .testTag(tag),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDesc,
      tint = tint,
      modifier = Modifier.size(30.dp),
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = LoopWhite,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
  video: ShortVideo,
  commentsState: UiState<List<VideoComment>>,
  onDismiss: () -> Unit,
  onSendComment: (String, String?) -> Unit,
) {
  var commentInput by remember { mutableStateOf("") }
  var replyToComment by remember { mutableStateOf<VideoComment?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = LoopNavySurface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .navigationBarsPadding(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Comments (${video.commentsCount})",
          style = MaterialTheme.typography.titleLarge,
          color = LoopWhite,
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close comments", tint = LoopWhite)
        }
      }

      Spacer(Modifier.height(8.dp))

      when (commentsState) {
        is UiState.Loading -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(160.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = LoopOrange)
          }
        }
        is UiState.Error -> {
          Text(
            text = commentsState.message,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        }
        is UiState.Success -> {
          if (commentsState.data.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (video.id.startsWith("showcase_")) {
                  "Publish a community reel in Upload to test live comments."
                } else {
                  "Be the first to comment on @${video.creatorUsername}'s reel!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            LazyColumn(
              contentPadding = PaddingValues(vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            ) {
              items(commentsState.data, key = { it.id }) { comment ->
                Surface(
                  color = LoopNavy,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "@${comment.username}",
                        style = MaterialTheme.typography.labelLarge,
                        color = LoopOrange,
                      )
                      Text(
                        text = "Reply",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { replyToComment = comment },
                      )
                    }
                    if (!comment.parentCommentId.isNullOrBlank()) {
                      Text(
                        text = "Replying to thread",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopGold,
                      )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                      text = comment.text,
                      style = MaterialTheme.typography.bodyMedium,
                      color = LoopWhite,
                    )
                  }
                }
              }
            }
          }
        }
      }

      replyToComment?.let { parent ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        ) {
          Text(
            text = "Replying to @${parent.username}",
            style = MaterialTheme.typography.labelSmall,
            color = LoopOrange,
          )
          Text(
            text = "Clear",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable { replyToComment = null },
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 12.dp),
      ) {
        OutlinedTextField(
          value = commentInput,
          onValueChange = { if (it.length <= 300) commentInput = it },
          placeholder = { Text("Add a comment...") },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("comment_input_field"),
        )
        Spacer(Modifier.width(8.dp))
        IconButton(
          onClick = {
            if (commentInput.isNotBlank()) {
              onSendComment(commentInput.trim(), replyToComment?.id)
              commentInput = ""
              replyToComment = null
            }
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .background(LoopOrange, CircleShape)
            .testTag("send_comment_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Send,
            contentDescription = "Send comment",
            tint = LoopWhite,
          )
        }
      }
    }
  }
}

fun formatCompactCount(count: Long): String {
  return when {
    count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
  }
}
