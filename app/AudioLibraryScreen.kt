package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.AudioTrack
import com.example.model.SavedAudio
import com.example.model.UiState
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite

@Composable
fun AudioLibraryScreen(
  audioLibraryState: UiState<List<AudioTrack>>,
  savedAudioState: UiState<List<SavedAudio>>,
  onToggleSaveAudio: (AudioTrack, Boolean) -> Unit,
  onUseAudio: (AudioTrack) -> Unit,
  onPublishOriginalAudio: (title: String, artist: String, category: String, url: String) -> Unit,
  onReportAudioCopyright: (AudioTrack, String) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler(onBack = onClose)

  val context = LocalContext.current
  val player = remember(context) { ExoPlayer.Builder(context).build() }
  DisposableEffect(Unit) { onDispose { player.release() } }

  var playingId by remember { mutableStateOf<String?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var filterMode by remember { mutableStateOf("All") }
  var showAddOriginalDialog by remember { mutableStateOf(false) }
  var reportTarget by remember { mutableStateOf<AudioTrack?>(null) }

  val tracks = (audioLibraryState as? UiState.Success)?.data.orEmpty()
  val savedIds = ((savedAudioState as? UiState.Success)?.data.orEmpty()).map { it.audioId }.toSet()

  val filtered = remember(tracks, savedIds, searchQuery, filterMode) {
    val q = searchQuery.trim().lowercase()
    tracks
      .filter {
        when (filterMode) {
          "Original" -> it.originalSound
          "Saved" -> it.id in savedIds
          else -> true
        }
      }
      .filter {
        q.isEmpty() || it.title.lowercase().contains(q) || it.artistName.lowercase().contains(q) || it.category.lowercase().contains(q)
      }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavy)
      .statusBarsPadding(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = LoopWhite)
        }
        Text("Audio Library & Sounds", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
      }
      IconButton(onClick = { showAddOriginalDialog = true }, modifier = Modifier.testTag("add_original_audio_button")) {
        Icon(Icons.Rounded.Add, contentDescription = "Add original audio", tint = LoopOrange)
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text("Search licensed sounds, creators...") },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    )

    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      listOf("All", "Original", "Saved").forEach { mode ->
        val selected = filterMode == mode
        Surface(
          color = if (selected) LoopOrange else LoopNavySurface,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { filterMode = mode },
        ) {
          Text(
            text = mode,
            style = MaterialTheme.typography.labelLarge,
            color = LoopWhite,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          )
        }
      }
    }

    Text(
      text = "Only cleared, royalty-free, or creator-owned sounds are permitted. No unlicensed commercial tracks.",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 16.dp),
    )

    LazyColumn(
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      items(filtered, key = { it.id }) { track ->
        val isSaved = track.id in savedIds
        val isPlaying = playingId == track.id
        Card(
          colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
          ) {
            IconButton(
              onClick = {
                if (isPlaying) {
                  player.pause()
                  playingId = null
                } else {
                  player.setMediaItem(MediaItem.fromUri(track.audioUrl))
                  player.prepare()
                  player.play()
                  playingId = track.id
                }
              },
              modifier = Modifier.background(LoopOrange, CircleShape),
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                tint = LoopWhite,
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(track.title, style = MaterialTheme.typography.titleMedium, color = LoopWhite)
              Text(
                text = "${track.artistName} • ${track.durationSec}s • ${track.usageCount} reels",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (track.originalSound) {
                Text("Original Creator Sound", style = MaterialTheme.typography.labelSmall, color = LoopGold)
              }
            }
            IconButton(onClick = { onToggleSaveAudio(track, isSaved) }) {
              Icon(
                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = "Save sound",
                tint = if (isSaved) LoopOrange else LoopWhite,
              )
            }
            IconButton(onClick = { reportTarget = track }) {
              Icon(Icons.Rounded.Flag, contentDescription = "Copyright report", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
              onClick = {
                player.stop()
                onUseAudio(track)
              },
              colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("Use")
            }
          }
        }
      }
    }
  }

  if (showAddOriginalDialog) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var audioUrl by remember { mutableStateOf("") }
    var rightsConfirmed by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showAddOriginalDialog = false },
      title = { Text("Publish Original Audio") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Sound Title") }, singleLine = true)
          OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Creator / Artist Attribution") }, singleLine = true)
          OutlinedTextField(value = audioUrl, onValueChange = { audioUrl = it }, label = { Text("Audio URL (MP3/M4A)") }, singleLine = true)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { rightsConfirmed = !rightsConfirmed },
          ) {
            androidx.compose.material3.Checkbox(checked = rightsConfirmed, onCheckedChange = { rightsConfirmed = it })
            Text("I confirm I own full rights or license to share this audio.", style = MaterialTheme.typography.labelSmall)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onPublishOriginalAudio(title, artist.ifBlank { "LOOP Creator" }, "Original", audioUrl)
            showAddOriginalDialog = false
          },
          enabled = rightsConfirmed && title.isNotBlank() && audioUrl.startsWith("http"),
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) { Text("Publish") }
      },
      dismissButton = { TextButton(onClick = { showAddOriginalDialog = false }) { Text("Cancel") } },
    )
  }

  reportTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { reportTarget = null },
      title = { Text("Copyright Complaint") },
      text = { Text("Submit a copyright infringement review request for '${target.title}' by ${target.artistName}?") },
      confirmButton = {
        Button(
          onClick = {
            onReportAudioCopyright(target, "Copyright complaint")
            reportTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) { Text("Submit") }
      },
      dismissButton = { TextButton(onClick = { reportTarget = null }) { Text("Cancel") } },
    )
  }
}
