package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LoopUserRepository
import com.example.model.BlockedUser
import com.example.model.MonetizationApplication
import com.example.model.NotificationItem
import com.example.model.PaymentRecord
import com.example.model.RechargePlan
import com.example.model.RechargeRequest
import com.example.model.SubscriptionPlan
import com.example.model.SubscriptionRecord
import com.example.model.UiState
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.example.model.WalletSummary
import com.example.model.WalletTransaction
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LoopSessionViewModel(
  private val userRepo: LoopUserRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _bannerMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val bannerMessage: SharedFlow<String> = _bannerMessage.asSharedFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  init {
    viewModelScope.launch {
      val fbUser = Firebase.auth.currentUser
      userRepo.ensureUserInitialized(
        uid = currentUserId,
        email = fbUser?.email,
        displayName = fbUser?.displayName,
        avatarUrl = fbUser?.photoUrl?.toString(),
      ).onFailure { err ->
        _bannerMessage.tryEmit(err.localizedMessage ?: "Failed to initialize profile")
      }
    }
  }

  val userProfile: StateFlow<UiState<UserProfile?>> =
    userRepo.observeUserProfile(currentUserId).asUiState("profile")

  val privateInfo: StateFlow<UiState<UserPrivateInfo?>> =
    userRepo.observePrivateInfo(currentUserId).asUiState("private info")

  val walletSummary: StateFlow<UiState<WalletSummary?>> =
    userRepo.observeWalletSummary(currentUserId).asUiState("wallet")

  val walletTransactions: StateFlow<UiState<List<WalletTransaction>>> =
    userRepo.observeWalletTransactions(currentUserId).asUiState("wallet ledger")

  val rechargeRequests: StateFlow<UiState<List<RechargeRequest>>> =
    userRepo.observeRechargeRequests(currentUserId).asUiState("recharge history")

  val monetizationApps: StateFlow<UiState<List<MonetizationApplication>>> =
    userRepo.observeMonetizationApplications(currentUserId).asUiState("monetization")

  val subscriptions: StateFlow<UiState<List<SubscriptionRecord>>> =
    userRepo.observeSubscriptions(currentUserId).asUiState("subscriptions")

  val payments: StateFlow<UiState<List<PaymentRecord>>> =
    userRepo.observePayments(currentUserId).asUiState("payments")

  val notifications: StateFlow<UiState<List<NotificationItem>>> =
    userRepo.observeNotifications(currentUserId).asUiState("notifications")

  val blockedUsers: StateFlow<UiState<List<BlockedUser>>> =
    userRepo.observeBlockedUsers(currentUserId).asUiState("blocked users")

  fun updateProfile(
    username: String,
    displayName: String,
    bio: String,
    accountRole: String,
    profileVisibility: String,
    interests: List<String>,
    mobileNumber: String?,
    onSuccess: () -> Unit = {},
  ) {
    runAction {
      userRepo.updateUserProfile(
        username = username,
        displayName = displayName,
        bio = bio,
        accountRole = accountRole,
        profileVisibility = profileVisibility,
        interests = interests,
        mobileNumber = mobileNumber,
      ).onSuccess {
        _bannerMessage.tryEmit("Profile updated")
        onSuccess()
      }.onFailure {
        _bannerMessage.tryEmit(it.localizedMessage ?: "Profile update failed")
      }
    }
  }

  fun updateNotificationPrefs(
    notifLikes: Boolean,
    notifComments: Boolean,
    notifFollowers: Boolean,
    notifRewards: Boolean,
    notifMonetization: Boolean,
  ) {
    runAction {
      userRepo.updateNotificationPrefs(
        notifLikes = notifLikes,
        notifComments = notifComments,
        notifFollowers = notifFollowers,
        notifRewards = notifRewards,
        notifMonetization = notifMonetization,
      ).onSuccess {
        _bannerMessage.tryEmit("Notification preferences saved")
      }.onFailure {
        _bannerMessage.tryEmit(it.localizedMessage ?: "Could not save preferences")
      }
    }
  }

  fun claimDailyCheckIn() {
    runAction {
      userRepo.claimDailyCheckIn()
        .onSuccess { pts -> _bannerMessage.tryEmit("Check-in claimed: +$pts Loop Points!") }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Check-in unavailable") }
    }
  }

  fun claimEngagementReward(type: String, points: Long, title: String) {
    viewModelScope.launch {
      userRepo.claimEngagementReward(type, points, title)
        .onSuccess { _bannerMessage.tryEmit("+$points pts: $title") }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Daily limit reached") }
    }
  }

  fun submitMobileRecharge(mobileNumber: String, operator: String, plan: RechargePlan) {
    runAction {
      userRepo.submitMobileRecharge(mobileNumber, operator, plan)
        .onSuccess { txnId ->
          _bannerMessage.tryEmit("Recharge $txnId submitted (pending provider verification).")
        }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Recharge failed") }
    }
  }

  fun submitMonetizationApplication(
    channelName: String,
    followersCount: Long,
    feeAccepted: Boolean,
    onSuccess: () -> Unit = {},
  ) {
    runAction {
      userRepo.submitMonetizationApplication(channelName, followersCount, feeAccepted)
        .onSuccess {
          _bannerMessage.tryEmit("Monetization application submitted for admin verification.")
          onSuccess()
        }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Application failed") }
    }
  }

  fun activateSubscription(plan: SubscriptionPlan) {
    runAction {
      userRepo.activateSubscription(plan)
        .onSuccess { ref -> _bannerMessage.tryEmit("${plan.title} active ($ref)") }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Subscription failed") }
    }
  }

  fun cancelSubscription(subscriptionId: String) {
    runAction {
      userRepo.cancelSubscription(subscriptionId)
        .onSuccess { _bannerMessage.tryEmit("Subscription auto-renewal cancelled") }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Could not cancel") }
    }
  }

  fun markNotificationRead(notifId: String) {
    viewModelScope.launch {
      userRepo.markNotificationRead(notifId)
    }
  }

  fun blockUser(targetUserId: String, targetUsername: String) {
    runAction {
      userRepo.blockUser(targetUserId, targetUsername)
        .onSuccess { _bannerMessage.tryEmit("Blocked @$targetUsername") }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Could not block user") }
    }
  }

  fun unblockUser(targetUserId: String) {
    runAction {
      userRepo.unblockUser(targetUserId)
        .onSuccess { _bannerMessage.tryEmit("User unblocked") }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Could not unblock") }
    }
  }

  fun deleteAccountData(onDeleted: () -> Unit) {
    runAction {
      userRepo.deleteOwnAccountRecord()
        .onSuccess {
          _bannerMessage.tryEmit("Account data removed")
          onDeleted()
        }
        .onFailure { _bannerMessage.tryEmit(it.localizedMessage ?: "Account deletion failed") }
    }
  }

  private fun runAction(block: suspend () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        block()
      } finally {
        _isBusy.value = false
      }
    }
  }

  private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load $label"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private companion object {
    const val TAG = "LoopSessionVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
