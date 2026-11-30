package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LoopPreferences
import com.example.data.LoopSocialRepository
import com.example.model.AudioTrack
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.CreatorVerificationApp
import com.example.model.FaqItem
import com.example.model.LiveMessage
import com.example.model.LiveSession
import com.example.model.LoopSocialCatalog
import com.example.model.PlatformSettings
import com.example.model.SavedAudio
import com.example.model.SupportTicket
import com.example.model.UiState
import com.example.model.UserProfile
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

class LoopSocialViewModel(
  private val socialRepo: LoopSocialRepository,
  private val prefs: LoopPreferences,
  private val currentUserId: String,
) : ViewModel() {

  private val _socialEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val socialEvent: SharedFlow<String> = _socialEvent.asSharedFlow()

  private val _activeConversationId = MutableStateFlow<String?>(null)
  val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

  private val _activeLiveSessionId = MutableStateFlow<String?>(null)
  val activeLiveSessionId: StateFlow<String?> = _activeLiveSessionId.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  val themeMode: StateFlow<String> =
    prefs.themeMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "dark")

  val appLanguage: StateFlow<String> =
    prefs.appLanguage.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "en")

  val allowMessagesFrom: StateFlow<String> =
    prefs.allowMessagesFrom.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "everyone")

  val notInterestedIds: StateFlow<Set<String>> =
    prefs.notInterestedVideoIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

  val recentSearches: StateFlow<List<String>> =
    prefs.recentSearches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val audioLibrary: StateFlow<UiState<List<AudioTrack>>> =
    socialRepo.observeAudioLibrary()
      .map { remote ->
        val ids = remote.map { it.id }.toSet()
        remote + LoopSocialCatalog.licensedStarterTracks.filter { it.id !in ids }
      }
      .asUiState("audio library")

  val savedAudio: StateFlow<UiState<List<SavedAudio>>> =
    socialRepo.observeSavedAudio(currentUserId).asUiState("saved audio")

  val conversations: StateFlow<UiState<List<Conversation>>> =
    socialRepo.observeConversations(currentUserId).asUiState("conversations")

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeMessages: StateFlow<UiState<List<ChatMessage>>> =
    _activeConversationId
      .flatMapLatest { convId ->
        if (convId.isNullOrBlank()) flowOf(emptyList())
        else socialRepo.observeMessages(convId)
      }
      .asUiState("messages")

  val liveSessions: StateFlow<UiState<List<LiveSession>>> =
    socialRepo.observeLiveSessions().asUiState("live sessions")

  @OptIn(ExperimentalCoroutinesApi::class)
  val activeLiveMessages: StateFlow<UiState<List<LiveMessage>>> =
    _activeLiveSessionId
      .flatMapLatest { sessionId ->
        if (sessionId.isNullOrBlank()) flowOf(emptyList())
        else socialRepo.observeLiveMessages(sessionId)
      }
      .asUiState("live chat")

  val verifications: StateFlow<UiState<List<CreatorVerificationApp>>> =
    socialRepo.observeVerifications(currentUserId).asUiState("verifications")

  val faqs: StateFlow<UiState<List<FaqItem>>> =
    socialRepo.observeFaqs().asUiState("faqs")

  val supportTickets: StateFlow<UiState<List<SupportTicket>>> =
    socialRepo.observeSupportTickets(currentUserId).asUiState("support tickets")

  val platformSettings: StateFlow<PlatformSettings> =
    socialRepo.observePlatformSettings()
      .catch { emit(PlatformSettings()) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

  fun setThemeMode(mode: String) {
    viewModelScope.launch { prefs.setThemeMode(mode) }
  }

  fun setAppLanguage(code: String) {
    viewModelScope.launch { prefs.setAppLanguage(code) }
  }

  fun setAllowMessagesFrom(policy: String) {
    viewModelScope.launch {
      prefs.setAllowMessagesFrom(policy)
      _socialEvent.tryEmit("Chat privacy updated")
    }
  }

  fun markNotInterested(videoId: String) {
    viewModelScope.launch {
      prefs.markNotInterested(videoId)
      _socialEvent.tryEmit("Got it — showing fewer reels like this")
    }
  }

  fun recordSearch(query: String) {
    viewModelScope.launch { prefs.addSearchHistory(query) }
  }

  fun clearSearches() {
    viewModelScope.launch { prefs.clearSearchHistory() }
  }

  fun toggleSaveAudio(track: AudioTrack, currentlySaved: Boolean) {
    viewModelScope.launch {
      socialRepo.toggleSaveAudio(track, currentlySaved)
        .onSuccess { saved ->
          _socialEvent.tryEmit(if (saved) "Audio saved" else "Removed from saved audio")
        }
        .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Audio action failed") }
    }
  }

  fun publishOriginalAudio(title: String, artist: String, category: String, url: String) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        socialRepo.publishOriginalAudio(title, artist, category, url, 30L)
          .onSuccess { _socialEvent.tryEmit("Original sound added to library") }
          .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Failed to publish audio") }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun openConversation(convId: String?) {
    _activeConversationId.value = convId
    if (!convId.isNullOrBlank()) {
      viewModelScope.launch { socialRepo.markConversationRead(convId) }
    }
  }

  fun startConversationWith(myProfile: UserProfile, peerProfile: UserProfile, onOpened: (String) -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        socialRepo.getOrCreateConversation(myProfile, peerProfile)
          .onSuccess { convId ->
            _activeConversationId.value = convId
            onOpened(convId)
          }
          .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Could not open chat") }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun sendMessage(convId: String, peerId: String, senderUsername: String, text: String, mediaUrl: String? = null, mediaType: String = "text") {
    viewModelScope.launch {
      socialRepo.sendMessage(convId, peerId, senderUsername, text, mediaUrl, mediaType)
        .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Failed to send message") }
    }
  }

  fun setTyping(convId: String, isTyping: Boolean) {
    viewModelScope.launch { socialRepo.setTypingState(convId, isTyping) }
  }

  fun deleteMessage(convId: String, msgId: String) {
    viewModelScope.launch {
      socialRepo.deleteOwnMessage(convId, msgId)
        .onSuccess { _socialEvent.tryEmit("Message deleted") }
        .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Could not delete message") }
    }
  }

  fun openLiveSession(sessionId: String?) {
    _activeLiveSessionId.value = sessionId
  }

  fun startLiveSession(profile: UserProfile, title: String, category: String, matureWarning: Boolean, onCreated: (String) -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        socialRepo.createLiveSession(profile, title, category, matureWarning)
          .onSuccess { id ->
            _activeLiveSessionId.value = id
            _socialEvent.tryEmit("Live session room created")
            onCreated(id)
          }
          .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Could not create live room") }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun endLiveSession(sessionId: String) {
    viewModelScope.launch {
      socialRepo.endLiveSession(sessionId)
        .onSuccess { _socialEvent.tryEmit("Live session ended") }
        .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Failed to end session") }
    }
  }

  fun sendLiveChat(sessionId: String, username: String, text: String, reactionEmoji: String? = null) {
    viewModelScope.launch {
      socialRepo.sendLiveMessage(sessionId, username, text, reactionEmoji)
        .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Could not send live chat") }
    }
  }

  fun submitVerification(legalName: String, handle: String, category: String, idRef: String, portfolio: String, onDone: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        socialRepo.submitVerificationApp(legalName, handle, category, idRef, portfolio)
          .onSuccess {
            _socialEvent.tryEmit("Verification application submitted for admin review")
            onDone()
          }
          .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Verification submission failed") }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun submitSupportTicket(username: String, category: String, subject: String, description: String, onDone: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        socialRepo.submitSupportTicket(username, category, subject, description)
          .onSuccess { id ->
            _socialEvent.tryEmit("Support ticket #$id created")
            onDone()
          }
          .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Could not submit ticket") }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun exportMyData(onJsonReady: (String) -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        socialRepo.buildUserExportJson()
          .onSuccess(onJsonReady)
          .onFailure { _socialEvent.tryEmit(it.localizedMessage ?: "Data export failed") }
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
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  private companion object {
    const val TAG = "LoopSocialVM"
  }
}
