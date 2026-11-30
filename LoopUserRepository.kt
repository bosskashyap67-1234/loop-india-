package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BlockedUser
import com.example.model.MonetizationApplication
import com.example.model.NotificationItem
import com.example.model.PaymentRecord
import com.example.model.RechargePlan
import com.example.model.RechargeRequest
import com.example.model.SubscriptionPlan
import com.example.model.SubscriptionRecord
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.example.model.WalletSummary
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LoopUserRepository(private val db: FirebaseFirestore) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun todayKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  suspend fun ensureUserInitialized(
    uid: String,
    email: String?,
    displayName: String?,
    avatarUrl: String?,
  ): Result<Unit> {
    val userPath = "users/$uid"
    return try {
      val currentUid = requireUserId()
      check(currentUid == uid) { "Signed-in user mismatch." }
      val userDoc = db.collection("users").document(uid)
      val snap = userDoc.get().await()
      if (!snap.exists()) {
        val safeName = (displayName?.takeIf { it.isNotBlank() } ?: "Loop Creator").take(50)
        val rawHandle =
          safeName.lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_").take(14).trim('_')
        val handle =
          ((if (rawHandle.length >= 3) rawHandle else "loop_user") + "_" + uid.take(4)).take(30)
        val refCode = "LOOP${uid.take(6).uppercase(Locale.US)}"
        val profilePayload =
          mapOf(
            "userId" to uid,
            "username" to handle,
            "displayName" to safeName,
            "bio" to "Creating on LOOP INDIA • Create. Watch. Earn.",
            "avatarUrl" to avatarUrl?.take(590),
            "accountRole" to "viewer",
            "profileVisibility" to "public",
            "premiumActive" to false,
            "monetizedCreator" to false,
            "followersCount" to 0L,
            "followingCount" to 0L,
            "totalViews" to 0L,
            "totalLikes" to 0L,
            "interests" to listOf("Entertainment", "Music", "Tech"),
            "referralCode" to refCode,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        userDoc.set(profilePayload).await()
      }

      val privDoc = userDoc.collection("private").document("info")
      if (!privDoc.get().await().exists()) {
        val privPayload =
          mapOf(
            "userId" to uid,
            "email" to email?.take(160),
            "notifLikes" to true,
            "notifComments" to true,
            "notifFollowers" to true,
            "notifRewards" to true,
            "notifMonetization" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        privDoc.set(privPayload).await()
      }

      val walletDoc = userDoc.collection("wallet").document("summary")
      if (!walletDoc.get().await().exists()) {
        val walletPayload =
          mapOf(
            "userId" to uid,
            "pointsBalance" to 0L,
            "totalEarnedPoints" to 0L,
            "totalRedeemedPoints" to 0L,
            "checkInStreak" to 0L,
            "lastCheckInDate" to "",
            "videosWatchedToday" to 0L,
            "likesGivenToday" to 0L,
            "sharesToday" to 0L,
            "dailyActionDate" to todayKey(),
            "referralCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        walletDoc.set(walletPayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, userPath)
      Result.failure(e)
    }
  }

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.GET, path)
          throw error
        }
    )
  }

  fun observePrivateInfo(uid: String): Flow<UserPrivateInfo?> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/private/info"
    emitAll(
      db.collection("users").document(uid).collection("private").document("info")
        .snapshots()
        .map { it.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.GET, path)
          throw error
        }
    )
  }

  fun observeWalletSummary(uid: String): Flow<WalletSummary?> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/wallet/summary"
    emitAll(
      db.collection("users").document(uid).collection("wallet").document("summary")
        .snapshots()
        .map { it.toObject(WalletSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.GET, path)
          throw error
        }
    )
  }

  fun observeWalletTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/walletTransactions"
    emitAll(
      db.collection("users").document(uid).collection("walletTransactions")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(30)
        .snapshots()
        .map { it.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeRechargeRequests(uid: String): Flow<List<RechargeRequest>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/rechargeRequests"
    emitAll(
      db.collection("users").document(uid).collection("rechargeRequests")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(20)
        .snapshots()
        .map { it.toObjects(RechargeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeMonetizationApplications(uid: String): Flow<List<MonetizationApplication>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/monetizationApplications"
    emitAll(
      db.collection("users").document(uid).collection("monetizationApplications")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(MonetizationApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeSubscriptions(uid: String): Flow<List<SubscriptionRecord>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/subscriptions"
    emitAll(
      db.collection("users").document(uid).collection("subscriptions")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(SubscriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observePayments(uid: String): Flow<List<PaymentRecord>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/payments"
    emitAll(
      db.collection("users").document(uid).collection("payments")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(25)
        .snapshots()
        .map { it.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/notifications"
    emitAll(
      db.collection("users").document(uid).collection("notifications")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(30)
        .snapshots()
        .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeBlockedUsers(uid: String): Flow<List<BlockedUser>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/blockedUsers"
    emitAll(
      db.collection("users").document(uid).collection("blockedUsers")
        .snapshots()
        .map { it.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  suspend fun updateUserProfile(
    username: String,
    displayName: String,
    bio: String,
    accountRole: String,
    profileVisibility: String,
    interests: List<String>,
    mobileNumber: String?,
  ): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      val cleanUsername = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_")
      require(cleanUsername.length in 3..30) { "Username must be 3 to 30 characters." }
      val cleanDisplay = displayName.trim()
      require(cleanDisplay.length in 1..50) { "Display name must be 1 to 50 characters." }
      require(accountRole in listOf("viewer", "creator")) { "Invalid account role." }
      require(profileVisibility in listOf("public", "private")) { "Invalid visibility." }

      path = "users/$uid"
      val userUpdates =
        mapOf(
          "username" to cleanUsername,
          "displayName" to cleanDisplay,
          "bio" to bio.trim().take(200),
          "accountRole" to accountRole,
          "profileVisibility" to profileVisibility,
          "interests" to interests.take(10),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("users").document(uid).update(userUpdates).await()

      val privMap =
        mutableMapOf<String, Any>(
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (!mobileNumber.isNullOrBlank()) {
        privMap["mobileNumber"] = mobileNumber.trim().take(20)
      }
      db.collection("users").document(uid).collection("private").document("info")
        .update(privMap)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateNotificationPrefs(
    notifLikes: Boolean,
    notifComments: Boolean,
    notifFollowers: Boolean,
    notifRewards: Boolean,
    notifMonetization: Boolean,
  ): Result<Unit> {
    var path = "users/private"
    return try {
      val uid = requireUserId()
      path = "users/$uid/private/info"
      db.collection("users").document(uid).collection("private").document("info")
        .update(
          mapOf(
            "notifLikes" to notifLikes,
            "notifComments" to notifComments,
            "notifFollowers" to notifFollowers,
            "notifRewards" to notifRewards,
            "notifMonetization" to notifMonetization,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun claimDailyCheckIn(): Result<Long> {
    var path = "users/wallet"
    return try {
      val uid = requireUserId()
      val today = todayKey()
      path = "users/$uid/wallet/summary"
      val walletRef = db.collection("users").document(uid).collection("wallet").document("summary")
      val snap = walletRef.get().await()
      val wallet =
        snap.toObject(WalletSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: throw IllegalStateException("Wallet not initialized yet.")
      if (wallet.lastCheckInDate == today) {
        return Result.failure(IllegalStateException("Today's check-in bonus is already claimed."))
      }
      val newStreak = wallet.checkInStreak + 1L
      val rewardPoints = (25L + (newStreak.coerceAtMost(7L) - 1L) * 5L).coerceAtMost(55L)
      val batch = db.batch()
      batch.update(
        walletRef,
        mapOf(
          "pointsBalance" to wallet.pointsBalance + rewardPoints,
          "totalEarnedPoints" to wallet.totalEarnedPoints + rewardPoints,
          "checkInStreak" to newStreak,
          "lastCheckInDate" to today,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      val txRef = db.collection("users").document(uid).collection("walletTransactions").document()
      batch.set(
        txRef,
        mapOf(
          "userId" to uid,
          "type" to "check_in",
          "pointsDelta" to rewardPoints,
          "title" to "Day $newStreak Check-In Bonus",
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      addNotificationInternal(
        uid = uid,
        type = "reward",
        title = "Daily Check-In +$rewardPoints pts",
        body = "Day $newStreak streak active! Watch reels to earn more.",
      )
      Result.success(rewardPoints)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun claimEngagementReward(
    type: String,
    points: Long,
    title: String,
  ): Result<Unit> {
    var path = "users/wallet"
    return try {
      val uid = requireUserId()
      require(points in 1L..50L) { "Reward delta out of policy bounds." }
      val today = todayKey()
      path = "users/$uid/wallet/summary"
      val walletRef = db.collection("users").document(uid).collection("wallet").document("summary")
      val snap = walletRef.get().await()
      val wallet =
        snap.toObject(WalletSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: throw IllegalStateException("Wallet not initialized.")

      val sameDay = wallet.dailyActionDate == today
      val watched = if (sameDay) wallet.videosWatchedToday else 0L
      val liked = if (sameDay) wallet.likesGivenToday else 0L
      val shared = if (sameDay) wallet.sharesToday else 0L

      val updates =
        mutableMapOf<String, Any>(
          "pointsBalance" to wallet.pointsBalance + points,
          "totalEarnedPoints" to wallet.totalEarnedPoints + points,
          "dailyActionDate" to today,
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      when (type) {
        "watch_reward" -> {
          if (watched >= 20L) {
            return Result.failure(IllegalStateException("Daily watch reward limit (20/day) reached."))
          }
          updates["videosWatchedToday"] = watched + 1L
          updates["likesGivenToday"] = liked
          updates["sharesToday"] = shared
        }
        "daily_task" -> {
          if (liked >= 10L) {
            return Result.failure(IllegalStateException("Daily task reward limit reached."))
          }
          updates["videosWatchedToday"] = watched
          updates["likesGivenToday"] = liked + 1L
          updates["sharesToday"] = shared
        }
        "rewarded_ad" -> {
          if (shared >= AdMobPolicyController.MAX_REWARDED_ADS_PER_DAY) {
            return Result.failure(IllegalStateException("Daily opt-in rewarded ad cap reached."))
          }
          updates["videosWatchedToday"] = watched
          updates["likesGivenToday"] = liked
          updates["sharesToday"] = shared + 1L
        }
        else -> {
          updates["videosWatchedToday"] = watched
          updates["likesGivenToday"] = liked
          updates["sharesToday"] = shared
        }
      }

      val batch = db.batch()
      batch.update(walletRef, updates)
      val txRef = db.collection("users").document(uid).collection("walletTransactions").document()
      batch.set(
        txRef,
        mapOf(
          "userId" to uid,
          "type" to type,
          "pointsDelta" to points,
          "title" to title.take(100),
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitMobileRecharge(
    mobileNumber: String,
    operator: String,
    plan: RechargePlan,
  ): Result<String> {
    var path = "users/rechargeRequests"
    return try {
      val uid = requireUserId()
      val cleanPhone = mobileNumber.trim()
      require(Regex("^[6-9][0-9]{9}$").matches(cleanPhone)) {
        "Enter a valid 10-digit Indian mobile number."
      }
      require(operator in listOf("Jio", "Airtel", "Vi", "BSNL")) { "Unsupported operator." }

      path = "users/$uid/wallet/summary"
      val walletRef = db.collection("users").document(uid).collection("wallet").document("summary")
      val wallet =
        walletRef.get().await()
          .toObject(WalletSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: throw IllegalStateException("Wallet not found.")
      if (wallet.pointsBalance < plan.pointsCost) {
        return Result.failure(
          IllegalStateException("Need ${plan.pointsCost} pts (you have ${wallet.pointsBalance} pts).")
        )
      }

      val txnRef = DefaultRechargeGateway.buildPendingReference(operator)
      val rechargeDoc = db.collection("users").document(uid).collection("rechargeRequests").document()
      path = rechargeDoc.path
      val batch = db.batch()
      batch.update(
        walletRef,
        mapOf(
          "pointsBalance" to wallet.pointsBalance - plan.pointsCost,
          "totalRedeemedPoints" to wallet.totalRedeemedPoints + plan.pointsCost,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        rechargeDoc,
        mapOf(
          "userId" to uid,
          "mobileNumber" to cleanPhone,
          "operator" to operator,
          "amountInr" to plan.amountInr,
          "pointsDeducted" to plan.pointsCost,
          "status" to "pending_verification",
          "providerTxnId" to txnRef,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      val ledgerDoc = db.collection("users").document(uid).collection("walletTransactions").document()
      batch.set(
        ledgerDoc,
        mapOf(
          "userId" to uid,
          "type" to "recharge_debit",
          "pointsDelta" to -plan.pointsCost,
          "title" to "$operator ₹${plan.amountInr} Recharge ($cleanPhone)",
          "referenceId" to txnRef,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      addNotificationInternal(
        uid = uid,
        type = "recharge",
        title = "Recharge Submitted ($txnRef)",
        body = "₹${plan.amountInr} $operator recharge for $cleanPhone is pending provider confirmation.",
      )
      Result.success(txnRef)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun submitMonetizationApplication(
    channelName: String,
    followersCount: Long,
    feeDisclosedAccepted: Boolean,
  ): Result<Unit> {
    var path = "users/monetizationApplications"
    return try {
      val uid = requireUserId()
      require(followersCount >= 10_000L) {
        "Minimum 10,000 followers required for Creator Monetization."
      }
      require(feeDisclosedAccepted) {
        "You must acknowledge the ₹500 application fee and refund terms."
      }
      val cleanChannel = channelName.trim()
      require(cleanChannel.length in 2..60) { "Channel name must be 2 to 60 characters." }

      val orderId = "MON500_${uid.take(6).uppercase(Locale.US)}_${(1000..9999).random()}"
      val appDoc =
        db.collection("users").document(uid).collection("monetizationApplications").document()
      path = appDoc.path
      val payDoc = db.collection("users").document(uid).collection("payments").document()
      val batch = db.batch()
      batch.set(
        appDoc,
        mapOf(
          "userId" to uid,
          "channelName" to cleanChannel,
          "followersAtSubmission" to followersCount,
          "applicationFeeInr" to 500L,
          "feeDisclosedAccepted" to true,
          "paymentReference" to orderId,
          "status" to "pending_review",
          "platformSharePercent" to 55L,
          "creatorSharePercent" to 45L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        payDoc,
        mapOf(
          "userId" to uid,
          "purpose" to "monetization_fee",
          "amountInr" to 500L,
          "gateway" to "RazorpayUPI",
          "gatewayOrderId" to orderId,
          "status" to "pending_verification",
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      addNotificationInternal(
        uid = uid,
        type = "monetization",
        title = "Monetization Application Received",
        body = "Your application ($orderId) is queued for admin review. Approval is not guaranteed.",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun activateSubscription(plan: SubscriptionPlan): Result<String> {
    var path = "users/subscriptions"
    return try {
      val uid = requireUserId()
      val orderRef = SubscriptionBillingGateway.buildOrderReference(plan.planId)
      val subDoc = db.collection("users").document(uid).collection("subscriptions").document()
      path = subDoc.path
      val payDoc = db.collection("users").document(uid).collection("payments").document()
      val userDoc = db.collection("users").document(uid)
      val batch = db.batch()
      batch.set(
        subDoc,
        mapOf(
          "userId" to uid,
          "planId" to plan.planId,
          "planName" to plan.title,
          "amountInr" to plan.amountInr,
          "status" to "active",
          "autoRenew" to true,
          "paymentRef" to orderRef,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        payDoc,
        mapOf(
          "userId" to uid,
          "purpose" to "subscription",
          "amountInr" to plan.amountInr,
          "gateway" to "GooglePlayBilling",
          "gatewayOrderId" to orderRef,
          "status" to "pending_verification",
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        userDoc,
        mapOf(
          "premiumActive" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      addNotificationInternal(
        uid = uid,
        type = "subscription",
        title = "${plan.title} Activated",
        body = "Enjoy ad-free short videos & Gold Crown badge ($orderRef).",
      )
      Result.success(orderRef)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun cancelSubscription(subscriptionId: String): Result<Unit> {
    var path = "users/subscriptions"
    return try {
      val uid = requireUserId()
      require(subscriptionId.isNotBlank()) { "Subscription ID missing." }
      val subDoc =
        db.collection("users").document(uid).collection("subscriptions").document(subscriptionId)
      path = subDoc.path
      val batch = db.batch()
      batch.update(
        subDoc,
        mapOf(
          "status" to "cancelled",
          "autoRenew" to false,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        db.collection("users").document(uid),
        mapOf(
          "premiumActive" to false,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun markNotificationRead(notifId: String): Result<Unit> {
    var path = "users/notifications"
    return try {
      val uid = requireUserId()
      val doc = db.collection("users").document(uid).collection("notifications").document(notifId)
      path = doc.path
      doc.update(mapOf("read" to true)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun blockUser(targetUserId: String, targetUsername: String): Result<Unit> {
    var path = "users/blockedUsers"
    return try {
      val uid = requireUserId()
      require(targetUserId != uid) { "Cannot block your own account." }
      val doc =
        db.collection("users").document(uid).collection("blockedUsers").document(targetUserId)
      path = doc.path
      doc.set(
        mapOf(
          "userId" to uid,
          "blockedUserId" to targetUserId,
          "blockedUsername" to targetUsername.take(35),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun unblockUser(targetUserId: String): Result<Unit> {
    var path = "users/blockedUsers"
    return try {
      val uid = requireUserId()
      val doc =
        db.collection("users").document(uid).collection("blockedUsers").document(targetUserId)
      path = doc.path
      doc.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteOwnAccountRecord(): Result<Unit> {
    var path = "users"
    return try {
      val uid = requireUserId()
      path = "users/$uid"
      db.collection("users").document(uid).collection("private").document("info").delete().await()
      db.collection("users").document(uid).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private suspend fun addNotificationInternal(
    uid: String,
    type: String,
    title: String,
    body: String,
  ) {
    runCatching {
      db.collection("users").document(uid).collection("notifications").document()
        .set(
          mapOf(
            "userId" to uid,
            "type" to type,
            "title" to title.take(100),
            "body" to body.take(240),
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    }
  }

  private fun logStreamErrorIfActive(
    error: Throwable,
    uid: String,
    op: OperationType,
    path: String,
  ) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(toLog, op, path)
    }
  }
}
