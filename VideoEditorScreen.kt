package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.model.AudioTrack
import com.example.model.LoopSocialCatalog
import com.example.model.VideoEditorProject
import com.example.ui.theme.LoopCrimson
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite
import java.io.File

private enum class EditorTool(val label: String) {
  TRIM("Trim & Speed"),
  COLOR("Color & Crop"),
  TEXT("Text & Stickers"),
  AUDIO("Audio & Voice"),
}

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
  initialProject: VideoEditorProject,
  audioTracks: List<AudioTrack>,
  onSaveDraft: (VideoEditorProject) -> Unit,
  onApplyAndContinue: (VideoEditorProject) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val context = LocalContext.current
  var project by remember(initialProject.sourceUri) { mutableStateOf(initialProject) }
  var activeTool by remember { mutableStateOf(EditorTool.TRIM) }
  var isRecordingVoice by remember { mutableStateOf(false) }
  var recorder by remember { mutableStateOf<MediaRecorder?>(null) }

  val videoPlayer = remember(context) {
    ExoPlayer.Builder(context).build().apply {
      repeatMode = Player.REPEAT_MODE_ONE
    }
  }
  val musicPlayer = remember(context) {
    ExoPlayer.Builder(context).build().apply {
      repeatMode = Player.REPEAT_MODE_ONE
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching { recorder?.stop() }
      runCatching { recorder?.release() }
      videoPlayer.release()
      musicPlayer.release()
    }
  }

  LaunchedEffect(project.sourceUri, project.trimStartMs, project.trimEndMs) {
    if (project.sourceUri.isNotBlank()) {
      val item = MediaItem.Builder()
        .setUri(project.sourceUri)
        .setClippingConfiguration(
          MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(project.trimStartMs.coerceAtLeast(0L))
            .setEndPositionMs(project.trimEndMs.coerceAtLeast(project.trimStartMs + 2000L))
            .build()
        )
        .build()
      videoPlayer.setMediaItem(item)
      videoPlayer.prepare()
      videoPlayer.playWhenReady = true
    }
  }

  LaunchedEffect(project.playbackSpeed) {
    videoPlayer.playbackParameters = PlaybackParameters(project.playbackSpeed)
  }

  LaunchedEffect(project.selectedAudioUrl, project.musicVolume) {
    val url = project.selectedAudioUrl
    if (!url.isNullOrBlank()) {
      musicPlayer.setMediaItem(MediaItem.fromUri(url))
      musicPlayer.volume = project.musicVolume
      musicPlayer.prepare()
      musicPlayer.playWhenReady = true
    } else {
      musicPlayer.stop()
    }
  }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        val outFile = File(context.cacheDir, "voiceover_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          MediaRecorder(context)
        } else {
          @Suppress("DEPRECATION")
          MediaRecorder()
        }
        runCatching {
          mr.setAudioSource(MediaRecorder.AudioSource.MIC)
          mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
          mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
          mr.setOutputFile(outFile.absolutePath)
          mr.prepare()
          mr.start()
          recorder = mr
          isRecordingVoice = true
          project = project.copy(voiceoverPath = outFile.absolutePath)
        }
      }
    }

  val infiniteTransition = rememberInfiniteTransition(label = "textAnim")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
    label = "pulse",
  )

  val aspectFloat = when (project.aspectPreset) {
    "4:5" -> 0.8f
    "1:1" -> 1.0f
    else -> 9f / 16f
  }

  val filterTintColor = when (project.filterPreset) {
    "Saffron Warm" -> Color(0x33FF6B00)
    "Mumbai Noir" -> Color(0x55101827)
    "Vivid Bharat" -> Color(0x28F59E0B)
    "Cool Mint" -> Color(0x2810B981)
    else -> Color.Transparent
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavyDeep)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top Studio Bar
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      IconButton(onClick = onClose, modifier = Modifier.testTag("editor_close_button")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = LoopWhite)
      }
      Text(
        text = "LOOP Studio Editor",
        style = MaterialTheme.typography.titleLarge,
        color = LoopWhite,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onSaveDraft(project) },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Text("Draft", color = LoopWhite)
        }
        Button(
          onClick = { onApplyAndContinue(project) },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier.testTag("editor_export_button"),
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Apply")
        }
      }
    }

    // Live Video Preview Stage
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxWidth()
        .weight(0.46f)
        .padding(horizontal = 24.dp),
    ) {
      Box(
        modifier = Modifier
          .aspectRatio(aspectFloat)
          .clip(RoundedCornerShape(20.dp))
          .background(LoopNavy)
          .graphicsLayer(rotationZ = project.rotationDegrees),
      ) {
        AndroidView(
          factory = { ctx ->
            PlayerView(ctx).apply {
              useController = false
              resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
              this.player = videoPlayer
            }
          },
          modifier = Modifier.fillMaxSize(),
        )

        // Color & Brightness Overlay Preview
        val brightnessOverlay = if (project.brightness >= 0f) {
          Color.White.copy(alpha = (project.brightness * 0.45f).coerceIn(0f, 0.4f))
        } else {
          Color.Black.copy(alpha = (-project.brightness * 0.6f).coerceIn(0f, 0.5f))
        }
        Box(modifier = Modifier.fillMaxSize().background(filterTintColor))
        Box(modifier = Modifier.fillMaxSize().background(brightnessOverlay))

        if (project.overlayText.isNotBlank()) {
          val fontFam = when (project.overlayFont) {
            "Mono" -> FontFamily.Monospace
            "Jakarta" -> FontFamily.SansSerif
            else -> FontFamily.Default
          }
          val animMod = if (project.overlayAnimation == "Pulse") {
            Modifier.scale(pulseScale)
          } else {
            Modifier
          }
          Surface(
            color = LoopNavyDeep.copy(alpha = 0.72f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .align(Alignment.Center)
              .then(animMod),
          ) {
            Text(
              text = project.overlayText,
              style = MaterialTheme.typography.titleLarge,
              fontFamily = fontFam,
              fontWeight = FontWeight.Bold,
              color = LoopWhite,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }

        if (project.stickerTag.isNotBlank()) {
          Surface(
            color = LoopOrange,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(10.dp),
          ) {
            Text(
              text = project.stickerTag,
              style = MaterialTheme.typography.labelMedium,
              color = LoopWhite,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Surface(
          color = LoopNavyDeep.copy(alpha = 0.78f),
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(10.dp),
        ) {
          Text(
            text = "${project.playbackSpeed}x • ${project.aspectPreset} • ${project.exportQuality} • ${project.transitionPreset}",
            style = MaterialTheme.typography.labelSmall,
            color = LoopGold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    // Tool Selector Tabs
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(EditorTool.entries) { tool ->
        val selected = activeTool == tool
        Surface(
          color = if (selected) LoopOrange else LoopNavySurface,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { activeTool = tool },
        ) {
          Text(
            text = tool.label,
            style = MaterialTheme.typography.labelLarge,
            color = LoopWhite,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
      }
    }

    // Active Tool Controls
    Card(
      colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
      modifier = Modifier
        .fillMaxWidth()
        .weight(0.54f),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      ) {
        when (activeTool) {
          EditorTool.TRIM -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = LoopOrange)
              Spacer(Modifier.width(8.dp))
              val startSec = (project.trimStartMs / 1000L)
              val endSec = (project.trimEndMs / 1000L)
              Text(
                text = "Trim Window: ${startSec}s – ${endSec}s (10–60s reel)",
                style = MaterialTheme.typography.titleMedium,
                color = LoopWhite,
              )
            }
            val maxSec = (project.totalDurationMs / 1000f).coerceIn(10f, 60f)
            RangeSlider(
              value = (project.trimStartMs / 1000f)..(project.trimEndMs / 1000f).coerceAtMost(maxSec),
              onValueChange = { range ->
                val s = (range.start * 1000L).toLong().coerceAtLeast(0L)
                val e = (range.endInclusive * 1000L).toLong().coerceAtLeast(s + 2000L)
                project = project.copy(trimStartMs = s, trimEndMs = e)
              },
              valueRange = 0f..maxSec,
              colors = SliderDefaults.colors(thumbColor = LoopOrange, activeTrackColor = LoopOrange),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Speed, contentDescription = null, tint = LoopGold)
              Spacer(Modifier.width(8.dp))
              Text("Playback Speed & Slow-Motion", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LoopSocialCatalog.editorSpeeds.forEach { spd ->
                val active = project.playbackSpeed == spd
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { project = project.copy(playbackSpeed = spd) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                    Text(if (spd == 0.5f) "0.5x Slow" else "${spd}x", color = LoopWhite, style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }

            Text("Transition & Export Quality", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LoopSocialCatalog.editorTransitions.forEach { tr ->
                val active = project.transitionPreset == tr
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { project = project.copy(transitionPreset = tr) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(tr, color = LoopWhite, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("1080p", "720p", "480p", "360p").forEach { q ->
                val active = project.exportQuality == q
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { project = project.copy(exportQuality = q) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(q, color = LoopWhite, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }

          EditorTool.COLOR -> {
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FilterVintage, contentDescription = null, tint = LoopOrange)
                Spacer(Modifier.width(8.dp))
                Text("Crop Aspect & Rotate", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
              }
              IconButton(
                onClick = {
                  project = project.copy(rotationDegrees = (project.rotationDegrees + 90f) % 360f)
                }
              ) {
                Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate 90 degrees", tint = LoopOrange)
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LoopSocialCatalog.editorAspects.forEach { asp ->
                val active = project.aspectPreset == asp
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { project = project.copy(aspectPreset = asp) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 9.dp)) {
                    Text(asp, color = LoopWhite, style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }

            Text("Filter Presets", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(LoopSocialCatalog.editorFilters) { filter ->
                val active = project.filterPreset == filter
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.clickable { project = project.copy(filterPreset = filter) },
                ) {
                  Text(
                    text = filter,
                    color = LoopWhite,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
              }
            }

            Text("Brightness", style = MaterialTheme.typography.labelMedium, color = LoopWhite)
            Slider(
              value = project.brightness,
              onValueChange = { project = project.copy(brightness = it) },
              valueRange = -0.5f..0.5f,
            )
            Text("Contrast (${String.format("%.1f", project.contrast)}x)", style = MaterialTheme.typography.labelMedium, color = LoopWhite)
            Slider(
              value = project.contrast,
              onValueChange = { project = project.copy(contrast = it) },
              valueRange = 0.5f..1.8f,
            )
            Text("Saturation (${String.format("%.1f", project.saturation)}x)", style = MaterialTheme.typography.labelMedium, color = LoopWhite)
            Slider(
              value = project.saturation,
              onValueChange = { project = project.copy(saturation = it) },
              valueRange = 0f..2f,
            )
          }

          EditorTool.TEXT -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.TextFields, contentDescription = null, tint = LoopOrange)
              Spacer(Modifier.width(8.dp))
              Text("Text Overlay, Font & Animation", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            }
            OutlinedTextField(
              value = project.overlayText,
              onValueChange = { if (it.length <= 60) project = project.copy(overlayText = it) },
              label = { Text("Overlay Text") },
              placeholder = { Text("Add title on video...") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LoopSocialCatalog.editorFonts.forEach { font ->
                val active = project.overlayFont == font
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { project = project.copy(overlayFont = font) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(font, color = LoopWhite, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              LoopSocialCatalog.editorAnimations.forEach { anim ->
                val active = project.overlayAnimation == anim
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { project = project.copy(overlayAnimation = anim) },
                ) {
                  Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(anim, color = LoopWhite, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
            Text("Stickers", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(LoopSocialCatalog.editorStickers) { st ->
                val active = project.stickerTag == st
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.clickable { project = project.copy(stickerTag = st) },
                ) {
                  Text(
                    text = if (st.isBlank()) "None" else st,
                    color = LoopWhite,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  )
                }
              }
            }
          }

          EditorTool.AUDIO -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = LoopOrange)
              Spacer(Modifier.width(8.dp))
              Text("Background Sound & Voiceover", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(audioTracks, key = { it.id }) { track ->
                val active = project.selectedAudioId == track.id
                Surface(
                  color = if (active) LoopOrange else LoopNavyElevated,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.clickable {
                    project = project.copy(
                      selectedAudioId = track.id,
                      selectedAudioTitle = track.title,
                      selectedAudioUrl = track.audioUrl,
                    )
                  },
                ) {
                  Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(track.title, style = MaterialTheme.typography.labelMedium, color = LoopWhite)
                    Text(track.artistName, style = MaterialTheme.typography.labelSmall, color = LoopGold)
                  }
                }
              }
            }
            Text("Music Volume (${(project.musicVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = LoopWhite)
            Slider(
              value = project.musicVolume,
              onValueChange = { project = project.copy(musicVolume = it) },
              valueRange = 0f..1f,
            )
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Audio Fade-In", style = MaterialTheme.typography.bodyMedium, color = LoopWhite)
              Switch(
                checked = project.audioFadeIn,
                onCheckedChange = { project = project.copy(audioFadeIn = it) },
              )
            }
            Button(
              onClick = {
                if (isRecordingVoice) {
                  runCatching { recorder?.stop() }
                  runCatching { recorder?.release() }
                  recorder = null
                  isRecordingVoice = false
                } else {
                  val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                  if (micOk) {
                    val outFile = File(context.cacheDir, "voiceover_${System.currentTimeMillis()}.m4a")
                    val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                      MediaRecorder(context)
                    } else {
                      @Suppress("DEPRECATION")
                      MediaRecorder()
                    }
                    runCatching {
                      mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                      mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                      mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                      mr.setOutputFile(outFile.absolutePath)
                      mr.prepare()
                      mr.start()
                      recorder = mr
                      isRecordingVoice = true
                      project = project.copy(voiceoverPath = outFile.absolutePath)
                    }
                  } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  }
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = if (isRecordingVoice) LoopCrimson else LoopNavyElevated),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                when {
                  isRecordingVoice -> "Stop Voiceover Recording"
                  !project.voiceoverPath.isNullOrBlank() -> "Voiceover Recorded (Tap to Re-record)"
                  else -> "Record Voiceover Track"
                }
              )
            }
            Text(
              text = "All trim, speed, color, text, and audio mix settings are saved with your reel project. Server-side Cloud Transcoding / Media3 Transformer handles baked multi-track export when Storage is enabled.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
