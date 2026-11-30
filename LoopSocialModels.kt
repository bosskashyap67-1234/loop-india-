package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AudioTrack(
  @DocumentId val id: String = "",
  val title: String = "",
  val artistName: String = "",
  val creatorId: String = "",
  val category: String = "Original",
  val durationSec: Long = 30L,
  val audioUrl: String = "",
  val usageCount: Long = 0L,
  val licensed: Boolean = true,
  val originalSound: Boolean = true,
  val copyrightStatus: String = "cleared", // "cleared" | "disputed" | "removed"
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedAudio(
  @DocumentId val id: String = "",
  val userId: String = "",
  val audioId: String = "",
  val title: String = "",
  val artistName: String = "",
  val audioUrl: String = "",
  val durationSec: Long = 30L,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class VideoEditorProject(
  val sourceUri: String = "",
  val trimStartMs: Long = 0L,
  val trimEndMs: Long = 15_000L,
  val totalDurationMs: Long = 15_000L,
  val playbackSpeed: Float = 1.0f,
  val rotationDegrees: Float = 0f,
  val aspectPreset: String = "9:16", // "9:16" | "4:5" | "1:1"
  val filterPreset: String = "Original",
  val brightness: Float = 0f, // -0.5f..0.5f
  val contrast: Float = 1.0f, // 0.5f..1.8f
  val saturation: Float = 1.0f, // 0f..2f
  val overlayText: String = "",
  val overlayFont: String = "Outfit",
  val overlayAnimation: String = "Static", // "Static" | "Pulse" | "Slide"
  val stickerTag: String = "",
  val transitionPreset: String = "Cut", // "Cut" | "Crossfade" | "Zoom"
  val selectedAudioId: String? = null,
  val selectedAudioTitle: String = "Original Sound - LOOP INDIA",
  val selectedAudioUrl: String? = null,
  val musicVolume: Float = 0.8f,
  val voiceoverPath: String? = null,
  val voiceoverVolume: Float = 1.0f,
  val audioFadeIn: Boolean = false,
  val exportQuality: String = "720p",
)

@Keep
@IgnoreExtraProperties
data class Conversation(
  @DocumentId val id: String = "",
  val participants: List<String> = emptyList(),
  val participantNames: Map<String, String> = emptyMap(),
  val lastMessage: String = "",
  val lastSenderId: String = "",
  val unreadCounts: Map<String, Long> = emptyMap(),
  val typingUsers: Map<String, Boolean> = emptyMap(),
  val status: String = "active", // "active" | "request" | "blocked"
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val conversationId: String = "",
  val senderId: String = "",
  val senderUsername: String = "",
  val text: String = "",
  val mediaUrl: String? = null,
  val mediaType: String = "text", // "text" | "image" | "video"
  val readBy: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveSession(
  @DocumentId val id: String = "",
  val hostId: String = "",
  val hostUsername: String = "",
  val hostDisplayName: String = "",
  val title: String = "",
  val category: String = "Entertainment",
  val status: String = "scheduled", // "scheduled" | "live" | "ended"
  val providerName: String = "Unconfigured",
  val streamChannelId: String = "",
  val viewerCount: Long = 0L,
  val reactionCount: Long = 0L,
  val matureContentWarning: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveMessage(
  @DocumentId val id: String = "",
  val sessionId: String = "",
  val senderId: String = "",
  val senderUsername: String = "",
  val text: String = "",
  val reactionEmoji: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CreatorVerificationApp(
  @DocumentId val id: String = "",
  val userId: String = "",
  val legalName: String = "",
  val handle: String = "",
  val category: String = "Entertainment",
  val idDocumentRef: String = "",
  val portfolioLink: String = "",
  val status: String = "pending_review", // "pending_review" | "approved" | "rejected"
  val rejectionReason: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
  @DocumentId val id: String = "",
  val userId: String = "",
  val username: String = "",
  val category: String = "Account",
  val subject: String = "",
  val description: String = "",
  val status: String = "open", // "open" | "in_progress" | "resolved"
  val adminReply: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FaqItem(
  @DocumentId val id: String = "",
  val category: String = "General",
  val question: String = "",
  val answer: String = "",
  val language: String = "en",
  val orderIndex: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
  @DocumentId val id: String = "",
  val minMonetizationFollowers: Long = 10_000L,
  val monetizationFeeInr: Long = 500L,
  val platformSharePercent: Long = 55L,
  val creatorSharePercent: Long = 45L,
  val dailyCheckInPoints: Long = 25L,
  val referralBonusPoints: Long = 50L,
  val maxDailyWatchRewards: Long = 20L,
  val announcementBanner: String = "",
)

/**
 * Real-time Live Streaming Provider Contract.
 * Checks whether Agora / LiveKit / Mux streaming credentials exist in environment.
 * Never simulates fake video transmission when credentials are absent.
 */
interface LiveStreamingProvider {
  val providerName: String
  val isConfigured: Boolean
  fun configurationNotice(): String
}

object DefaultLiveStreamingProvider : LiveStreamingProvider {
  // Configured via server-side token broker + Agora/Mux/LiveKit SDK keys when provisioned
  override val providerName: String = "Agora / LiveKit / Mux Interface"
  override val isConfigured: Boolean = false
  override fun configurationNotice(): String =
    "Live video transmission requires streaming provider credentials (Agora App ID / LiveKit URL / Mux RTMP key) and server token generation. " +
      "Session scheduling, moderation, viewer counts, and live chat work over Firestore; video broadcast remains disabled until credentials are configured."
}

object LoopSocialCatalog {
  val editorFilters = listOf("Original", "Saffron Warm", "Mumbai Noir", "Vivid Bharat", "Cool Mint")
  val editorFonts = listOf("Outfit", "Jakarta", "Mono")
  val editorAnimations = listOf("Static", "Pulse", "Slide")
  val editorStickers = listOf("", "🔥 Trending", "🇮🇳 Bharat", "🎬 Reel", "✨ Vibe", "💯 100")
  val editorTransitions = listOf("Cut", "Crossfade", "Zoom")
  val editorSpeeds = listOf(0.5f, 1.0f, 1.5f, 2.0f)
  val editorAspects = listOf("9:16", "4:5", "1:1")

  val ticketCategories = listOf(
    "Account & Login",
    "Rewards & Wallet",
    "Mobile Recharge",
    "Creator Monetization",
    "Subscriptions & Billing",
    "Safety & Copyright",
  )

  val defaultFaqs = listOf(
    FaqItem(
      id = "faq_1",
      category = "Rewards",
      question = "How do Loop Points convert to Mobile Recharge?",
      answer = "10 Loop Points equal ₹1 recharge value. Points are earned from daily check-ins, legitimate 10s+ reel watches, and voluntary opt-in rewarded ads. Automated bots or ad clicks are never rewarded.",
    ),
    FaqItem(
      id = "faq_2",
      category = "Recharge",
      question = "Why does my recharge show Pending Verification?",
      answer = "LOOP INDIA never marks a recharge successful until the licensed recharge provider webhook confirms delivery. If the provider fails, your Loop Points are refunded automatically.",
    ),
    FaqItem(
      id = "faq_3",
      category = "Monetization",
      question = "What are the rules for Creator Monetization?",
      answer = "Creators require at least 10,000 followers and a ₹500 verification fee. Fee terms are disclosed upfront, payment does not guarantee approval, and approved creators share 45% of eligible ad revenue (55% platform share).",
    ),
    FaqItem(
      id = "faq_4",
      category = "Subscriptions",
      question = "What does Loop Gold (₹49 / ₹129 / ₹399) include?",
      answer = "Loop Gold removes in-feed AdMob native cards where supported, grants a Gold Crown badge, unlocks priority 1080p HD playback, and includes cancellation control anytime.",
    ),
    FaqItem(
      id = "faq_5",
      category = "Safety",
      question = "How does LOOP INDIA handle copyright & privacy?",
      answer = "Only original or properly licensed audio tracks are allowed. Personal info (email, phone) is stored in owner-only private storage, and you can export or permanently delete your account anytime.",
    ),
  )

  // Cleared, royalty-free sample tracks from Google Media / SoundHelix public demos
  val licensedStarterTracks = listOf(
    AudioTrack(
      id = "audio_loop_anthem",
      title = "Loop India Anthem • Official Beat",
      artistName = "LOOP INDIA Studio",
      creatorId = "official_loop_india",
      category = "Original",
      durationSec = 30L,
      audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
      usageCount = 1240L,
      licensed = true,
      originalSound = true,
    ),
    AudioTrack(
      id = "audio_sunrise_tabla",
      title = "Sunrise Tabla • Fusion",
      artistName = "Indie Rhythm Collective",
      creatorId = "official_loop_joy",
      category = "Folk Fusion",
      durationSec = 30L,
      audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
      usageCount = 890L,
      licensed = true,
      originalSound = false,
    ),
    AudioTrack(
      id = "audio_synth_focus",
      title = "Synth Focus • Lo-Fi India",
      artistName = "Desi Tech Pulse",
      creatorId = "official_loop_tech",
      category = "Tech / Lo-Fi",
      durationSec = 45L,
      audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
      usageCount = 650L,
      licensed = true,
      originalSound = true,
    ),
    AudioTrack(
      id = "audio_acoustic_highway",
      title = "Acoustic Highway • Indie Mix",
      artistName = "Bharat Wanderer",
      creatorId = "official_loop_travel",
      category = "Travel",
      durationSec = 30L,
      audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
      usageCount = 510L,
      licensed = true,
      originalSound = false,
    ),
  )
}
