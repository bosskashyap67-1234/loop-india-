package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DefaultLiveStreamingProvider
import com.example.model.LiveMessage
import com.example.model.LiveSession
import com.example.model.LoopCatalog
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.LoopCrimson
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite

@Composable
fun LiveStreamScreen(
  currentUserId: String,
  userProfile: UserProfile?,
  sessionsState: UiState<List<LiveSession>>,
  activeSessionId: String?,
  liveMessagesState: UiState<List<LiveMessage>>,
  onSelectSession: (String?) -> Unit,
  onCreateSession: (title: String, category: String, matureWarning: Boolean) -> Unit,
  onEndSession: (String) -> Unit,
  onSendLiveChat: (sessionId: String, text: String, reactionEmoji: String?) -> Unit,
  onReportLiveSession: (LiveSession) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler {
    if (activeSessionId != null) onSelectSession(null) else onClose()
  }

  val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
  val activeSession = sessions.firstOrNull { it.id == activeSessionId }
  var showCreateDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavy)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { if (activeSession != null) onSelectSession(null) else onClose() }) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = LoopWhite)
        }
        Text(
          text = activeSession?.title ?: "LOOP Live Rooms",
          style = MaterialTheme.typography.titleLarge,
          color = LoopWhite,
        )
      }
      if (activeSession == null) {
        Button(
          onClick = { showCreateDialog = true },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("create_live_room_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Schedule Live")
        }
      }
    }

    // Honest Streaming Provider Status Notice
    if (!DefaultLiveStreamingProvider.isConfigured) {
      Surface(
        color = LoopGold.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(12.dp),
        ) {
          Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = LoopGold)
          Spacer(Modifier.width(10.dp))
          Column {
            Text(
              text = "Live Video Provider Setup Required",
              style = MaterialTheme.typography.labelLarge,
              color = LoopGold,
            )
            Text(
              text = DefaultLiveStreamingProvider.configurationNotice(),
              style = MaterialTheme.typography.labelSmall,
              color = LoopWhite,
            )
          }
        }
      }
    }

    if (activeSession == null) {
      if (sessions.isEmpty()) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        ) {
          Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(48.dp))
          Spacer(Modifier.height(10.dp))
          Text("No live rooms scheduled yet", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
          Text(
            text = "Create a live Q&A room with real-time Firestore chat & reactions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(sessions, key = { it.id }) { session ->
            Card(
              colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelectSession(session.id) },
            ) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(session.title, style = MaterialTheme.typography.titleMedium, color = LoopWhite)
                  Text(
                    text = "@${session.hostUsername} • ${session.category} • ${session.reactionCount} reactions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Surface(
                  color = if (session.status == "ended") LoopNavyDeep else LoopOrange.copy(alpha = 0.22f),
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = session.status.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (session.status == "ended") MaterialTheme.colorScheme.onSurfaceVariant else LoopOrange,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }
    } else {
      // Active Live Session Room (Stage + Live Chat + Reactions)
      val messages = (liveMessagesState as? UiState.Success)?.data.orEmpty()
      var chatInput by remember { mutableStateOf("") }

      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        Text(
          text = "Host: @${activeSession.hostUsername} • Reactions: ${activeSession.reactionCount}",
          style = MaterialTheme.typography.labelMedium,
          color = LoopGold,
        )
        Row {
          IconButton(onClick = { onReportLiveSession(activeSession) }) {
            Icon(Icons.Rounded.Flag, contentDescription = "Report live session", tint = LoopCrimson)
          }
          if (activeSession.hostId == currentUserId && activeSession.status != "ended") {
            OutlinedButton(onClick = { onEndSession(activeSession.id) }) {
              Text("End Room", color = LoopCrimson)
            }
          }
        }
      }

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) {
        items(messages, key = { it.id }) { msg ->
          Surface(color = LoopNavySurface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(10.dp)) {
              Text("@${msg.senderUsername}: ", style = MaterialTheme.typography.labelLarge, color = LoopOrange)
              Text(
                text = if (!msg.reactionEmoji.isNullOrBlank()) "${msg.reactionEmoji} ${msg.text}" else msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color = LoopWhite,
              )
            }
          }
        }
      }

      // Live Reaction Strip
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 16.dp),
      ) {
        listOf("🔥", "❤️", "👏", "🇮🇳", "🎉").forEach { emoji ->
          Surface(
            color = LoopNavySurface,
            shape = RoundedCornerShape(50),
            modifier = Modifier.clickable {
              onSendLiveChat(activeSession.id, "reacted", emoji)
            },
          ) {
            Text(emoji, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
      ) {
        OutlinedTextField(
          value = chatInput,
          onValueChange = { if (it.length <= 240) chatInput = it },
          placeholder = { Text("Say something in live chat...") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        IconButton(
          onClick = {
            if (chatInput.isNotBlank()) {
              onSendLiveChat(activeSession.id, chatInput.trim(), null)
              chatInput = ""
            }
          },
          modifier = Modifier.background(LoopOrange, CircleShape),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send live chat", tint = LoopWhite)
        }
      }
    }
  }

  if (showCreateDialog) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Entertainment") }
    var mature by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text("Create Live Room") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Live Session Title") },
            singleLine = true,
          )
          Text("Category: $category", style = MaterialTheme.typography.labelMedium)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { mature = !mature },
          ) {
            Checkbox(checked = mature, onCheckedChange = { mature = it })
            Text("18+ / Mature Audience Safeguard", style = MaterialTheme.typography.bodyMedium)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCreateSession(title, category, mature)
            showCreateDialog = false
          },
          enabled = title.trim().length >= 3 && userProfile != null,
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) { Text("Create") }
      },
      dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } },
    )
  }
}
