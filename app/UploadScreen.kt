package com.example.ui

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.MediaProcessingHelper
import com.example.model.LoopCatalog
import com.example.model.ShortVideo
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VideoDraft
import com.example.ui.theme.LoopCrimson
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite
import kotlinx.coroutines.delay

import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.MusicNote
import com.example.model.VideoEditorProject

@Composable
fun UploadScreen(
  userProfile: UserProfile?,
  draftsState: UiState<List<VideoDraft>>,
  myVideosState: UiState<List<ShortVideo>>,
  isUploading: Boolean,
  editedProject: VideoEditorProject? = null,
  onClearEditedProject: () -> Unit = {},
  onOpenVideoEditor: (sourceUri: String, durationSec: Long, qualityLabel: String, soundName: String) -> Unit = { _, _, _, _ -> },
  onOpenAudioLibrary: () -> Unit = {},
  onPublishVideo: (
    caption: String,
    hashtags: List<String>,
    category: String,
    soundName: String,
    videoUri: String,
    thumbnailPath: String?,
    durationSec: Long,
    qualityLabel: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onSaveDraft: (
    caption: String,
    hashtags: List<String>,
    category: String,
    soundName: String,
    videoUri: String,
    durationSec: Long,
    qualityLabel: String,
    onSuccess: () -> Unit,
  ) -> Unit,
  onDeleteDraft: (String) -> Unit,
  onUpdateVideoCaption: (String, String) -> Unit,
  onDeleteVideo: (String) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var selectedVideoUri by remember { mutableStateOf<String?>(null) }
  var thumbnailPath by remember { mutableStateOf<String?>(null) }
  var durationSec by remember { mutableLongStateOf(15L) }
  var isDurationValid by remember { mutableStateOf(true) }

  var caption by remember { mutableStateOf("") }
  var hashtagsInput by remember { mutableStateOf("#IndiaKaLoop #Shorts") }
  var category by remember { mutableStateOf("Entertainment") }
  var soundName by remember { mutableStateOf("Original Sound - LOOP INDIA") }
  var qualityLabel by remember { mutableStateOf("720p") }

  var showCameraRecorder by remember { mutableStateOf(false) }
  var useFrontCamera by remember { mutableStateOf(false) }
  var isRecording by remember { mutableStateOf(false) }
  var recordingSeconds by remember { mutableLongStateOf(0L) }
  var activeRecording by remember { mutableStateOf<Recording?>(null) }
  var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
  var editingVideo by remember { mutableStateOf<ShortVideo?>(null) }

  LaunchedEffect(editedProject) {
    val proj = editedProject ?: return@LaunchedEffect
    if (proj.sourceUri.isNotBlank()) selectedVideoUri = proj.sourceUri
    val trimmedSec = ((proj.trimEndMs - proj.trimStartMs) / 1000L).coerceIn(10L, 60L)
    durationSec = trimmedSec
    qualityLabel = proj.exportQuality
    if (proj.selectedAudioTitle.isNotBlank()) soundName = proj.selectedAudioTitle
  }

  // Zero-permission Android Photo Picker for gallery videos (Play Policy compliant)
  val videoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      uri?.let {
        selectedVideoUri = it.toString()
        val meta = MediaProcessingHelper.inspectAndExtractThumbnail(context, it)
        durationSec = meta.durationSec.coerceIn(10L, 60L)
        thumbnailPath = meta.thumbnailPath
        isDurationValid = meta.isDurationValid
        showCameraRecorder = false
      }
    }

  val cameraPermissionsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
      val granted =
        (perms[Manifest.permission.CAMERA] == true) &&
          (perms[Manifest.permission.RECORD_AUDIO] == true)
      if (granted) {
        showCameraRecorder = true
      }
    }

  LaunchedEffect(isRecording) {
    if (isRecording) {
      recordingSeconds = 0L
      while (isRecording && recordingSeconds < 60L) {
        delay(1000L)
        recordingSeconds++
      }
      if (recordingSeconds >= 60L) {
        activeRecording?.stop()
        activeRecording = null
        isRecording = false
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavy)
      .statusBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
    ) {
      item {
        Text(
          text = "Create & Upload",
          style = MaterialTheme.typography.headlineLarge,
          color = LoopWhite,
        )
        Text(
          text = "Record 10–60s video or pick from Gallery • Auto thumbnail & HD compression",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Source Selector Buttons
      item {
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Button(
            onClick = {
              val camOk =
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                  PackageManager.PERMISSION_GRANTED
              val micOk =
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                  PackageManager.PERMISSION_GRANTED
              if (camOk && micOk) {
                showCameraRecorder = !showCameraRecorder
              } else {
                cameraPermissionsLauncher.launch(
                  arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                )
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = if (showCameraRecorder) LoopOrange else LoopNavySurface
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("record_camera_button"),
          ) {
            Icon(Icons.Rounded.Videocam, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Record Camera")
          }

          OutlinedButton(
            onClick = {
              videoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
              )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("pick_gallery_video_button"),
          ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = LoopOrange)
            Spacer(Modifier.width(8.dp))
            Text("Gallery Picker", color = LoopWhite)
          }
        }
      }

      // CameraX Live Recorder Card
      if (showCameraRecorder) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavyDeep),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(360.dp),
          ) {
            Box(modifier = Modifier.fillMaxSize()) {
              AndroidView(
                factory = { ctx ->
                  val previewView = PreviewView(ctx)
                  val providerFuture = ProcessCameraProvider.getInstance(ctx)
                  providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                      it.surfaceProvider = previewView.surfaceProvider
                    }
                    val recorder = Recorder.Builder()
                      .setQualitySelector(QualitySelector.from(Quality.HD))
                      .build()
                    val capture = VideoCapture.withOutput(recorder)
                    videoCapture = capture
                    val selector =
                      if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                      else CameraSelector.DEFAULT_BACK_CAMERA
                    runCatching {
                      provider.unbindAll()
                      provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    }
                  }, ContextCompat.getMainExecutor(ctx))
                  previewView
                },
                update = { previewView ->
                  val providerFuture = ProcessCameraProvider.getInstance(context)
                  providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                      it.surfaceProvider = previewView.surfaceProvider
                    }
                    val recorder = Recorder.Builder()
                      .setQualitySelector(QualitySelector.from(Quality.HD))
                      .build()
                    val capture = VideoCapture.withOutput(recorder)
                    videoCapture = capture
                    val selector =
                      if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                      else CameraSelector.DEFAULT_BACK_CAMERA
                    runCatching {
                      provider.unbindAll()
                      provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    }
                  }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize(),
              )

              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .align(Alignment.TopCenter)
                  .padding(12.dp),
              ) {
                Surface(
                  color = LoopNavyDeep.copy(alpha = 0.78f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = if (isRecording) "REC ${recordingSeconds}s / 60s" else "10–60s Ready",
                    color = if (isRecording) LoopCrimson else LoopWhite,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  )
                }
                IconButton(
                  onClick = { if (!isRecording) useFrontCamera = !useFrontCamera },
                  modifier = Modifier.background(LoopNavyDeep.copy(alpha = 0.7f), CircleShape),
                ) {
                  Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = LoopWhite)
                }
              }

              Button(
                onClick = {
                  val capture = videoCapture ?: return@Button
                  if (isRecording) {
                    activeRecording?.stop()
                    activeRecording = null
                    isRecording = false
                  } else {
                    val values = ContentValues().apply {
                      put(MediaStore.Video.Media.DISPLAY_NAME, "LOOP_${System.currentTimeMillis()}.mp4")
                      put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/LoopIndia")
                      }
                    }
                    val outputOptions = MediaStoreOutputOptions.Builder(
                      context.contentResolver,
                      MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    ).setContentValues(values).build()

                    val hasAudio =
                      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    val pending = capture.output.prepareRecording(context, outputOptions).apply {
                      if (hasAudio) withAudioEnabled()
                    }
                    isRecording = true
                    activeRecording =
                      pending.start(ContextCompat.getMainExecutor(context)) { event ->
                        if (event is VideoRecordEvent.Finalize) {
                          isRecording = false
                          if (!event.hasError()) {
                            val outUri = event.outputResults.outputUri
                            selectedVideoUri = outUri.toString()
                            val meta = MediaProcessingHelper.inspectAndExtractThumbnail(context, outUri)
                            durationSec = meta.durationSec.coerceIn(10L, 60L)
                            thumbnailPath = meta.thumbnailPath
                            isDurationValid = meta.isDurationValid
                            showCameraRecorder = false
                          }
                        }
                      }
                  }
                },
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isRecording) LoopCrimson else LoopOrange
                ),
                shape = CircleShape,
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(bottom = 16.dp),
              ) {
                Icon(
                  imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                  contentDescription = if (isRecording) "Stop recording" else "Start recording",
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isRecording) "Stop (${recordingSeconds}s)" else "Record")
              }
            }
          }
        }
      }

      // Selected Video Thumbnail & Metadata Preview
      if (selectedVideoUri != null) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(12.dp),
            ) {
              if (!thumbnailPath.isNullOrBlank()) {
                AsyncImage(
                  model = thumbnailPath,
                  contentDescription = "Auto-generated video thumbnail",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp)),
                )
              } else {
                Surface(
                  color = LoopNavyElevated,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.size(72.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LoopEmerald)
                  }
                }
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Clip Ready • ${durationSec}s",
                  style = MaterialTheme.typography.titleMedium,
                  color = LoopEmerald,
                )
                Text(
                  text = if (isDurationValid) {
                    "Auto-compressed & thumbnail extracted"
                  } else {
                    "Clip adjusted to 10–60s reel window"
                  },
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (editedProject != null) {
                  Text(
                    text = "Studio: ${editedProject.filterPreset} • ${editedProject.playbackSpeed}x • ${editedProject.aspectPreset}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LoopOrange,
                  )
                }
              }
              OutlinedButton(
                onClick = {
                  onOpenVideoEditor(selectedVideoUri.orEmpty(), durationSec, qualityLabel, soundName)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("open_video_editor_button"),
              ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit Studio", color = LoopWhite)
              }
            }
          }
        }
      }

      // Metadata Form
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
          ) {
            OutlinedTextField(
              value = caption,
              onValueChange = { if (it.length <= 220) caption = it },
              label = { Text("Caption") },
              placeholder = { Text("Describe your reel...") },
              minLines = 2,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_caption_input"),
            )
            OutlinedTextField(
              value = hashtagsInput,
              onValueChange = { hashtagsInput = it },
              label = { Text("Hashtags") },
              placeholder = { Text("#IndiaKaLoop #Music") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedTextField(
                value = soundName,
                onValueChange = { if (it.length <= 100) soundName = it },
                label = { Text("Sound / Music Track") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedButton(
                onClick = onOpenAudioLibrary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("upload_browse_audio_button"),
              ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Sounds", color = LoopWhite)
              }
            }

            Text(
              text = "Category",
              style = MaterialTheme.typography.labelLarge,
              color = LoopWhite,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(LoopCatalog.categories.filter { it != "All" }) { cat ->
                val selected = category == cat
                Surface(
                  color = if (selected) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { category = cat },
                ) {
                  Text(
                    text = cat,
                    style = MaterialTheme.typography.labelSmall,
                    color = LoopWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
              }
            }

            Text(
              text = "Export & Streaming Quality",
              style = MaterialTheme.typography.labelLarge,
              color = LoopWhite,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("1080p", "720p", "480p", "360p").forEach { q ->
                val selected = qualityLabel == q
                Surface(
                  color = if (selected) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { qualityLabel = q },
                ) {
                  Text(
                    text = q,
                    style = MaterialTheme.typography.labelMedium,
                    color = LoopWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
              }
            }

            if (isUploading) {
              LinearProgressIndicator(
                color = LoopOrange,
                modifier = Modifier.fillMaxWidth(),
              )
            }

            val parsedTags = hashtagsInput
              .split(" ", ",")
              .map { it.trim().removePrefix("#") }
              .filter { it.isNotBlank() }

            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedButton(
                onClick = {
                  val uriToUse = selectedVideoUri ?: return@OutlinedButton
                  onSaveDraft(
                    caption,
                    parsedTags,
                    category,
                    soundName,
                    uriToUse,
                    durationSec,
                    qualityLabel,
                  ) {
                    caption = ""
                  }
                },
                enabled = !isUploading && selectedVideoUri != null,
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp)
                  .testTag("save_draft_button"),
              ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Save Draft")
              }

              Button(
                onClick = {
                  val uriToUse = selectedVideoUri ?: return@Button
                  onPublishVideo(
                    caption,
                    parsedTags,
                    category,
                    soundName,
                    uriToUse,
                    thumbnailPath,
                    durationSec,
                    qualityLabel,
                  ) {
                    caption = ""
                    selectedVideoUri = null
                    thumbnailPath = null
                    onClearEditedProject()
                  }
                },
                enabled = !isUploading && selectedVideoUri != null && caption.isNotBlank() && userProfile != null,
                colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp)
                  .testTag("publish_video_button"),
              ) {
                if (isUploading) {
                  CircularProgressIndicator(
                    color = LoopWhite,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp),
                  )
                } else {
                  Icon(Icons.Rounded.Publish, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Publish Reel")
                }
              }
            }
          }
        }
      }

      // Drafts Manager
      val drafts = (draftsState as? UiState.Success)?.data.orEmpty()
      if (drafts.isNotEmpty()) {
        item {
          Text(
            text = "Saved Drafts (${drafts.size})",
            style = MaterialTheme.typography.titleLarge,
            color = LoopWhite,
          )
        }
        items(drafts, key = { it.id }) { draft ->
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.padding(12.dp),
            ) {
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clickable {
                    caption = draft.caption
                    hashtagsInput = draft.hashtags.joinToString(" ") { "#$it" }
                    category = draft.category
                    soundName = draft.soundName
                    selectedVideoUri = draft.localVideoUri
                    durationSec = draft.durationSec.coerceIn(10L, 60L)
                    qualityLabel = draft.qualityLabel
                  },
              ) {
                Text(
                  text = draft.caption.ifBlank { "Untitled Draft" },
                  style = MaterialTheme.typography.titleMedium,
                  color = LoopWhite,
                )
                Text(
                  text = "${draft.category} • ${draft.durationSec}s • Tap to resume",
                  style = MaterialTheme.typography.labelSmall,
                  color = LoopOrange,
                )
              }
              IconButton(onClick = { onDeleteDraft(draft.id) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete draft", tint = LoopCrimson)
              }
            }
          }
        }
      }

      // Manage My Uploaded Videos
      val myVideos = (myVideosState as? UiState.Success)?.data.orEmpty()
      if (myVideos.isNotEmpty()) {
        item {
          Text(
            text = "Manage Uploaded Videos (${myVideos.size})",
            style = MaterialTheme.typography.titleLarge,
            color = LoopWhite,
          )
        }
        items(myVideos, key = { it.id }) { vid ->
          Card(
            colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(12.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = vid.caption,
                  style = MaterialTheme.typography.titleMedium,
                  color = LoopWhite,
                  maxLines = 1,
                )
                Text(
                  text = "${vid.viewsCount} views • ${vid.likesCount} likes • ${vid.qualityLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { editingVideo = vid }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit caption", tint = LoopOrange)
              }
              IconButton(onClick = { onDeleteVideo(vid.id) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete video", tint = LoopCrimson)
              }
            }
          }
        }
      }
    }
  }

  editingVideo?.let { target ->
    var newCaption by remember(target.id) { mutableStateOf(target.caption) }
    AlertDialog(
      onDismissRequest = { editingVideo = null },
      title = { Text("Edit Video Caption") },
      text = {
        OutlinedTextField(
          value = newCaption,
          onValueChange = { if (it.length <= 220) newCaption = it },
          label = { Text("Caption") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateVideoCaption(target.id, newCaption)
            editingVideo = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingVideo = null }) { Text("Cancel") }
      },
    )
  }
}
