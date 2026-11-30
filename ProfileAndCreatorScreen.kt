package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BlockedUser
import com.example.model.BookmarkItem
import com.example.model.LoopCatalog
import com.example.model.MonetizationApplication
import com.example.model.NotificationItem
import com.example.model.ShortVideo
import com.example.model.UiState
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.example.model.WatchHistoryItem
import com.example.ui.theme.LoopCrimson
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite
import java.util.Locale

import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import com.example.data.LoopLanguage
import com.example.model.CreatorVerificationApp

private enum class ProfileSubTab(val label: String) {
  MY_REELS("My Reels"),
  SAVED("Saved"),
  HISTORY("History"),
  CREATOR_STUDIO("Creator Studio"),
}

@Composable
fun ProfileAndCreatorScreen(
  userProfile: UserProfile?,
  privateInfo: UserPrivateInfo?,
  myVideosState: UiState<List<ShortVideo>>,
  bookmarksState: UiState<List<BookmarkItem>>,
  watchHistoryState: UiState<List<WatchHistoryItem>>,
  monetizationAppsState: UiState<List<MonetizationApplication>>,
  verificationsState: UiState<List<CreatorVerificationApp>> = UiState.Success(emptyList()),
  notificationsState: UiState<List<NotificationItem>>,
  blockedUsersState: UiState<List<BlockedUser>>,
  isBusy: Boolean,
  themeMode: String = "dark",
  appLanguage: String = "en",
  onThemeModeChange: (String) -> Unit = {},
  onAppLanguageChange: (String) -> Unit = {},
  onUpdateProfile: (
    username: String,
    displayName: String,
    bio: String,
    accountRole: String,
    profileVisibility: String,
    interests: List<String>,
    mobileNumber: String?,
    onDone: () -> Unit,
  ) -> Unit,
  onUpdateNotifPrefs: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
  onSubmitMonetization: (String, Long, Boolean, () -> Unit) -> Unit,
  onSubmitVerification: (String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
  onExportData: () -> Unit = {},
  onOpenChat: () -> Unit = {},
  onOpenLive: () -> Unit = {},
  onOpenHelpCenter: () -> Unit = {},
  onMarkNotifRead: (String) -> Unit,
  onUnblockUser: (String) -> Unit,
  onDeleteAccount: () -> Unit,
  onSignOut: () -> Unit,
) {
  var activeSubTab by remember { mutableStateOf(ProfileSubTab.MY_REELS) }
  var showEditProfileDialog by remember { mutableStateOf(false) }
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }
  var showMonetizationDialog by remember { mutableStateOf(false) }
  var showVerificationDialog by remember { mutableStateOf(false) }
  var showLegalDocTitle by remember { mutableStateOf<String?>(null) }
  var confirmDeleteAccount by remember { mutableStateOf(false) }

  val myVideos = (myVideosState as? UiState.Success)?.data.orEmpty()
  val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
  val history = (watchHistoryState as? UiState.Success)?.data.orEmpty()
  val monApps = (monetizationAppsState as? UiState.Success)?.data.orEmpty()
  val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
  val blockedUsers = (blockedUsersState as? UiState.Success)?.data.orEmpty()
  val unreadCount = notifications.count { !it.read }

  val totalViews = myVideos.sumOf { it.viewsCount }
  val totalLikes = myVideos.sumOf { it.likesCount }
  val totalComments = myVideos.sumOf { it.commentsCount }
  val totalShares = myVideos.sumOf { it.sharesCount }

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
      // Header Bar
      item {
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "@${userProfile?.username ?: "loop_user"}",
            style = MaterialTheme.typography.headlineMedium,
            color = LoopWhite,
          )
          Row {
            IconButton(
              onClick = { showNotificationsDialog = true },
              modifier = Modifier.testTag("notifications_button"),
            ) {
              BadgedBox(
                badge = {
                  if (unreadCount > 0) {
                    Badge(containerColor = LoopOrange) { Text(unreadCount.toString()) }
                  }
                }
              ) {
                Icon(
                  Icons.Rounded.Notifications,
                  contentDescription = stringResource(R.string.cd_notifications),
                  tint = LoopWhite,
                )
              }
            }
            IconButton(
              onClick = { showPrivacyDialog = true },
              modifier = Modifier.testTag("privacy_settings_button"),
            ) {
              Icon(
                Icons.Rounded.Security,
                contentDescription = stringResource(R.string.cd_settings),
                tint = LoopWhite,
              )
            }
            IconButton(
              onClick = onSignOut,
              modifier = Modifier.testTag("sign_out_button"),
            ) {
              Icon(
                Icons.AutoMirrored.Rounded.Logout,
                contentDescription = "Sign out",
                tint = LoopOrange,
              )
            }
          }
        }
      }

      // Profile Summary Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
          ) {
            Surface(
              color = LoopOrange,
              shape = CircleShape,
              modifier = Modifier.size(72.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = (userProfile?.displayName?.take(1) ?: "L").uppercase(),
                  style = MaterialTheme.typography.headlineLarge,
                  color = LoopWhite,
                )
              }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = userProfile?.displayName ?: "LOOP INDIA User",
                style = MaterialTheme.typography.titleLarge,
                color = LoopWhite,
              )
              if (userProfile?.premiumActive == true) {
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Loop Gold", tint = LoopGold)
              }
              if (userProfile?.monetizedCreator == true || userProfile?.verifiedCreator == true) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.Verified, contentDescription = "Verified Creator", tint = LoopEmerald)
              }
            }
            Spacer(Modifier.height(4.dp))
            Surface(
              color = LoopNavyElevated,
              shape = RoundedCornerShape(50),
            ) {
              Text(
                text = "${userProfile?.accountRole?.uppercase() ?: "VIEWER"} ACCOUNT • ${userProfile?.profileVisibility?.uppercase() ?: "PUBLIC"}",
                style = MaterialTheme.typography.labelSmall,
                color = LoopOrange,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            if (!userProfile?.bio.isNullOrBlank()) {
              Spacer(Modifier.height(8.dp))
              Text(
                text = userProfile?.bio.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(14.dp))
            Row(
              horizontalArrangement = Arrangement.SpaceEvenly,
              modifier = Modifier.fillMaxWidth(),
            ) {
              ProfileStat(formatCompactCount(userProfile?.followersCount ?: 0L), "Followers")
              ProfileStat(formatCompactCount(userProfile?.followingCount ?: 0L), "Following")
              ProfileStat(formatCompactCount(totalLikes), "Likes")
              ProfileStat(formatCompactCount(totalViews), "Views")
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
              onClick = { showEditProfileDialog = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_profile_button"),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(8.dp))
              Text("Edit Profile & Account Mode", color = LoopWhite)
            }
            Spacer(Modifier.height(10.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedButton(
                onClick = onOpenChat,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("profile_open_chat_button"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Chat", color = LoopWhite, maxLines = 1)
              }
              OutlinedButton(
                onClick = onOpenLive,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("profile_open_live_button"),
              ) {
                Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = LoopGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Live", color = LoopWhite, maxLines = 1)
              }
              OutlinedButton(
                onClick = onOpenHelpCenter,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("profile_open_help_button"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = LoopEmerald, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Help", color = LoopWhite, maxLines = 1)
              }
            }
          }
        }
      }

      // Sub-tabs
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(ProfileSubTab.entries) { tab ->
            val selected = activeSubTab == tab
            Surface(
              color = if (selected) LoopOrange else LoopNavySurface,
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { activeSubTab = tab }
                .testTag("profile_tab_${tab.name.lowercase()}"),
            ) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelLarge,
                color = LoopWhite,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              )
            }
          }
        }
      }

      when (activeSubTab) {
        ProfileSubTab.MY_REELS -> {
          if (myVideos.isEmpty()) {
            item {
              EmptyProfileCard("No uploaded reels yet", "Head to the Upload tab to record or share your first 10–60s video.")
            }
          } else {
            items(myVideos, key = { it.id }) { vid ->
              VideoListRowCard(
                title = vid.caption,
                subtitle = "${vid.category} • ${vid.viewsCount} views • ${vid.likesCount} likes • ${vid.durationSec}s",
              )
            }
          }
        }
        ProfileSubTab.SAVED -> {
          if (bookmarks.isEmpty()) {
            item {
              EmptyProfileCard("No saved videos", "Tap Bookmark on any reel in Home to save it here.")
            }
          } else {
            items(bookmarks, key = { it.id }) { bm ->
              VideoListRowCard(
                title = bm.videoCaption,
                subtitle = "@${bm.creatorUsername}",
              )
            }
          }
        }
        ProfileSubTab.HISTORY -> {
          if (history.isEmpty()) {
            item {
              EmptyProfileCard("Watch history empty", "Watched reels appear here and improve your For You recommendations.")
            }
          } else {
            items(history, key = { it.id }) { item ->
              VideoListRowCard(
                title = item.videoCaption,
                subtitle = "${item.category} • Watched ${item.watchDurationSec}s",
              )
            }
          }
        }
        ProfileSubTab.CREATOR_STUDIO -> {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column {
                Image(
                  painter = painterResource(id = R.drawable.img_creator_studio),
                  contentDescription = stringResource(R.string.cd_creator_studio),
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                )
                Column(
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.padding(16.dp),
                ) {
                  Text(
                    text = "Creator Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    color = LoopWhite,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    AnalyticsTile("Views", formatCompactCount(totalViews), Modifier.weight(1f))
                    AnalyticsTile("Likes", formatCompactCount(totalLikes), Modifier.weight(1f))
                    AnalyticsTile("Comments", formatCompactCount(totalComments), Modifier.weight(1f))
                    AnalyticsTile("Shares", formatCompactCount(totalShares), Modifier.weight(1f))
                  }

                  val engagementRate =
                    if (totalViews > 0L) ((totalLikes + totalComments + totalShares) * 100.0 / totalViews)
                    else 0.0
                  Text(
                    text = "Engagement Rate: ${String.format(Locale.US, "%.1f", engagementRate)}% • Videos: ${myVideos.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LoopOrange,
                  )

                  // Compose Canvas Bar Chart of recent video performance
                  val chartValues =
                    if (myVideos.isEmpty()) listOf(10f, 18f, 14f, 26f, 22f)
                    else myVideos.take(7).map { (it.viewsCount + it.likesCount * 2L).coerceAtLeast(1L).toFloat() }
                  val maxVal = chartValues.maxOrNull()?.coerceAtLeast(1f) ?: 1f

                  Text(
                    text = if (myVideos.isEmpty()) "Sample Channel Velocity Preview" else "Recent Reels Reach",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Canvas(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(100.dp)
                      .padding(top = 6.dp),
                  ) {
                    val count = chartValues.size
                    val barSpace = size.width / count.toFloat()
                    val barW = barSpace * 0.54f
                    chartValues.forEachIndexed { idx, value ->
                      val h = (value / maxVal) * size.height
                      drawRoundRect(
                        color = LoopOrange,
                        topLeft = Offset(idx * barSpace + (barSpace - barW) / 2f, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(10f, 10f),
                      )
                    }
                  }
                }
              }
            }
          }

          // Creator Monetization Eligibility & ₹500 Application Card
          item {
            val followers = userProfile?.followersCount ?: 0L
            val eligible = followers >= 10_000L
            val latestApp = monApps.firstOrNull()

            Card(
              colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, tint = LoopGold)
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = "Creator Monetization Program",
                    style = MaterialTheme.typography.titleLarge,
                    color = LoopWhite,
                  )
                }
                Text(
                  text = "Eligibility: Minimum 10,000 followers • Verification Fee: ₹500 (terms disclosed before payment; payment does not guarantee approval).",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "Followers Progress: $followers / 10,000",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (eligible) LoopEmerald else LoopOrange,
                )
                LinearProgressIndicator(
                  progress = { (followers.toFloat() / 10_000f).coerceIn(0f, 1f) },
                  color = if (eligible) LoopEmerald else LoopOrange,
                  trackColor = LoopNavyElevated,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                )
                Text(
                  text = "Revenue Share Model: Platform Share 55% • Creator Share 45%",
                  style = MaterialTheme.typography.labelSmall,
                  color = LoopGold,
                )

                if (latestApp != null) {
                  Surface(
                    color = LoopNavyElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Text(
                        text = "Application Status: ${latestApp.status.replace("_", " ").uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = LoopGold,
                      )
                      Text(
                        text = "Channel: ${latestApp.channelName} • Ref: ${latestApp.paymentReference}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopWhite,
                      )
                    }
                  }
                  } else {
                  Button(
                    onClick = { showMonetizationDialog = true },
                    enabled = eligible && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(48.dp)
                      .testTag("apply_monetization_button"),
                  ) {
                    Text(
                      if (eligible) "Apply for Monetization (₹500)"
                      else "Reach 10,000 Followers to Apply"
                    )
                  }
                }
              }
            }
          }

          // Creator Blue-Tick Verification Card
          item {
            val verifApps = (verificationsState as? UiState.Success)?.data.orEmpty()
            val latestVerif = verifApps.firstOrNull()
            Card(
              colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.Badge, contentDescription = null, tint = LoopEmerald)
                  Spacer(Modifier.width(6.dp))
                  Text("Creator Identity Verification", style = MaterialTheme.typography.titleLarge, color = LoopWhite)
                }
                Text(
                  text = if (userProfile?.verifiedCreator == true) {
                    "Your account carries the official LOOP INDIA Verified Creator badge."
                  } else {
                    "Apply for official verification with legal name, ID reference, and creator portfolio. Reviewed strictly by admins."
                  },
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (latestVerif != null) {
                  Surface(
                    color = LoopNavyElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Text(
                        text = "Verification Status: ${latestVerif.status.replace("_", " ").uppercase()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = LoopGold,
                      )
                      Text(
                        text = "${latestVerif.legalName} (@${latestVerif.handle})",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopWhite,
                      )
                    }
                  }
                } else if (userProfile?.verifiedCreator != true) {
                  OutlinedButton(
                    onClick = { showVerificationDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("apply_verification_button"),
                  ) {
                    Text("Apply for Verified Badge", color = LoopWhite)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Edit Profile & Role Dialog
  if (showEditProfileDialog) {
    var editUsername by remember { mutableStateOf(userProfile?.username.orEmpty()) }
    var editDisplay by remember { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var editBio by remember { mutableStateOf(userProfile?.bio.orEmpty()) }
    var editRole by remember { mutableStateOf(userProfile?.accountRole ?: "viewer") }
    var editVisibility by remember { mutableStateOf(userProfile?.profileVisibility ?: "public") }
    var editMobile by remember { mutableStateOf(privateInfo?.mobileNumber.orEmpty()) }
    var editInterests by remember { mutableStateOf(userProfile?.interests.orEmpty()) }

    AlertDialog(
      onDismissRequest = { showEditProfileDialog = false },
      title = { Text("Profile & Account Setup") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = editUsername,
            onValueChange = { editUsername = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = editDisplay,
            onValueChange = { editDisplay = it },
            label = { Text("Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = editBio,
            onValueChange = { if (it.length <= 200) editBio = it },
            label = { Text("Bio") },
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = editMobile,
            onValueChange = { editMobile = it.filter { c -> c.isDigit() }.take(10) },
            label = { Text("Mobile (Optional for Recharge)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("viewer", "creator").forEach { role ->
              Surface(
                color = if (editRole == role) LoopOrange else LoopNavyElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .clickable { editRole = role },
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                  Text(role.uppercase(), style = MaterialTheme.typography.labelLarge, color = LoopWhite)
                }
              }
            }
          }
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Public Profile", style = MaterialTheme.typography.bodyMedium)
            Switch(
              checked = editVisibility == "public",
              onCheckedChange = { editVisibility = if (it) "public" else "private" },
            )
          }
          Text("Interests", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(LoopCatalog.categories.filter { it != "All" }) { cat ->
              val picked = cat in editInterests
              Surface(
                color = if (picked) LoopOrange else LoopNavyElevated,
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable {
                  editInterests = if (picked) editInterests - cat else (editInterests + cat).take(10)
                },
              ) {
                Text(
                  text = cat,
                  style = MaterialTheme.typography.labelSmall,
                  color = LoopWhite,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateProfile(
              editUsername,
              editDisplay,
              editBio,
              editRole,
              editVisibility,
              editInterests,
              editMobile.takeIf { it.isNotBlank() },
            ) { showEditProfileDialog = false }
          },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
      },
    )
  }

  // Monetization ₹500 Fee Disclosure Dialog
  if (showMonetizationDialog) {
    var channelName by remember { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var feeTermsAccepted by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { showMonetizationDialog = false },
      title = { Text("Creator Monetization Application") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = channelName,
            onValueChange = { channelName = it },
            label = { Text("Channel Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Surface(
            color = LoopNavyDeep,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text("Application Fee Disclosure (₹500)", style = MaterialTheme.typography.titleMedium, color = LoopGold)
              Spacer(Modifier.height(4.dp))
              Text(
                text = "• ₹500 fee covers manual compliance & creator identity verification.\n" +
                  "• Payment does NOT guarantee approval.\n" +
                  "• Non-refundable once review starts; eligible for refund within 7 days if rejected for technical issues.\n" +
                  "• Revenue Share: 55% Platform / 45% Creator.",
                style = MaterialTheme.typography.bodyMedium,
                color = LoopWhite,
              )
            }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { feeTermsAccepted = !feeTermsAccepted },
          ) {
            Checkbox(checked = feeTermsAccepted, onCheckedChange = { feeTermsAccepted = it })
            Text(
              text = "I accept the ₹500 application fee and refund terms.",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSubmitMonetization(
              channelName,
              userProfile?.followersCount ?: 0L,
              feeTermsAccepted,
            ) { showMonetizationDialog = false }
          },
          enabled = feeTermsAccepted && channelName.trim().length >= 2,
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) {
          Text("Submit & Pay ₹500")
        }
      },
      dismissButton = {
        TextButton(onClick = { showMonetizationDialog = false }) { Text("Cancel") }
      },
    )
  }

  // Notifications & Preferences Dialog
  if (showNotificationsDialog) {
    var nLikes by remember(privateInfo) { mutableStateOf(privateInfo?.notifLikes ?: true) }
    var nComments by remember(privateInfo) { mutableStateOf(privateInfo?.notifComments ?: true) }
    var nFollowers by remember(privateInfo) { mutableStateOf(privateInfo?.notifFollowers ?: true) }
    var nRewards by remember(privateInfo) { mutableStateOf(privateInfo?.notifRewards ?: true) }
    var nMonetization by remember(privateInfo) { mutableStateOf(privateInfo?.notifMonetization ?: true) }

    AlertDialog(
      onDismissRequest = { showNotificationsDialog = false },
      title = { Text("Notifications & Alerts") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (notifications.isEmpty()) {
            Text("No notifications yet.", style = MaterialTheme.typography.bodyMedium)
          } else {
            notifications.take(5).forEach { n ->
              Surface(
                color = if (n.read) LoopNavy else LoopNavyElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onMarkNotifRead(n.id) },
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(n.title, style = MaterialTheme.typography.labelLarge, color = LoopOrange)
                  Text(n.body, style = MaterialTheme.typography.bodyMedium, color = LoopWhite)
                }
              }
            }
          }
          Spacer(Modifier.height(6.dp))
          Text("Alert Preferences", style = MaterialTheme.typography.titleMedium)
          NotifPrefToggle("Likes & Comments", nLikes && nComments) {
            nLikes = it; nComments = it
          }
          NotifPrefToggle("New Followers", nFollowers) { nFollowers = it }
          NotifPrefToggle("Rewards & Recharges", nRewards) { nRewards = it }
          NotifPrefToggle("Monetization Updates", nMonetization) { nMonetization = it }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateNotifPrefs(nLikes, nComments, nFollowers, nRewards, nMonetization)
            showNotificationsDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) {
          Text("Save Prefs")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNotificationsDialog = false }) { Text("Close") }
      },
    )
  }

  // Privacy, Theme, Language, Data Export & Legal Dialog
  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      title = { Text("Appearance, Language & Privacy") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Theme", style = MaterialTheme.typography.titleMedium)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("dark" to "Dark", "light" to "Light", "system" to "System").forEach { (mode, label) ->
              val selected = themeMode == mode
              Surface(
                color = if (selected) LoopOrange else LoopNavyElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .clickable { onThemeModeChange(mode) }
                  .testTag("theme_option_$mode"),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                  Text(label, style = MaterialTheme.typography.labelMedium, color = LoopWhite)
                }
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Language, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Language (EN / HI / Hinglish)", style = MaterialTheme.typography.titleMedium)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            LoopLanguage.entries.forEach { lang ->
              val selected = appLanguage == lang.code
              Surface(
                color = if (selected) LoopOrange else LoopNavyElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                  .weight(1f)
                  .clickable { onAppLanguageChange(lang.code) }
                  .testTag("language_option_${lang.code}"),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                  Text(lang.nativeLabel, style = MaterialTheme.typography.labelSmall, color = LoopWhite, maxLines = 1)
                }
              }
            }
          }

          Text("Blocked Users (${blockedUsers.size})", style = MaterialTheme.typography.titleMedium)
          if (blockedUsers.isEmpty()) {
            Text("No blocked accounts.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            blockedUsers.forEach { bu ->
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.Block, contentDescription = null, tint = LoopCrimson, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("@${bu.blockedUsername}", style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = { onUnblockUser(bu.blockedUserId) }) { Text("Unblock") }
              }
            }
          }
          OutlinedButton(
            onClick = {
              showPrivacyDialog = false
              onExportData()
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("export_data_button"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, tint = LoopEmerald, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Export My Account Data (JSON)")
          }
          listOf("Privacy Policy", "Terms & Conditions", "Community Guidelines").forEach { docTitle ->
            OutlinedButton(
              onClick = { showLegalDocTitle = docTitle },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(8.dp))
              Text(docTitle)
            }
          }
          OutlinedButton(
            onClick = { confirmDeleteAccount = true },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = LoopCrimson, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Delete Account & Data", color = LoopCrimson)
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showPrivacyDialog = false }) { Text("Done") }
      },
    )
  }

  // Creator Verification Application Dialog
  if (showVerificationDialog) {
    var legalName by remember { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var docRef by remember { mutableStateOf("") }
    var portfolio by remember { mutableStateOf("") }
    var verifCat by remember { mutableStateOf("Entertainment") }

    AlertDialog(
      onDismissRequest = { showVerificationDialog = false },
      title = { Text("Apply for Verified Badge") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = legalName,
            onValueChange = { legalName = it },
            label = { Text("Full Legal Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = docRef,
            onValueChange = { docRef = it },
            label = { Text("Govt ID Reference (masked e.g. PAN-XXXX1234)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = portfolio,
            onValueChange = { portfolio = it },
            label = { Text("Portfolio / Press Link (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSubmitVerification(
              legalName,
              userProfile?.username ?: "loop_user",
              verifCat,
              docRef,
              portfolio,
            ) { showVerificationDialog = false }
          },
          enabled = legalName.trim().length >= 2 && docRef.trim().length >= 4 && !isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
        ) {
          Text("Submit Application")
        }
      },
      dismissButton = {
        TextButton(onClick = { showVerificationDialog = false }) { Text("Cancel") }
      },
    )
  }

  showLegalDocTitle?.let { docTitle ->
    AlertDialog(
      onDismissRequest = { showLegalDocTitle = null },
      title = { Text(docTitle) },
      text = {
        Text(
          when (docTitle) {
            "Privacy Policy" ->
              "LOOP INDIA isolates PII (email, mobile number) in owner-only private storage, uses Android Photo Picker without broad storage permissions, and supports full account/data deletion."
            "Terms & Conditions" ->
              "Creators must hold 10,000+ followers to apply for monetization (₹500 verification fee; non-guaranteed approval). Mobile recharges remain pending until verified by the licensed provider."
            else ->
              "Zero tolerance for spam, artificial engagement, invalid ad traffic, harassment, or copyright infringement. Violations result in content removal and reward forfeiture."
          }
        )
      },
      confirmButton = {
        TextButton(onClick = { showLegalDocTitle = null }) { Text("Close") }
      },
    )
  }

  if (confirmDeleteAccount) {
    AlertDialog(
      onDismissRequest = { confirmDeleteAccount = false },
      title = { Text("Confirm Account Deletion") },
      text = {
        Text("This permanently deletes your LOOP INDIA profile and private info and signs you out. This action cannot be undone.")
      },
      confirmButton = {
        Button(
          onClick = {
            confirmDeleteAccount = false
            showPrivacyDialog = false
            onDeleteAccount()
          },
          colors = ButtonDefaults.buttonColors(containerColor = LoopCrimson),
        ) {
          Text("Delete Permanently")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDeleteAccount = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun ProfileStat(value: String, label: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = MaterialTheme.typography.titleLarge, color = LoopWhite)
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun AnalyticsTile(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    color = LoopNavyElevated,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(10.dp),
    ) {
      Text(value, style = MaterialTheme.typography.titleLarge, color = LoopOrange)
      Text(label, style = MaterialTheme.typography.labelSmall, color = LoopWhite)
    }
  }
}

@Composable
private fun VideoListRowCard(title: String, subtitle: String) {
  Card(
    colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(14.dp),
    ) {
      Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(12.dp))
      Column {
        Text(title, style = MaterialTheme.typography.titleMedium, color = LoopWhite, maxLines = 1)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun EmptyProfileCard(title: String, body: String) {
  Card(
    colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = LoopWhite)
      Spacer(Modifier.height(4.dp))
      Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun NotifPrefToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  Row(
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Switch(checked = checked, onCheckedChange = onChange)
  }
}
