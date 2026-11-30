package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val username: String = "",
  val displayName: String = "",
  val bio: String = "",
  val avatarUrl: String? = null,
  val accountRole: String = "viewer", // "viewer" | "creator"
  val profileVisibility: String = "public", // "public" | "private"
  val premiumActive: Boolean = false,
  val monetizedCreator: Boolean = false,
  val verifiedCreator: Boolean = false,
  val followersCount: Long = 0L,
  val followingCount: Long = 0L,
  val totalViews: Long = 0L,
  val totalLikes: Long = 0L,
  val interests: List<String> = emptyList(),
  val referralCode: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String? = null,
  val mobileNumber: String? = null,
  val notifLikes: Boolean = true,
  val notifComments: Boolean = true,
  val notifFollowers: Boolean = true,
  val notifRewards: Boolean = true,
  val notifMonetization: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShortVideo(
  @DocumentId val id: String = "",
  val creatorId: String = "",
  val creatorUsername: String = "",
  val creatorDisplayName: String = "",
  val creatorAvatarUrl: String? = null,
  val caption: String = "",
  val hashtags: List<String> = emptyList(),
  val category: String = "Entertainment",
  val soundName: String = "Original Sound - LOOP INDIA",
  val videoUrl: String = "",
  val thumbnailUrl: String? = null,
  val durationSec: Long = 15L,
  val qualityLabel: String = "720p",
  val likesCount: Long = 0L,
  val commentsCount: Long = 0L,
  val sharesCount: Long = 0L,
  val viewsCount: Long = 0L,
  val savesCount: Long = 0L,
  val visibility: String = "public",
  val sponsored: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
  @DocumentId val id: String = "",
  val videoId: String = "",
  val userId: String = "",
  val username: String = "",
  val text: String = "",
  val parentCommentId: String? = null,
  val likesCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val videoId: String = "",
  val videoCaption: String = "",
  val creatorUsername: String = "",
  val videoUrl: String = "",
  val thumbnailUrl: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val videoId: String = "",
  val category: String = "",
  val creatorId: String = "",
  val watchDurationSec: Long = 0L,
  val videoCaption: String = "",
  val thumbnailUrl: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoDraft(
  @DocumentId val id: String = "",
  val userId: String = "",
  val caption: String = "",
  val hashtags: List<String> = emptyList(),
  val category: String = "Entertainment",
  val soundName: String = "Original Sound",
  val localVideoUri: String = "",
  val durationSec: Long = 15L,
  val qualityLabel: String = "720p",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
  @DocumentId val id: String = "",
  val followerId: String = "",
  val creatorId: String = "",
  val creatorUsername: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletSummary(
  @DocumentId val id: String = "",
  val userId: String = "",
  val pointsBalance: Long = 0L,
  val totalEarnedPoints: Long = 0L,
  val totalRedeemedPoints: Long = 0L,
  val checkInStreak: Long = 0L,
  val lastCheckInDate: String = "",
  val videosWatchedToday: Long = 0L,
  val likesGivenToday: Long = 0L,
  val sharesToday: Long = 0L,
  val dailyActionDate: String = "",
  val referralCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val type: String = "check_in",
  val pointsDelta: Long = 0L,
  val title: String = "",
  val referenceId: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RechargeRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val mobileNumber: String = "",
  val operator: String = "Jio",
  val amountInr: Long = 49L,
  val pointsDeducted: Long = 490L,
  val status: String = "pending_verification",
  val providerTxnId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MonetizationApplication(
  @DocumentId val id: String = "",
  val userId: String = "",
  val channelName: String = "",
  val followersAtSubmission: Long = 0L,
  val applicationFeeInr: Long = 500L,
  val feeDisclosedAccepted: Boolean = false,
  val paymentReference: String = "",
  val status: String = "pending_review",
  val platformSharePercent: Long = 55L,
  val creatorSharePercent: Long = 45L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubscriptionRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val planId: String = "monthly_49",
  val planName: String = "Loop Gold Monthly",
  val amountInr: Long = 49L,
  val status: String = "active",
  val autoRenew: Boolean = true,
  val paymentRef: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val purpose: String = "subscription",
  val amountInr: Long = 49L,
  val gateway: String = "GooglePlayBilling",
  val gatewayOrderId: String = "",
  val status: String = "pending_verification",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val type: String = "reward",
  val title: String = "",
  val body: String = "",
  val read: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
  @DocumentId val id: String = "",
  val userId: String = "",
  val blockedUserId: String = "",
  val blockedUsername: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
  @DocumentId val id: String = "",
  val reporterId: String = "",
  val targetType: String = "video",
  val targetId: String = "",
  val reason: String = "",
  val details: String? = null,
  val status: String = "submitted",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class RechargePlan(
  val amountInr: Long,
  val pointsCost: Long,
  val label: String,
  val validity: String,
)

data class SubscriptionPlan(
  val planId: String,
  val title: String,
  val amountInr: Long,
  val durationLabel: String,
  val savingsLabel: String,
  val perks: List<String>,
)

object LoopCatalog {
  val categories = listOf(
    "All",
    "Comedy",
    "Music",
    "Dance",
    "Tech",
    "Food",
    "Travel",
    "Sports",
    "Education",
    "Lifestyle",
  )

  val trendingHashtags = listOf(
    "#IndiaKaLoop",
    "#DesiComedy",
    "#StreetFoodIndia",
    "#TechHindi",
    "#BollywoodBeats",
    "#CricketFever",
    "#TravelBharat",
    "#CreatorEarn",
  )

  val rechargeOperators = listOf("Jio", "Airtel", "Vi", "BSNL")

  val rechargePlans = listOf(
    RechargePlan(19L, 190L, "₹19 Data Booster", "1 GB • 1 Day"),
    RechargePlan(49L, 490L, "₹49 Mini Pack", "2 GB + Talktime • 7 Days"),
    RechargePlan(99L, 990L, "₹99 Value Combo", "Unlimited Calls + 3 GB • 14 Days"),
    RechargePlan(199L, 1990L, "₹199 Super Pack", "1.5 GB/Day + Calls • 28 Days"),
  )

  val subscriptionPlans = listOf(
    SubscriptionPlan(
      planId = "monthly_49",
      title = "Loop Gold Monthly",
      amountInr = 49L,
      durationLabel = "1 Month",
      savingsLabel = "Starter",
      perks = listOf(
        "Ad-free vertical feed",
        "Gold Crown profile badge",
        "Priority 1080p HD streaming",
      ),
    ),
    SubscriptionPlan(
      planId = "quarterly_129",
      title = "Loop Gold 3 Months",
      amountInr = 129L,
      durationLabel = "3 Months",
      savingsLabel = "Save 12%",
      perks = listOf(
        "Everything in Monthly",
        "Custom profile theme glow",
        "Early access to creator drops",
      ),
    ),
    SubscriptionPlan(
      planId = "yearly_399",
      title = "Loop Gold Yearly",
      amountInr = 399L,
      durationLabel = "12 Months",
      savingsLabel = "Best Value • Save 32%",
      perks = listOf(
        "Full year ad-free experience",
        "Verified Gold Crown badge",
        "Priority creator support & analytics",
      ),
    ),
  )

  val videoQualities = listOf("Auto", "1080p", "720p", "480p", "360p")
}
