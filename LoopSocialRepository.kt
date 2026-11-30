package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AudioTrack
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.CreatorVerificationApp
import com.example.model.FaqItem
import com.example.model.LiveMessage
import com.example.model.LiveSession
import com.example.model.PlatformSettings
import com.example.model.SavedAudio
import com.example.model.SupportTicket
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class LoopSocialRepository(private val db: FirebaseFirestore) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in before accessing social features.")
  }

  // --- AUDIO LIBRARY ---

  fun observeAudioLibrary(): Flow<List<AudioTrack>> = flow {
    val uid = requireUserId()
    val path = "audioLibrary"
    emitAll(
      db.collection("audioLibrary")
        .whereEqualTo("copyrightStatus", "cleared")
        .limit(50)
        .snapshots()
        .map { snap ->
          snap.toObjects(AudioTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { err ->
          logStreamErrorIfActive(err, uid, OperationType.LIST, path)
          throw err
        }
    )
  }

  fun observeSavedAudio(uid: String): Flow<List<SavedAudio>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/savedAudio"
    emitAll(
      db.collection("users").document(uid).collection("savedAudio")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(50)
        .snapshots()
        .map { snap ->
          snap.toObjects(SavedAudio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { err ->
          logStreamErrorIfActive(err, currentUid, OperationType.LIST, path)
          throw err
        }
    )
  }

  suspend fun toggleSaveAudio(track: AudioTrack, currentlySaved: Boolean): Result<Boolean> {
    val uid = requireUserId()
    val path = "users/$uid/savedAudio/${track.id}"
    return try {
      val ref = db.collection("users").document(uid).collection("savedAudio").document(track.id)
      if (currentlySaved) {
        ref.delete().await()
        Result.success(false)
      } else {
        ref.set(
          mapOf(
            "userId" to uid,
            "audioId" to track.id,
            "title" to track.title.take(100),
            "artistName" to track.artistName.take(60),
            "audioUrl" to track.audioUrl.take(800),
            "durationSec" to track.durationSec.coerceIn(1L, 120L),
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        Result.success(true)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun publishOriginalAudio(
    title: String,
    artistName: String,
    category: String,
    audioUrl: String,
    durationSec: Long,
  ): Result<String> {
    val uid = requireUserId()
    val path = "audioLibrary"
    return try {
      val docRef = db.collection("audioLibrary").document()
      docRef.set(
        mapOf(
          "title" to title.trim().take(100),
          "artistName" to artistName.trim().take(60),
          "creatorId" to uid,
          "category" to category.take(40),
          "durationSec" to durationSec.coerceIn(5L, 120L),
          "audioUrl" to audioUrl.trim().take(800),
          "usageCount" to 0L,
          "licensed" to true,
          "originalSound" to true,
          "copyrightStatus" to "cleared",
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  // --- ONE-TO-ONE CHAT & MESSAGING ---

  fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
    val currentUid = requireUserId()
    val path = "conversations"
    emitAll(
      db.collection("conversations")
        .whereArrayContains("participants", uid)
        .limit(40)
        .snapshots()
        .map { snap ->
          snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .catch { err ->
          logStreamErrorIfActive(err, currentUid, OperationType.LIST, path)
          throw err
        }
    )
  }

  fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
    val currentUid = requireUserId()
    val path = "conversations/$conversationId/messages"
    emitAll(
      db.collection("conversations").document(conversationId).collection("messages")
        .whereEqualTo("conversationId", conversationId)
        .limit(80)
        .snapshots()
        .map { snap ->
          snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { err ->
          logStreamErrorIfActive(err, currentUid, OperationType.LIST, path)
          throw err
        }
    )
  }

  suspend fun getOrCreateConversation(
    myProfile: UserProfile,
    peerProfile: UserProfile,
    status: String = "active",
  ): Result<String> {
    val uid = requireUserId()
    val sorted = listOf(uid, peerProfile.userId).sorted()
    val convId = "${sorted[0]}__${sorted[1]}"
    val path = "conversations/$convId"
    return try {
      val docRef = db.collection("conversations").document(convId)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        docRef.set(
          mapOf(
            "participants" to sorted,
            "participantNames" to mapOf(
              uid to myProfile.username,
              peerProfile.userId to peerProfile.username,
            ),
            "lastMessage" to "",
            "lastSenderId" to uid,
            "unreadCounts" to mapOf(uid to 0L, peerProfile.userId to 0L),
            "typingUsers" to mapOf(uid to false, peerProfile.userId to false),
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(convId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun sendMessage(
    conversationId: String,
    peerId: String,
    senderUsername: String,
    text: String,
    mediaUrl: String? = null,
    mediaType: String = "text",
  ): Result<Unit> {
    val uid = requireUserId()
    val path = "conversations/$conversationId/messages"
    return try {
      val cleanText = text.trim().take(1000)
      require(cleanText.isNotEmpty() || !mediaUrl.isNullOrBlank()) { "Message cannot be empty." }
      val convRef = db.collection("conversations").document(conversationId)
      val msgRef = convRef.collection("messages").document()
      val previewText =
        if (cleanText.isNotBlank()) cleanText.take(120)
        else if (mediaType == "video") "Shared a video" else "Shared a photo"

      val batch = db.batch()
      batch.set(
        msgRef,
        mapOf(
          "conversationId" to conversationId,
          "senderId" to uid,
          "senderUsername" to senderUsername.take(35),
          "text" to cleanText,
          "mediaUrl" to mediaUrl?.take(800),
          "mediaType" to mediaType,
          "readBy" to listOf(uid),
          "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      )
      batch.update(
        convRef,
        mapOf(
          "lastMessage" to previewText,
          "lastSenderId" to uid,
          "unreadCounts.$peerId" to FieldValue.increment(1L),
          "typingUsers.$uid" to false,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun setTypingState(conversationId: String, isTyping: Boolean) {
    val uid = auth.currentUser?.uid ?: return
    runCatching {
      db.collection("conversations").document(conversationId)
        .update(
          mapOf(
            "typingUsers.$uid" to isTyping,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
    }
  }

  suspend fun markConversationRead(conversationId: String) {
    val uid = auth.currentUser?.uid ?: return
    runCatching {
      db.collection("conversations").document(conversationId)
        .update(
          mapOf(
            "unreadCounts.$uid" to 0L,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
    }
  }

  suspend fun deleteOwnMessage(conversationId: String, messageId: String): Result<Unit> {
    val uid = requireUserId()
    val path = "conversations/$conversationId/messages/$messageId"
    return try {
      val ref = db.collection("conversations").document(conversationId)
        .collection("messages").document(messageId)
      val snap = ref.get().await()
      check(snap.getString("senderId") == uid) { "You can only delete your own messages." }
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- LIVE STREAMING ---

  fun observeLiveSessions(): Flow<List<LiveSession>> = flow {
    val uid = requireUserId()
    val path = "liveSessions"
    emitAll(
      db.collection("liveSessions")
        .limit(40)
        .snapshots()
        .map { snap ->
          snap.toObjects(LiveSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { err ->
          logStreamErrorIfActive(err, uid, OperationType.LIST, path)
          throw err
        }
    )
  }

  fun observeLiveMessages(sessionId: String): Flow<List<LiveMessage>> = flow {
    val uid = requireUserId()
    val path = "liveSessions/$sessionId/messages"
    emitAll(
      db.collection("liveSessions").document(sessionId).collection("messages")
        .whereEqualTo("sessionId", sessionId)
        .limit(60)
        .snapshots()
        .map { snap ->
          snap.toObjects(LiveMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { err ->
          logStreamErrorIfActive(err, uid, OperationType.LIST, path)
          throw err
        }
    )
  }

  suspend fun createLiveSession(
    profile: UserProfile,
    title: String,
    category: String,
    matureWarning: Boolean,
  ): Result<String> {
    val uid = requireUserId()
    val path = "liveSessions"
    return try {
      val cleanTitle = title.trim().take(120)
      require(cleanTitle.length >= 3) { "Live title must be at least 3 characters." }
      val docRef = db.collection("liveSessions").document()
      docRef.set(
        mapOf(
          "hostId" to uid,
          "hostUsername" to profile.username,
          "hostDisplayName" to profile.displayName,
          "title" to cleanTitle,
          "category" to category.take(40),
          "status" to if (DefaultLiveStreamingProvider.isConfigured) "live" else "scheduled",
          "providerName" to DefaultLiveStreamingProvider.providerName,
          "streamChannelId" to "loop_live_${docRef.id.take(10)}",
          "viewerCount" to 0L,
          "reactionCount" to 0L,
          "matureContentWarning" to matureWarning,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun endLiveSession(sessionId: String): Result<Unit> {
    requireUserId()
    val path = "liveSessions/$sessionId"
    return try {
      db.collection("liveSessions").document(sessionId)
        .update(
          mapOf(
            "status" to "ended",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun sendLiveMessage(
    sessionId: String,
    username: String,
    text: String,
    reactionEmoji: String? = null,
  ): Result<Unit> {
    val uid = requireUserId()
    val path = "liveSessions/$sessionId/messages"
    return try {
      val sessionRef = db.collection("liveSessions").document(sessionId)
      val msgRef = sessionRef.collection("messages").document()
      val batch = db.batch()
      batch.set(
        msgRef,
        mapOf(
          "sessionId" to sessionId,
          "senderId" to uid,
          "senderUsername" to username.take(35),
          "text" to text.trim().take(240),
          "reactionEmoji" to reactionEmoji?.take(12),
          "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      )
      if (!reactionEmoji.isNullOrBlank()) {
        batch.update(
          sessionRef,
          mapOf(
            "reactionCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  // --- CREATOR VERIFICATION ---

  fun observeVerifications(uid: String): Flow<List<CreatorVerificationApp>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/creatorVerifications"
    emitAll(
      db.collection("users").document(uid).collection("creatorVerifications")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(10)
        .snapshots()
        .map { snap ->
          snap.toObjects(CreatorVerificationApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { err ->
          logStreamErrorIfActive(err, currentUid, OperationType.LIST, path)
          throw err
        }
    )
  }

  suspend fun submitVerificationApp(
    legalName: String,
    handle: String,
    category: String,
    idDocumentRef: String,
    portfolioLink: String,
  ): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid/creatorVerifications"
    return try {
      require(legalName.trim().length >= 2) { "Enter your full legal name." }
      require(idDocumentRef.trim().length >= 4) { "Provide valid ID verification reference." }
      db.collection("users").document(uid).collection("creatorVerifications").document()
        .set(
          mapOf(
            "userId" to uid,
            "legalName" to legalName.trim().take(80),
            "handle" to handle.trim().take(35),
            "category" to category.take(40),
            "idDocumentRef" to idDocumentRef.trim().take(200),
            "portfolioLink" to portfolioLink.trim().take(300),
            "status" to "pending_review",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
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

  // --- HELP CENTER & SUPPORT TICKETS ---

  fun observeFaqs(): Flow<List<FaqItem>> = flow {
    val uid = requireUserId()
    val path = "faqs"
    emitAll(
      db.collection("faqs")
        .limit(30)
        .snapshots()
        .map { snap ->
          val list = snap.toObjects(FaqItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          if (list.isEmpty()) com.example.model.LoopSocialCatalog.defaultFaqs else list
        }
        .catch { err ->
          logStreamErrorIfActive(err, uid, OperationType.LIST, path)
          throw err
        }
    )
  }

  fun observeSupportTickets(uid: String): Flow<List<SupportTicket>> = flow {
    val currentUid = requireUserId()
    val path = "supportTickets"
    emitAll(
      db.collection("supportTickets")
        .whereEqualTo("userId", uid)
        .limit(30)
        .snapshots()
        .map { snap ->
          snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { err ->
          logStreamErrorIfActive(err, currentUid, OperationType.LIST, path)
          throw err
        }
    )
  }

  suspend fun submitSupportTicket(
    username: String,
    category: String,
    subject: String,
    description: String,
  ): Result<String> {
    val uid = requireUserId()
    val path = "supportTickets"
    return try {
      require(subject.trim().length >= 4) { "Enter a concise ticket subject." }
      require(description.trim().length >= 10) { "Describe your issue in at least 10 characters." }
      val docRef = db.collection("supportTickets").document()
      docRef.set(
        mapOf(
          "userId" to uid,
          "username" to username.take(35),
          "category" to category.take(50),
          "subject" to subject.trim().take(120),
          "description" to description.trim().take(1000),
          "status" to "open",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observePlatformSettings(): Flow<PlatformSettings> = flow {
    val uid = requireUserId()
    val path = "platformSettings/public"
    emitAll(
      db.collection("platformSettings").document("public")
        .snapshots()
        .map { snap ->
          snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: PlatformSettings()
        }
        .catch { err ->
          logStreamErrorIfActive(err, uid, OperationType.GET, path)
          throw err
        }
    )
  }

  // --- USER DATA EXPORT (GDPR / DPDP India Compliance) ---

  suspend fun buildUserExportJson(): Result<String> {
    val uid = requireUserId()
    return try {
      val userDoc = db.collection("users").document(uid)
      val profile = userDoc.get().await().data ?: emptyMap<String, Any>()
      val priv = userDoc.collection("private").document("info").get().await().data ?: emptyMap<String, Any>()
      val wallet = userDoc.collection("wallet").document("summary").get().await().data ?: emptyMap<String, Any>()
      val videos = db.collection("videos").whereEqualTo("creatorId", uid).get().await().documents.map { it.data }
      val recharges = userDoc.collection("rechargeRequests").get().await().documents.map { it.data }
      val subs = userDoc.collection("subscriptions").get().await().documents.map { it.data }

      val root = JSONObject().apply {
        put("platform", "LOOP INDIA")
        put("exportedAtEpochMs", System.currentTimeMillis())
        put("userId", uid)
        put("profile", JSONObject(profile.mapValues { it.value.toString() }))
        put("privateInfo", JSONObject(priv.mapValues { it.value.toString() }))
        put("wallet", JSONObject(wallet.mapValues { it.value.toString() }))
        put("uploadedVideosCount", videos.size)
        put("videos", JSONArray(videos.map { JSONObject(it?.mapValues { e -> e.value.toString() } ?: emptyMap<String, String>()) }))
        put("recharges", JSONArray(recharges.map { JSONObject(it?.mapValues { e -> e.value.toString() } ?: emptyMap<String, String>()) }))
        put("subscriptions", JSONArray(subs.map { JSONObject(it?.mapValues { e -> e.value.toString() } ?: emptyMap<String, String>()) }))
      }
      Result.success(root.toString(2))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
