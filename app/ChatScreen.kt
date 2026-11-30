package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.LoopCrimson
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite

@Composable
fun ChatScreen(
  currentUserId: String,
  userProfile: UserProfile?,
  conversationsState: UiState<List<Conversation>>,
  activeConversationId: String?,
  messagesState: UiState<List<ChatMessage>>,
  creatorsState: UiState<List<UserProfile>>,
  blockedUserIds: Set<String>,
  allowMessagesFrom: String,
  onChangeChatPrivacy: (String) -> Unit,
  onSelectConversation: (String?) -> Unit,
  onStartConversation: (UserProfile) -> Unit,
  onSendMessage: (convId: String, peerId: String, text: String, mediaUrl: String?, mediaType: String) -> Unit,
  onSetTyping: (convId: String, isTyping: Boolean) -> Unit,
  onDeleteMessage: (convId: String, msgId: String) -> Unit,
  onBlockPeer: (peerId: String, peerUsername: String) -> Unit,
  onReportConversation: (convId: String) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler {
    if (activeConversationId != null) onSelectConversation(null) else onClose()
  }

  val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
  val activeConv = conversations.firstOrNull { it.id == activeConversationId }
  val creators = ((creatorsState as? UiState.Success)?.data.orEmpty())
    .filter { it.userId != currentUserId && it.userId !in blockedUserIds }

  var showPrivacyDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavy)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    if (activeConv == null) {
      // Inbox Header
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
          Text("Direct Chat & Messages", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
        }
        IconButton(onClick = { showPrivacyDialog = true }) {
          Icon(Icons.Rounded.Lock, contentDescription = "Chat privacy settings", tint = LoopOrange)
        }
      }

      if (creators.isNotEmpty() && allowMessagesFrom != "nobody") {
        Text(
          text = "Start Conversation",
          style = MaterialTheme.typography.titleMedium,
          color = LoopWhite,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(creators, key = { it.userId }) { creator ->
            Surface(
              color = LoopNavySurface,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable { onStartConversation(creator) },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              ) {
                Surface(color = LoopOrange, shape = CircleShape, modifier = Modifier.size(30.dp)) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(creator.displayName.take(1).uppercase(), color = LoopWhite)
                  }
                }
                Spacer(Modifier.width(8.dp))
                Text("@${creator.username}", style = MaterialTheme.typography.labelLarge, color = LoopWhite)
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      if (conversations.isEmpty()) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        ) {
          Text(
            text = if (allowMessagesFrom == "nobody") {
              "Direct messaging is turned off in your privacy settings."
            } else {
              "No conversations yet. Tap any creator above to message safely."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(conversations, key = { it.id }) { conv ->
            val peerId = conv.participants.firstOrNull { it != currentUserId } ?: ""
            val peerName = conv.participantNames[peerId] ?: "loop_user"
            val unread = conv.unreadCounts[currentUserId] ?: 0L
            if (peerId !in blockedUserIds) {
              Card(
                colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onSelectConversation(conv.id) }
                  .testTag("conversation_card_${conv.id}"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.padding(14.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("@$peerName", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
                    Text(
                      text = conv.lastMessage.ifBlank { "Tap to start chatting" },
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                    )
                  }
                  if (unread > 0L) {
                    Badge(containerColor = LoopOrange) { Text(unread.toString()) }
                  }
                }
              }
            }
          }
        }
      }
    } else {
      // Active Thread View
      val peerId = activeConv.participants.firstOrNull { it != currentUserId } ?: ""
      val peerName = activeConv.participantNames[peerId] ?: "loop_user"
      val peerTyping = activeConv.typingUsers[peerId] == true
      val messages = (messagesState as? UiState.Success)?.data.orEmpty()

      var msgInput by remember { mutableStateOf("") }
      var pickedMediaUri by remember { mutableStateOf<String?>(null) }
      var pickedMediaType by remember { mutableStateOf("image") }

      val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri?.let {
          pickedMediaUri = it.toString()
          pickedMediaType = "image"
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
          .fillMaxWidth()
          .background(LoopNavyDeep)
          .padding(horizontal = 8.dp, vertical = 8.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = { onSelectConversation(null) }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Inbox", tint = LoopWhite)
          }
          Column {
            Text("@$peerName", style = MaterialTheme.typography.titleMedium, color = LoopWhite)
            Text(
              text = if (peerTyping) "typing..." else "Participant-only encrypted access",
              style = MaterialTheme.typography.labelSmall,
              color = if (peerTyping) LoopOrange else LoopEmerald,
            )
          }
        }
        Row {
          IconButton(onClick = { onReportConversation(activeConv.id) }) {
            Icon(Icons.Rounded.Flag, contentDescription = "Report conversation", tint = LoopGold)
          }
          IconButton(onClick = { onBlockPeer(peerId, peerName) }) {
            Icon(Icons.Rounded.Block, contentDescription = "Block user", tint = LoopCrimson)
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
          val isMe = msg.senderId == currentUserId
          Row(
            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Surface(
              color = if (isMe) LoopOrange else LoopNavySurface,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth(0.78f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                if (!msg.mediaUrl.isNullOrBlank()) {
                  AsyncImage(
                    model = msg.mediaUrl,
                    contentDescription = "Shared media",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(150.dp)
                      .clip(RoundedCornerShape(10.dp)),
                  )
                  Spacer(Modifier.height(6.dp))
                }
                if (msg.text.isNotBlank()) {
                  Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = LoopWhite)
                }
                Row(
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isMe) {
                      Icon(Icons.Rounded.DoneAll, contentDescription = "Delivered", tint = LoopWhite.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                    }
                  }
                  if (isMe) {
                    Icon(
                      Icons.Rounded.Delete,
                      contentDescription = "Delete message",
                      tint = LoopWhite.copy(alpha = 0.8f),
                      modifier = Modifier
                        .size(16.dp)
                        .clickable { onDeleteMessage(activeConv.id, msg.id) },
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (pickedMediaUri != null) {
        Surface(color = LoopNavyElevated, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(8.dp),
          ) {
            Text("Attachment ready", color = LoopGold, style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { pickedMediaUri = null }) { Text("Remove") }
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
      ) {
        IconButton(
          onClick = {
            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
          },
        ) {
          Icon(Icons.Rounded.AttachFile, contentDescription = "Attach media", tint = LoopOrange)
        }
        OutlinedTextField(
          value = msgInput,
          onValueChange = {
            if (it.length <= 1000) {
              msgInput = it
              onSetTyping(activeConv.id, it.isNotBlank())
            }
          },
          placeholder = { Text("Message @$peerName...") },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("chat_message_input"),
        )
        Spacer(Modifier.width(8.dp))
        IconButton(
          onClick = {
            if (msgInput.isNotBlank() || pickedMediaUri != null) {
              onSendMessage(activeConv.id, peerId, msgInput, pickedMediaUri, pickedMediaType)
              msgInput = ""
              pickedMediaUri = null
              onSetTyping(activeConv.id, false)
            }
          },
          modifier = Modifier
            .background(LoopOrange, CircleShape)
            .testTag("chat_send_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = LoopWhite)
        }
      }
    }
  }

  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      title = { Text("Chat Privacy Settings") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            "everyone" to "Everyone can message me",
            "followers" to "Only followed creators (Message Requests)",
            "nobody" to "Turn off incoming DMs",
          ).forEach { (key, label) ->
            val selected = allowMessagesFrom == key
            Surface(
              color = if (selected) LoopOrange.copy(alpha = 0.22f) else LoopNavySurface,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  onChangeChatPrivacy(key)
                  showPrivacyDialog = false
                },
            ) {
              Text(
                text = label,
                color = if (selected) LoopOrange else LoopWhite,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = { showPrivacyDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = LoopOrange)) {
          Text("Done")
        }
      },
    )
  }
}
