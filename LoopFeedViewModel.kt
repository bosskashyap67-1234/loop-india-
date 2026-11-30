package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LoopVideoRepository
import com.example.data.OfficialLaunchStreams
import com.example.model.BookmarkItem
import com.example.model.FollowEdge
import com.example.model.ShortVideo
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VideoComment
import com.example.model.VideoDraft
import com.example.model.WatchHistoryItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LoopFeedViewModel(
  private val videoRepo: LoopVideoRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _feedEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val feedEvent: SharedFlow<String> = _feedEvent.asSharedFlow()

  private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
  val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

  private val _activeCommentVideoId = MutableStateFlow<String?>(null)
  val activeCommentVideoId: StateFlow<String?> = _activeCommentVideoId.asStateFlow()

  private val _selectedQuality = MutableStateFlow("Auto")
  val selectedQuality: StateFlow<String> = _selectedQuality.asStateFlow()

  private val _isMuted = MutableStateFlow(false)
  val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

  private val _isUploading = MutableStateFlow(false)
  val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

  val publicVideos: StateFlow<UiState<List<ShortVideo>>> =
    videoRepo.observePublicVideos()
      .map { list ->
        if (list.isEmpty()) OfficialLaunchStreams.launchShowcaseVideos
        else list + OfficialLaunchStreams.launchShowcaseVideos
      }
      .asUiState("feed videos")

  val myVideos: StateFlow<UiState<List<ShortVideo>>> =
    videoRepo.observeMyVideos(currentUserId).asUiState("my videos")

  val publicCreators: StateFlow<UiState<List<UserProfile>>> =
    videoRepo.observePublicCreators().asUiState("creators")

  val bookmarks: StateFlow<UiState<List<BookmarkItem>>> =
    videoRepo.observeBookmarks(currentUserId).asUiState("saved videos")

  val watchHistory: StateFlow<UiState<List<WatchHistoryItem>>> =
    videoRepo.observeWatchHistory(currentUserId).asUiState("watch history")

  val following: StateFlow<UiState<List<FollowEdge>>> =
    videoRepo.observeFollowing(currentUserId).asUiState("following")

  val drafts: StateFlow<UiState<List<VideoDraft>>> =
    videoRepo.observeDrafts(currentUserId).asUiState("drafts")

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeComments: StateFlow<UiState<List<VideoComment>>> =
    _activeCommentVideoId
      .flatMapLatest { vidId ->
        if (vidId.isNullOrBlank() || vidId.startsWith("showcase_")) {
          flowOf(emptyList())
        } else {
          videoRepo.observeComments(vidId)
        }
      }
      .asUiState("comments")

  fun setQuality(quality: String) {
    _selectedQuality.value = quality
  }

  fun toggleMute() {
    _isMuted.value = !_isMuted.value
  }

  fun openComments(videoId: String?) {
    _activeCommentVideoId.value = videoId
  }

  fun checkLikeStatus(videoId: String) {
    if (videoId.startsWith("showcase_")) return
    viewModelScope.launch {
      if (videoRepo.isVideoLikedByMe(videoId)) {
        _likedVideoIds.value = _likedVideoIds.value + videoId
      }
    }
  }

  fun toggleLike(video: ShortVideo, onRewardEligible: () -> Unit = {}) {
    val currentlyLiked = video.id in _likedVideoIds.value
    viewModelScope.launch {
      videoRepo.toggleLike(video, currentlyLiked)
        .onSuccess { nowLiked ->
          _likedVideoIds.value =
            if (nowLiked) _likedVideoIds.value + video.id else _likedVideoIds.value - video.id
          if (nowLiked) onRewardEligible()
        }
        .onFailure { _feedEvent.tryEmit(it.localizedMessage ?: "Like action failed") }
    }
  }

  fun toggleBookmark(video: ShortVideo, currentlySaved: Boolean) {
    viewModelScope.launch {
      videoRepo.toggleBookmark(video, currentlySaved)
        .onSuccess { saved ->
          _feedEvent.tryEmit(if (saved) "Saved to Bookmarks" else "Removed from Bookmarks")
        }
        .onFailure { _feedEvent.tryEmit(it.localizedMessage ?: "Bookmark failed") }
    }
  }

  fun addComment(video: ShortVideo, username: String, text: String, parentCommentId: String? = null) {
    viewModelScope.launch {
      videoRepo.addComment(video, username, text, parentCommentId)
        .onSuccess { _feedEvent.tryEmit("Comment posted") }
        .onFailure { _feedEvent.tryEmit(it.localizedMessage ?: "Comment failed") }
    }
  }

  fun toggleFollow(
    creatorId: String,
    creatorUsername: String,
    currentlyFollowing: Boolean,
    isRealFirestoreUser: Boolean,
  ) {
    viewModelScope.launch {
      videoRepo.toggleFollowCreator(
        creatorId = creatorId,
        creatorUsername = creatorUsername,
        currentlyFollowing = currentlyFollowing,
        isRealFirestoreUser = isRealFirestoreUser,
      ).onSuccess { nowFollowing ->
        _feedEvent.tryEmit(if (nowFollowing) "Following @$creatorUsername" else "Unfollowed @$creatorUsername")
      }.onFailure {
        _feedEvent.tryEmit(it.localizedMessage ?: "Follow action failed")
      }
    }
  }

  fun recordWatch(video: ShortVideo, watchSeconds: Long, onWatchReward: () -> Unit = {}) {
    viewModelScope.launch {
      videoRepo.recordWatchAndView(video, watchSeconds)
        .onSuccess {
          if (watchSeconds >= 10L) onWatchReward()
        }
    }
  }

  fun recordShare(video: ShortVideo) {
    viewModelScope.launch {
      videoRepo.incrementShareCount(video)
    }
  }

  fun publishVideo(
    profile: UserProfile,
    caption: String,
    hashtags: List<String>,
    category: String,
    soundName: String,
    videoUrl: String,
    thumbnailUrl: String?,
    durationSec: Long,
    qualityLabel: String,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isUploading.value = true
      try {
        videoRepo.publishVideo(
          profile = profile,
          caption = caption,
          hashtags = hashtags,
          category = category,
          soundName = soundName,
          videoUrl = videoUrl,
          thumbnailUrl = thumbnailUrl,
          durationSec = durationSec,
          qualityLabel = qualityLabel,
        ).onSuccess {
          _feedEvent.tryEmit("Video published to LOOP INDIA feed!")
          onSuccess()
        }.onFailure {
          _feedEvent.tryEmit(it.localizedMessage ?: "Video upload failed — tap Publish to retry")
        }
      } finally {
        _isUploading.value = false
      }
    }
  }

  fun saveDraft(
    caption: String,
    hashtags: List<String>,
    category: String,
    soundName: String,
    localVideoUri: String,
    durationSec: Long,
    qualityLabel: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      videoRepo.saveDraft(
        caption = caption,
        hashtags = hashtags,
        category = category,
        soundName = soundName,
        localVideoUri = localVideoUri,
        durationSec = durationSec,
        qualityLabel = qualityLabel,
      ).onSuccess {
        _feedEvent.tryEmit("Draft saved")
        onSuccess()
      }.onFailure {
        _feedEvent.tryEmit(it.localizedMessage ?: "Could not save draft")
      }
    }
  }

  fun deleteDraft(draftId: String) {
    viewModelScope.launch {
      videoRepo.deleteDraft(draftId)
        .onSuccess { _feedEvent.tryEmit("Draft deleted") }
        .onFailure { _feedEvent.tryEmit(it.localizedMessage ?: "Could not delete draft") }
    }
  }

  fun updateVideoCaption(videoId: String, newCaption: String) {
    viewModelScope.launch {
      videoRepo.updateVideoCaption(videoId, newCaption)
        .onSuccess { _feedEvent.tryEmit("Video caption updated") }
        .onFailure { _feedEvent.tryEmit(it.localizedMessage ?: "Update failed") }
    }
  }

  fun deleteVideo(videoId: String) {
    viewModelScope.launch {
      videoRepo.deleteVideo(videoId)
        .onSuccess { _feedEvent.tryEmit("Video deleted") }
        .onFailure { _feedEvent.tryEmit(it.localizedMessage ?: "Delete failed") }
    }
  }

  fun submitReport(targetType: String, targetId: String, reason: String, details: String? = null) {
    viewModelScope.launch {
      videoRepo.submitReport(targetType, targetId, reason, details)
        .onSuccess { _feedEvent.tryEmit("Report submitted for moderation review") }
        .onFailure { _feedEvent.tryEmit(it.localizedMessage ?: "Report submission failed") }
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
    const val TAG = "LoopFeedVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
