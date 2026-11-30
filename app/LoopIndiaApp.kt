package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AdMobPolicyController
import com.example.data.LocalizedLabels
import com.example.data.LoopPreferences
import com.example.data.LoopSocialRepository
import com.example.data.LoopStrings
import com.example.data.LoopUserRepository
import com.example.data.LoopVideoRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.model.UiState
import com.example.model.VideoEditorProject
import com.example.ui.theme.LoopIndiaTheme
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite
import com.example.viewmodel.LoopFeedViewModel
import com.example.viewmodel.LoopSessionViewModel
import com.example.viewmodel.LoopSocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class LoopDestination(
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
  EXPLORE(R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
  UPLOAD(R.string.nav_upload, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline, "nav_upload"),
  REWARDS(R.string.nav_rewards, Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard, "nav_rewards"),
  PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
}

private enum class SocialOverlay {
  NONE,
  VIDEO_EDITOR,
  AUDIO_LIBRARY,
  CHAT,
  LIVE_STREAMS,
  HELP_CENTER,
}

private fun LoopDestination.localizedLabel(labels: LocalizedLabels): String = when (this) {
  LoopDestination.HOME -> labels.navHome
  LoopDestination.EXPLORE -> labels.navExplore
  LoopDestination.UPLOAD -> labels.navUpload
  LoopDestination.REWARDS -> labels.navRewards
  LoopDestination.PROFILE -> labels.navProfile
}

@Composable
fun LoopIndiaApp() {
  val context = LocalContext.current
  val loopPrefs = remember(context) { LoopPreferences(context.applicationContext) }
  val themeMode by loopPrefs.themeMode.collectAsStateWithLifecycle(initialValue = "dark")
  val appLanguage by loopPrefs.appLanguage.collectAsStateWithLifecycle(initialValue = "en")

  val authState by remember { Firebase.auth.authStateFlow() }
    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  LoopIndiaTheme(themeMode = themeMode) {
    val user = authState
    if (user == null) {
      AuthAndOnboardingScreen(onAuthSuccess = {})
    } else {
      key(user.uid) {
        AuthenticatedLoopShell(
          uid = user.uid,
          loopPrefs = loopPrefs,
          themeMode = themeMode,
          appLanguage = appLanguage,
        )
      }
    }
  }
}

@Composable
private fun AuthenticatedLoopShell(
  uid: String,
  loopPrefs: LoopPreferences,
  themeMode: String,
  appLanguage: String,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val labels = remember(appLanguage) { LoopStrings.labelsFor(appLanguage) }

  val sessionViewModel: LoopSessionViewModel = viewModel(
    key = "session_$uid",
    factory = viewModelFactory {
      initializer {
        val app = this[APPLICATION_KEY]!!
        LoopSessionViewModel(
          userRepo = LoopUserRepository(app),
          currentUserId = uid,
        )
      }
    },
  )

  val feedViewModel: LoopFeedViewModel = viewModel(
    key = "feed_$uid",
    factory = viewModelFactory {
      initializer {
        val app = this[APPLICATION_KEY]!!
        LoopFeedViewModel(
          videoRepo = LoopVideoRepository(app),
          currentUserId = uid,
        )
      }
    },
  )

  val socialViewModel: LoopSocialViewModel = viewModel(
    key = "social_$uid",
    factory = viewModelFactory {
      initializer {
        val app = this[APPLICATION_KEY]!!
        LoopSocialViewModel(
          socialRepo = LoopSocialRepository(app),
          prefs = loopPrefs,
          currentUserId = uid,
        )
      }
    },
  )

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(sessionViewModel, feedViewModel, socialViewModel) {
    sessionViewModel.bannerMessage.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }
  LaunchedEffect(feedViewModel) {
    feedViewModel.feedEvent.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }
  LaunchedEffect(socialViewModel) {
    socialViewModel.socialEvent.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val userProfileState by sessionViewModel.userProfile.collectAsStateWithLifecycle()
  val privateInfoState by sessionViewModel.privateInfo.collectAsStateWithLifecycle()
  val walletState by sessionViewModel.walletSummary.collectAsStateWithLifecycle()
  val walletTransactionsState by sessionViewModel.walletTransactions.collectAsStateWithLifecycle()
  val rechargeRequestsState by sessionViewModel.rechargeRequests.collectAsStateWithLifecycle()
  val monetizationAppsState by sessionViewModel.monetizationApps.collectAsStateWithLifecycle()
  val subscriptionsState by sessionViewModel.subscriptions.collectAsStateWithLifecycle()
  val paymentsState by sessionViewModel.payments.collectAsStateWithLifecycle()
  val notificationsState by sessionViewModel.notifications.collectAsStateWithLifecycle()
  val blockedUsersState by sessionViewModel.blockedUsers.collectAsStateWithLifecycle()
  val isSessionBusy by sessionViewModel.isBusy.collectAsStateWithLifecycle()

  val publicVideosState by feedViewModel.publicVideos.collectAsStateWithLifecycle()
  val myVideosState by feedViewModel.myVideos.collectAsStateWithLifecycle()
  val publicCreatorsState by feedViewModel.publicCreators.collectAsStateWithLifecycle()
  val bookmarksState by feedViewModel.bookmarks.collectAsStateWithLifecycle()
  val watchHistoryState by feedViewModel.watchHistory.collectAsStateWithLifecycle()
  val followingState by feedViewModel.following.collectAsStateWithLifecycle()
  val draftsState by feedViewModel.drafts.collectAsStateWithLifecycle()
  val activeCommentsState by feedViewModel.activeComments.collectAsStateWithLifecycle()
  val likedVideoIds by feedViewModel.likedVideoIds.collectAsStateWithLifecycle()
  val activeCommentVideoId by feedViewModel.activeCommentVideoId.collectAsStateWithLifecycle()
  val selectedQuality by feedViewModel.selectedQuality.collectAsStateWithLifecycle()
  val isMuted by feedViewModel.isMuted.collectAsStateWithLifecycle()
  val isUploading by feedViewModel.isUploading.collectAsStateWithLifecycle()

  val allowMessagesFrom by socialViewModel.allowMessagesFrom.collectAsStateWithLifecycle()
  val notInterestedIds by socialViewModel.notInterestedIds.collectAsStateWithLifecycle()
  val recentSearches by socialViewModel.recentSearches.collectAsStateWithLifecycle()
  val audioLibraryState by socialViewModel.audioLibrary.collectAsStateWithLifecycle()
  val savedAudioState by socialViewModel.savedAudio.collectAsStateWithLifecycle()
  val conversationsState by socialViewModel.conversations.collectAsStateWithLifecycle()
  val activeConversationId by socialViewModel.activeConversationId.collectAsStateWithLifecycle()
  val activeMessagesState by socialViewModel.activeMessages.collectAsStateWithLifecycle()
  val liveSessionsState by socialViewModel.liveSessions.collectAsStateWithLifecycle()
  val activeLiveSessionId by socialViewModel.activeLiveSessionId.collectAsStateWithLifecycle()
  val activeLiveMessagesState by socialViewModel.activeLiveMessages.collectAsStateWithLifecycle()
  val verificationsState by socialViewModel.verifications.collectAsStateWithLifecycle()
  val faqsState by socialViewModel.faqs.collectAsStateWithLifecycle()
  val supportTicketsState by socialViewModel.supportTickets.collectAsStateWithLifecycle()
  val isSocialBusy by socialViewModel.isBusy.collectAsStateWithLifecycle()

  val userProfile = (userProfileState as? UiState.Success)?.data
  val privateInfo = (privateInfoState as? UiState.Success)?.data
  val followingIds = remember(followingState) {
    (followingState as? UiState.Success)?.data?.map { it.creatorId }?.toSet().orEmpty()
  }
  val bookmarkedIds = remember(bookmarksState) {
    (bookmarksState as? UiState.Success)?.data?.map { it.videoId }?.toSet().orEmpty()
  }
  val blockedUserIds = remember(blockedUsersState) {
    (blockedUsersState as? UiState.Success)?.data?.map { it.blockedUserId }?.toSet().orEmpty()
  }
  val watchHistoryList = remember(watchHistoryState) {
    (watchHistoryState as? UiState.Success)?.data.orEmpty()
  }
  val realCreatorIds = remember(publicCreatorsState) {
    (publicCreatorsState as? UiState.Success)?.data?.map { it.userId }?.toSet().orEmpty()
  }
  val verifiedCreatorIds = remember(publicCreatorsState) {
    (publicCreatorsState as? UiState.Success)?.data
      ?.filter { it.verifiedCreator || it.monetizedCreator }
      ?.map { it.userId }
      ?.toSet()
      .orEmpty()
  }

  var currentDestination by remember { mutableStateOf(LoopDestination.HOME) }
  var rewardsShowPremium by remember { mutableStateOf(false) }
  var activeOverlay by remember { mutableStateOf(SocialOverlay.NONE) }
  var editorDraftProject by remember { mutableStateOf(VideoEditorProject()) }
  var appliedEditorProject by remember { mutableStateOf<VideoEditorProject?>(null) }

  BackHandler(enabled = activeOverlay == SocialOverlay.NONE && currentDestination != LoopDestination.HOME) {
    currentDestination = LoopDestination.HOME
  }

  Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    ) {
      val useNavRail = maxWidth >= 600.dp

      Row(modifier = Modifier.fillMaxSize()) {
        if (useNavRail) {
          NavigationRail(
            containerColor = LoopNavyDeep,
            contentColor = LoopWhite,
            modifier = Modifier
              .fillMaxHeight()
              .statusBarsPadding(),
          ) {
            Spacer(Modifier.weight(0.2f))
            LoopDestination.entries.forEach { dest ->
              val selected = currentDestination == dest
              val label = dest.localizedLabel(labels)
              NavigationRailItem(
                selected = selected,
                onClick = {
                  if (dest != LoopDestination.REWARDS) rewardsShowPremium = false
                  currentDestination = dest
                },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = label,
                  )
                },
                label = { Text(label) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = LoopOrange,
                  selectedTextColor = LoopOrange,
                  indicatorColor = LoopNavySurface,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
            Spacer(Modifier.weight(1f))
          }
        }

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          bottomBar = {
            if (!useNavRail && activeOverlay == SocialOverlay.NONE) {
              NavigationBar(
                containerColor = LoopNavyDeep,
                contentColor = LoopWhite,
              ) {
                LoopDestination.entries.forEach { dest ->
                  val selected = currentDestination == dest
                  val label = dest.localizedLabel(labels)
                  NavigationBarItem(
                    selected = selected,
                    onClick = {
                      if (dest != LoopDestination.REWARDS) rewardsShowPremium = false
                      currentDestination = dest
                    },
                    icon = {
                      Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = label,
                      )
                    },
                    label = {
                      Text(
                        text = label,
                        maxLines = 1,
                      )
                    },
                    colors = NavigationBarItemDefaults.colors(
                      selectedIconColor = LoopOrange,
                      selectedTextColor = LoopOrange,
                      indicatorColor = LoopNavySurface,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.testTag(dest.testTag),
                  )
                }
              }
            }
          },
          modifier = Modifier.weight(1f),
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(bottom = innerPadding.calculateBottomPadding()),
          ) {
            when (currentDestination) {
              LoopDestination.HOME -> {
                HomeFeedScreen(
                  currentUserId = uid,
                  userProfile = userProfile,
                  videosState = publicVideosState,
                  followingIds = followingIds,
                  bookmarkedIds = bookmarkedIds,
                  likedVideoIds = likedVideoIds,
                  blockedUserIds = blockedUserIds,
                  notInterestedIds = notInterestedIds,
                  verifiedCreatorIds = verifiedCreatorIds,
                  watchHistory = watchHistoryList,
                  realCreatorIds = realCreatorIds,
                  selectedQuality = selectedQuality,
                  isMuted = isMuted,
                  commentsState = activeCommentsState,
                  activeCommentVideoId = activeCommentVideoId,
                  onSelectQuality = feedViewModel::setQuality,
                  onToggleMute = feedViewModel::toggleMute,
                  onCheckLikeStatus = feedViewModel::checkLikeStatus,
                  onToggleLike = { video ->
                    feedViewModel.toggleLike(video) {
                      sessionViewModel.claimEngagementReward(
                        type = "like_reward",
                        points = 2L,
                        title = "Liked @${video.creatorUsername}'s reel",
                      )
                    }
                  },
                  onToggleBookmark = feedViewModel::toggleBookmark,
                  onToggleFollow = { video, currentlyFollowing, isReal ->
                    feedViewModel.toggleFollow(
                      creatorId = video.creatorId,
                      creatorUsername = video.creatorUsername,
                      currentlyFollowing = currentlyFollowing,
                      isRealFirestoreUser = isReal,
                    )
                  },
                  onOpenComments = feedViewModel::openComments,
                  onPostComment = { video, text, parentId ->
                    val uname = userProfile?.username?.takeIf { it.isNotBlank() } ?: "loop_user"
                    feedViewModel.addComment(video, uname, text, parentId)
                  },
                  onRecordWatch = { video, watchSec ->
                    feedViewModel.recordWatch(video, watchSec) {
                      sessionViewModel.claimEngagementReward(
                        type = "watch_reward",
                        points = 5L,
                        title = "Watched @${video.creatorUsername}'s reel",
                      )
                    }
                  },
                  onShareVideo = feedViewModel::recordShare,
                  onReportVideo = { video, reason ->
                    feedViewModel.submitReport("video", video.id, reason)
                  },
                  onBlockCreator = { video ->
                    sessionViewModel.blockUser(video.creatorId, video.creatorUsername)
                  },
                  onMarkNotInterested = { video ->
                    socialViewModel.markNotInterested(video.id)
                  },
                  onNavigateToUpload = { currentDestination = LoopDestination.UPLOAD },
                  onNavigateToPremium = {
                    rewardsShowPremium = true
                    currentDestination = LoopDestination.REWARDS
                  },
                )
              }

              LoopDestination.EXPLORE -> {
                ExploreScreen(
                  currentUserId = uid,
                  videosState = publicVideosState,
                  creatorsState = publicCreatorsState,
                  followingIds = followingIds,
                  blockedUserIds = blockedUserIds,
                  recentSearches = recentSearches,
                  onRecordSearch = socialViewModel::recordSearch,
                  onClearSearches = socialViewModel::clearSearches,
                  onToggleFollowCreator = { creator, currentlyFollowing ->
                    feedViewModel.toggleFollow(
                      creatorId = creator.userId,
                      creatorUsername = creator.username,
                      currentlyFollowing = currentlyFollowing,
                      isRealFirestoreUser = true,
                    )
                  },
                  onOpenAudioLibrary = { activeOverlay = SocialOverlay.AUDIO_LIBRARY },
                  onOpenLiveStreams = { activeOverlay = SocialOverlay.LIVE_STREAMS },
                  onOpenChatWithCreator = { peer ->
                    val me = userProfile ?: return@ExploreScreen
                    socialViewModel.startConversationWith(me, peer) {
                      activeOverlay = SocialOverlay.CHAT
                    }
                  },
                )
              }

              LoopDestination.UPLOAD -> {
                UploadScreen(
                  userProfile = userProfile,
                  draftsState = draftsState,
                  myVideosState = myVideosState,
                  isUploading = isUploading,
                  editedProject = appliedEditorProject,
                  onClearEditedProject = { appliedEditorProject = null },
                  onOpenVideoEditor = { sourceUri, durationSec, qualityLabel, soundName ->
                    editorDraftProject = VideoEditorProject(
                      sourceUri = sourceUri,
                      trimStartMs = 0L,
                      trimEndMs = (durationSec * 1000L).coerceIn(10_000L, 60_000L),
                      totalDurationMs = (durationSec * 1000L).coerceAtLeast(10_000L),
                      selectedAudioTitle = soundName,
                      exportQuality = qualityLabel,
                    )
                    activeOverlay = SocialOverlay.VIDEO_EDITOR
                  },
                  onOpenAudioLibrary = { activeOverlay = SocialOverlay.AUDIO_LIBRARY },
                  onPublishVideo = { caption, hashtags, category, soundName, videoUri, thumbPath, durationSec, qualityLabel, onSuccess ->
                    val profile = userProfile ?: return@UploadScreen
                    feedViewModel.publishVideo(
                      profile = profile,
                      caption = caption,
                      hashtags = hashtags,
                      category = category,
                      soundName = soundName,
                      videoUrl = videoUri,
                      thumbnailUrl = thumbPath,
                      durationSec = durationSec,
                      qualityLabel = qualityLabel,
                      onSuccess = {
                        onSuccess()
                        currentDestination = LoopDestination.HOME
                      },
                    )
                  },
                  onSaveDraft = { caption, hashtags, category, soundName, videoUri, durationSec, qualityLabel, onSuccess ->
                    feedViewModel.saveDraft(
                      caption = caption,
                      hashtags = hashtags,
                      category = category,
                      soundName = soundName,
                      localVideoUri = videoUri,
                      durationSec = durationSec,
                      qualityLabel = qualityLabel,
                      onSuccess = onSuccess,
                    )
                  },
                  onDeleteDraft = feedViewModel::deleteDraft,
                  onUpdateVideoCaption = feedViewModel::updateVideoCaption,
                  onDeleteVideo = feedViewModel::deleteVideo,
                )
              }

              LoopDestination.REWARDS -> {
                RewardsAndPlansScreen(
                  userProfile = userProfile,
                  privateInfo = privateInfo,
                  walletState = walletState,
                  transactionsState = walletTransactionsState,
                  rechargeRequestsState = rechargeRequestsState,
                  subscriptionsState = subscriptionsState,
                  paymentsState = paymentsState,
                  isBusy = isSessionBusy,
                  initialShowPremium = rewardsShowPremium,
                  onClaimDailyCheckIn = sessionViewModel::claimDailyCheckIn,
                  onClaimRewardedAd = {
                    sessionViewModel.claimEngagementReward(
                      type = "ad_reward",
                      points = AdMobPolicyController.REWARDED_AD_POINTS,
                      title = "Voluntary Opt-In Rewarded Video",
                    )
                  },
                  onSubmitRecharge = sessionViewModel::submitMobileRecharge,
                  onActivateSubscription = sessionViewModel::activateSubscription,
                  onCancelSubscription = sessionViewModel::cancelSubscription,
                )
              }

              LoopDestination.PROFILE -> {
                ProfileAndCreatorScreen(
                  userProfile = userProfile,
                  privateInfo = privateInfo,
                  myVideosState = myVideosState,
                  bookmarksState = bookmarksState,
                  watchHistoryState = watchHistoryState,
                  monetizationAppsState = monetizationAppsState,
                  verificationsState = verificationsState,
                  notificationsState = notificationsState,
                  blockedUsersState = blockedUsersState,
                  isBusy = isSessionBusy || isSocialBusy,
                  themeMode = themeMode,
                  appLanguage = appLanguage,
                  onThemeModeChange = socialViewModel::setThemeMode,
                  onAppLanguageChange = socialViewModel::setAppLanguage,
                  onUpdateProfile = sessionViewModel::updateProfile,
                  onUpdateNotifPrefs = sessionViewModel::updateNotificationPrefs,
                  onSubmitMonetization = sessionViewModel::submitMonetizationApplication,
                  onSubmitVerification = socialViewModel::submitVerification,
                  onExportData = {
                    socialViewModel.exportMyData { json ->
                      val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "LOOP INDIA Account Data Export")
                        putExtra(Intent.EXTRA_TEXT, json)
                      }
                      context.startActivity(Intent.createChooser(shareIntent, "Export LOOP INDIA Data"))
                    }
                  },
                  onOpenChat = { activeOverlay = SocialOverlay.CHAT },
                  onOpenLive = { activeOverlay = SocialOverlay.LIVE_STREAMS },
                  onOpenHelpCenter = { activeOverlay = SocialOverlay.HELP_CENTER },
                  onMarkNotifRead = sessionViewModel::markNotificationRead,
                  onUnblockUser = sessionViewModel::unblockUser,
                  onDeleteAccount = {
                    sessionViewModel.deleteAccountData {
                      signOutUser(credentialManager, scope)
                    }
                  },
                  onSignOut = {
                    signOutUser(credentialManager, scope)
                  },
                )
              }
            }
          }
        }
      }
    }

    // Full-screen feature overlays (Studio Editor, Audio Library, Direct Chat, Live Rooms, Help Center)
    when (activeOverlay) {
      SocialOverlay.NONE -> Unit
      SocialOverlay.VIDEO_EDITOR -> {
        val tracks = (audioLibraryState as? UiState.Success)?.data.orEmpty()
        VideoEditorScreen(
          initialProject = editorDraftProject,
          audioTracks = tracks,
          onSaveDraft = { edited ->
            val trimmedSec = ((edited.trimEndMs - edited.trimStartMs) / 1000L).coerceIn(10L, 60L)
            feedViewModel.saveDraft(
              caption = edited.overlayText.ifBlank { "Studio Draft" },
              hashtags = listOf("LoopIndia", "Studio"),
              category = "Entertainment",
              soundName = edited.selectedAudioTitle,
              localVideoUri = edited.sourceUri,
              durationSec = trimmedSec,
              qualityLabel = edited.exportQuality,
            ) {
              activeOverlay = SocialOverlay.NONE
            }
          },
          onApplyAndContinue = { edited ->
            appliedEditorProject = edited
            currentDestination = LoopDestination.UPLOAD
            activeOverlay = SocialOverlay.NONE
          },
          onClose = { activeOverlay = SocialOverlay.NONE },
        )
      }
      SocialOverlay.AUDIO_LIBRARY -> {
        AudioLibraryScreen(
          audioLibraryState = audioLibraryState,
          savedAudioState = savedAudioState,
          onToggleSaveAudio = socialViewModel::toggleSaveAudio,
          onUseAudio = { track ->
            appliedEditorProject = (appliedEditorProject ?: editorDraftProject).copy(
              selectedAudioId = track.id,
              selectedAudioTitle = track.title,
              selectedAudioUrl = track.audioUrl,
            )
            currentDestination = LoopDestination.UPLOAD
            activeOverlay = SocialOverlay.NONE
          },
          onPublishOriginalAudio = socialViewModel::publishOriginalAudio,
          onReportAudioCopyright = { track, reason ->
            feedViewModel.submitReport("audio", track.id, reason)
          },
          onClose = { activeOverlay = SocialOverlay.NONE },
        )
      }
      SocialOverlay.CHAT -> {
        ChatScreen(
          currentUserId = uid,
          userProfile = userProfile,
          conversationsState = conversationsState,
          activeConversationId = activeConversationId,
          messagesState = activeMessagesState,
          creatorsState = publicCreatorsState,
          blockedUserIds = blockedUserIds,
          allowMessagesFrom = allowMessagesFrom,
          onChangeChatPrivacy = socialViewModel::setAllowMessagesFrom,
          onSelectConversation = socialViewModel::openConversation,
          onStartConversation = { peer ->
            val me = userProfile ?: return@ChatScreen
            socialViewModel.startConversationWith(me, peer) {}
          },
          onSendMessage = { convId, peerId, text, mediaUrl, mediaType ->
            socialViewModel.sendMessage(
              convId = convId,
              peerId = peerId,
              senderUsername = userProfile?.username ?: "loop_user",
              text = text,
              mediaUrl = mediaUrl,
              mediaType = mediaType,
            )
          },
          onSetTyping = socialViewModel::setTyping,
          onDeleteMessage = socialViewModel::deleteMessage,
          onBlockPeer = sessionViewModel::blockUser,
          onReportConversation = { convId ->
            feedViewModel.submitReport("message", convId, "Direct message abuse or spam")
          },
          onClose = { activeOverlay = SocialOverlay.NONE },
        )
      }
      SocialOverlay.LIVE_STREAMS -> {
        LiveStreamScreen(
          currentUserId = uid,
          userProfile = userProfile,
          sessionsState = liveSessionsState,
          activeSessionId = activeLiveSessionId,
          liveMessagesState = activeLiveMessagesState,
          onSelectSession = socialViewModel::openLiveSession,
          onCreateSession = { title, category, mature ->
            val me = userProfile ?: return@LiveStreamScreen
            socialViewModel.startLiveSession(me, title, category, mature) {}
          },
          onEndSession = socialViewModel::endLiveSession,
          onSendLiveChat = { sessionId, text, emoji ->
            socialViewModel.sendLiveChat(
              sessionId = sessionId,
              username = userProfile?.username ?: "loop_user",
              text = text,
              reactionEmoji = emoji,
            )
          },
          onReportLiveSession = { session ->
            feedViewModel.submitReport("live_session", session.id, "Inappropriate live room content")
          },
          onClose = { activeOverlay = SocialOverlay.NONE },
        )
      }
      SocialOverlay.HELP_CENTER -> {
        HelpCenterScreen(
          faqsState = faqsState,
          ticketsState = supportTicketsState,
          isBusy = isSocialBusy,
          onSubmitTicket = { cat, subject, desc, onDone ->
            socialViewModel.submitSupportTicket(
              username = userProfile?.username ?: "loop_user",
              category = cat,
              subject = subject,
              description = desc,
              onDone = onDone,
            )
          },
          onClose = { activeOverlay = SocialOverlay.NONE },
        )
      }
    }
  }
}
