package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BookmarkItem
import com.example.model.FollowEdge
import com.example.model.ShortVideo
import com.example.model.UserProfile
import com.example.model.VideoComment
import com.example.model.VideoDraft
import com.example.model.WatchHistoryItem
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LoopVideoRepository(private val db: FirebaseFirestore) {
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

  fun observePublicVideos(): Flow<List<ShortVideo>> = flow {
    val currentUid = requireUserId()
    val path = "videos"
    emitAll(
      db.collection("videos")
        .whereEqualTo("visibility", "public")
        .limit(50)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeMyVideos(uid: String): Flow<List<ShortVideo>> = flow {
    val currentUid = requireUserId()
    val path = "videos"
    emitAll(
      db.collection("videos")
        .whereEqualTo("creatorId", uid)
        .limit(50)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observePublicCreators(): Flow<List<UserProfile>> = flow {
    val currentUid = requireUserId()
    val path = "users"
    emitAll(
      db.collection("users")
        .whereEqualTo("profileVisibility", "public")
        .limit(30)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeBookmarks(uid: String): Flow<List<BookmarkItem>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/bookmarks"
    emitAll(
      db.collection("users").document(uid).collection("bookmarks")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(BookmarkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeWatchHistory(uid: String): Flow<List<WatchHistoryItem>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/watchHistory"
    emitAll(
      db.collection("users").document(uid).collection("watchHistory")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .limit(30)
        .snapshots()
        .map { it.toObjects(WatchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeFollowing(uid: String): Flow<List<FollowEdge>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/following"
    emitAll(
      db.collection("users").document(uid).collection("following")
        .snapshots()
        .map { it.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeDrafts(uid: String): Flow<List<VideoDraft>> = flow {
    val currentUid = requireUserId()
    val path = "users/$uid/drafts"
    emitAll(
      db.collection("users").document(uid).collection("drafts")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(VideoDraft::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  fun observeComments(videoId: String): Flow<List<VideoComment>> = flow {
    val currentUid = requireUserId()
    val path = "videos/$videoId/comments"
    emitAll(
      db.collection("videos").document(videoId).collection("comments")
        .whereEqualTo("videoId", videoId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          logStreamErrorIfActive(error, currentUid, OperationType.LIST, path)
          throw error
        }
    )
  }

  suspend fun isVideoLikedByMe(videoId: String): Boolean {
    return try {
      val uid = requireUserId()
      db.collection("videos").document(videoId).collection("likes").document(uid).get().await().exists()
    } catch (_: Exception) {
      false
    }
  }

  suspend fun publishVideo(
    profile: UserProfile,
    caption: String,
    hashtags: List<String>,
    category: String,
    soundName: String,
    videoUrl: String,
    thumbnailUrl: String?,
    durationSec: Long,
    qualityLabel: String,
  ): Result<String> {
    var path = "videos"
    return try {
      val uid = requireUserId()
      val cleanCaption = caption.trim()
      require(cleanCaption.length in 1..220) { "Caption must be 1 to 220 characters." }
      require(durationSec in 10L..60L) { "Video duration must be between 10 and 60 seconds." }
      require(videoUrl.isNotBlank()) { "Please select or record a video first." }

      val docRef = db.collection("videos").document()
      path = docRef.path
      val cleanTags =
        hashtags
          .map { it.trim().removePrefix("#") }
          .filter { it.isNotBlank() }
          .distinct()
          .take(10)
      val payload =
        mapOf(
          "creatorId" to uid,
          "creatorUsername" to (profile.username.ifBlank { "creator" }).take(35),
          "creatorDisplayName" to (profile.displayName.ifBlank { "Loop Creator" }).take(60),
          "creatorAvatarUrl" to profile.avatarUrl?.take(590),
          "caption" to cleanCaption,
          "hashtags" to cleanTags,
          "category" to category.take(40),
          "soundName" to soundName.ifBlank { "Original Sound - LOOP INDIA" }.take(100),
          "videoUrl" to videoUrl.take(790),
          "thumbnailUrl" to thumbnailUrl?.take(790),
          "durationSec" to durationSec,
          "qualityLabel" to (if (qualityLabel in listOf("1080p", "720p", "480p", "360p")) qualityLabel else "720p"),
          "likesCount" to 0L,
          "commentsCount" to 0L,
          "sharesCount" to 0L,
          "viewsCount" to 0L,
          "savesCount" to 0L,
          "visibility" to "public",
          "sponsored" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveDraft(
    caption: String,
    hashtags: List<String>,
    category: String,
    soundName: String,
    localVideoUri: String,
    durationSec: Long,
    qualityLabel: String,
  ): Result<Unit> {
    var path = "users/drafts"
    return try {
      val uid = requireUserId()
      require(localVideoUri.isNotBlank()) { "Select or record a video before saving a draft." }
      val docRef = db.collection("users").document(uid).collection("drafts").document()
      path = docRef.path
      docRef.set(
        mapOf(
          "userId" to uid,
          "caption" to caption.trim().take(220),
          "hashtags" to hashtags.map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.take(10),
          "category" to category.take(40),
          "soundName" to soundName.ifBlank { "Original Sound" }.take(100),
          "localVideoUri" to localVideoUri.take(790),
          "durationSec" to durationSec.coerceIn(1L, 60L),
          "qualityLabel" to (if (qualityLabel in listOf("1080p", "720p", "480p", "360p")) qualityLabel else "720p"),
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

  suspend fun deleteDraft(draftId: String): Result<Unit> {
    var path = "users/drafts"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("drafts").document(draftId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateVideoCaption(videoId: String, newCaption: String): Result<Unit> {
    var path = "videos/$videoId"
    return try {
      requireUserId()
      val cleanCaption = newCaption.trim()
      require(cleanCaption.length in 1..220) { "Caption must be 1 to 220 characters." }
      db.collection("videos").document(videoId).update(
        mapOf(
          "caption" to cleanCaption,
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

  suspend fun deleteVideo(videoId: String): Result<Unit> {
    var path = "videos/$videoId"
    return try {
      requireUserId()
      db.collection("videos").document(videoId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleLike(video: ShortVideo, currentlyLiked: Boolean): Result<Boolean> {
    var path = "videos/${video.id}/likes"
    return try {
      val uid = requireUserId()
      if (video.id.startsWith("showcase_")) {
        return Result.success(!currentlyLiked)
      }
      val videoRef = db.collection("videos").document(video.id)
      val likeRef = videoRef.collection("likes").document(uid)
      path = likeRef.path
      val batch = db.batch()
      if (currentlyLiked) {
        batch.delete(likeRef)
        batch.update(
          videoRef,
          mapOf(
            "likesCount" to FieldValue.increment(-1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        batch.set(
          likeRef,
          mapOf(
            "userId" to uid,
            "videoId" to video.id,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.update(
          videoRef,
          mapOf(
            "likesCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(!currentlyLiked)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleBookmark(video: ShortVideo, currentlySaved: Boolean): Result<Boolean> {
    var path = "users/bookmarks"
    return try {
      val uid = requireUserId()
      val bookmarkRef =
        db.collection("users").document(uid).collection("bookmarks").document(video.id)
      path = bookmarkRef.path
      if (currentlySaved) {
        bookmarkRef.delete().await()
        if (!video.id.startsWith("showcase_")) {
          db.collection("videos").document(video.id).update(
            mapOf(
              "savesCount" to FieldValue.increment(-1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
        Result.success(false)
      } else {
        val payload =
          mapOf(
            "userId" to uid,
            "videoId" to video.id,
            "videoCaption" to video.caption.ifBlank { "LOOP INDIA Video" }.take(220),
            "creatorUsername" to video.creatorUsername.ifBlank { "creator" }.take(35),
            "videoUrl" to video.videoUrl.take(790),
            "thumbnailUrl" to video.thumbnailUrl?.take(790),
            "createdAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        bookmarkRef.set(payload).await()
        if (!video.id.startsWith("showcase_")) {
          db.collection("videos").document(video.id).update(
            mapOf(
              "savesCount" to FieldValue.increment(1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
        Result.success(true)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun addComment(
    video: ShortVideo,
    username: String,
    text: String,
    parentCommentId: String? = null,
  ): Result<Unit> {
    var path = "videos/${video.id}/comments"
    return try {
      val uid = requireUserId()
      if (video.id.startsWith("showcase_")) {
        return Result.failure(
          IllegalStateException("Comments persist on community-uploaded reels. Publish yours in Upload!")
        )
      }
      val cleanText = text.trim()
      require(cleanText.length in 1..300) { "Comment must be 1 to 300 characters." }

      val videoRef = db.collection("videos").document(video.id)
      val commentRef = videoRef.collection("comments").document()
      path = commentRef.path
      val payload =
        mapOf(
          "videoId" to video.id,
          "userId" to uid,
          "username" to username.ifBlank { "viewer" }.take(35),
          "text" to cleanText,
          "parentCommentId" to parentCommentId,
          "likesCount" to 0L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

      val batch = db.batch()
      batch.set(commentRef, payload)
      batch.update(
        videoRef,
        mapOf(
          "commentsCount" to FieldValue.increment(1L),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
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

  suspend fun toggleFollowCreator(
    creatorId: String,
    creatorUsername: String,
    currentlyFollowing: Boolean,
    isRealFirestoreUser: Boolean,
  ): Result<Boolean> {
    var path = "users/following"
    return try {
      val uid = requireUserId()
      require(creatorId != uid) { "Cannot follow your own account." }
      val followingRef =
        db.collection("users").document(uid).collection("following").document(creatorId)
      path = followingRef.path
      val batch = db.batch()
      if (currentlyFollowing) {
        batch.delete(followingRef)
        batch.update(
          db.collection("users").document(uid),
          mapOf(
            "followingCount" to FieldValue.increment(-1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        if (isRealFirestoreUser) {
          batch.delete(db.collection("users").document(creatorId).collection("followers").document(uid))
          batch.update(
            db.collection("users").document(creatorId),
            mapOf(
              "followersCount" to FieldValue.increment(-1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      } else {
        batch.set(
          followingRef,
          mapOf(
            "followerId" to uid,
            "creatorId" to creatorId,
            "creatorUsername" to creatorUsername.ifBlank { "creator" }.take(35),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.update(
          db.collection("users").document(uid),
          mapOf(
            "followingCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        if (isRealFirestoreUser) {
          batch.set(
            db.collection("users").document(creatorId).collection("followers").document(uid),
            mapOf(
              "followerId" to uid,
              "creatorId" to creatorId,
              "creatorUsername" to creatorUsername.ifBlank { "creator" }.take(35),
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          batch.update(
            db.collection("users").document(creatorId),
            mapOf(
              "followersCount" to FieldValue.increment(1L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
      batch.commit().await()
      Result.success(!currentlyFollowing)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun recordWatchAndView(video: ShortVideo, watchSeconds: Long): Result<Unit> {
    var path = "users/watchHistory"
    return try {
      val uid = requireUserId()
      val histRef =
        db.collection("users").document(uid).collection("watchHistory").document(video.id)
      path = histRef.path
      val existing = histRef.get().await()
      if (existing.exists()) {
        histRef.update(
          mapOf(
            "watchDurationSec" to watchSeconds.coerceIn(0L, 600L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val payload =
          mapOf(
            "userId" to uid,
            "videoId" to video.id,
            "category" to video.category.ifBlank { "Entertainment" }.take(40),
            "creatorId" to video.creatorId.take(128),
            "watchDurationSec" to watchSeconds.coerceIn(0L, 600L),
            "videoCaption" to video.caption.ifBlank { "LOOP INDIA Video" }.take(220),
            "thumbnailUrl" to video.thumbnailUrl?.take(790),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        histRef.set(payload).await()
      }
      if (!video.id.startsWith("showcase_")) {
        db.collection("videos").document(video.id).update(
          mapOf(
            "viewsCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun incrementShareCount(video: ShortVideo): Result<Unit> {
    var path = "videos/${video.id}"
    return try {
      requireUserId()
      if (!video.id.startsWith("showcase_")) {
        db.collection("videos").document(video.id).update(
          mapOf(
            "sharesCount" to FieldValue.increment(1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitReport(
    targetType: String,
    targetId: String,
    reason: String,
    details: String? = null,
  ): Result<Unit> {
    var path = "reports"
    return try {
      val uid = requireUserId()
      require(targetType in listOf("video", "user", "comment", "ad")) { "Invalid report type." }
      val docRef = db.collection("reports").document()
      path = docRef.path
      val payload =
        mapOf(
          "reporterId" to uid,
          "targetType" to targetType,
          "targetId" to targetId.take(128),
          "reason" to reason.trim().take(100),
          "details" to details?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
          "status" to "submitted",
          "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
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
