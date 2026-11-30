package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.ExoPlayerCacheManager
import com.example.model.LoopCatalog
import com.example.model.ShortVideo
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopNavy
import com.example.ui.theme.LoopNavyDeep
import com.example.ui.theme.LoopNavyElevated
import com.example.ui.theme.LoopNavySurface
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopWhite

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.ImeAction

@Composable
fun ExploreScreen(
  currentUserId: String,
  videosState: UiState<List<ShortVideo>>,
  creatorsState: UiState<List<UserProfile>>,
  followingIds: Set<String>,
  blockedUserIds: Set<String>,
  recentSearches: List<String> = emptyList(),
  onRecordSearch: (String) -> Unit = {},
  onClearSearches: () -> Unit = {},
  onToggleFollowCreator: (UserProfile, Boolean) -> Unit,
  onOpenAudioLibrary: () -> Unit = {},
  onOpenLiveStreams: () -> Unit = {},
  onOpenChatWithCreator: (UserProfile) -> Unit = {},
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf("All") }
  var selectedHashtag by remember { mutableStateOf<String?>(null) }
  var selectedRegion by remember { mutableStateOf("All") }
  var previewVideo by remember { mutableStateOf<ShortVideo?>(null) }

  if (previewVideo != null) {
    BackHandler { previewVideo = null }
  }

  val videos = (videosState as? UiState.Success)?.data.orEmpty()
  val creators = (creatorsState as? UiState.Success)?.data.orEmpty()
    .filter { it.userId != currentUserId && it.userId !in blockedUserIds }

  val filteredCreators =
    remember(creators, searchQuery) {
      val q = searchQuery.trim().lowercase()
      if (q.isEmpty()) creators
      else creators.filter {
        it.username.lowercase().contains(q) ||
          it.displayName.lowercase().contains(q) ||
          it.bio.lowercase().contains(q)
      }
    }

  val regionalFilters = remember { listOf("All", "Hindi", "Hinglish", "English", "Tamil", "Telugu", "Marathi", "Bengali") }

  val filteredVideos =
    remember(videos, searchQuery, selectedCategory, selectedHashtag, selectedRegion, blockedUserIds) {
      val q = searchQuery.trim().lowercase()
      videos
        .filter { it.creatorId !in blockedUserIds }
        .filter { selectedCategory == "All" || it.category.equals(selectedCategory, ignoreCase = true) }
        .filter { vid ->
          selectedHashtag == null || vid.hashtags.any {
            "#${it.removePrefix("#")}".equals(selectedHashtag, ignoreCase = true)
          }
        }
        .filter { vid ->
          selectedRegion == "All" ||
            vid.caption.contains(selectedRegion, ignoreCase = true) ||
            vid.soundName.contains(selectedRegion, ignoreCase = true) ||
            vid.hashtags.any { it.contains(selectedRegion, ignoreCase = true) }
        }
        .filter { vid ->
          q.isEmpty() ||
            vid.caption.lowercase().contains(q) ||
            vid.creatorUsername.lowercase().contains(q) ||
            vid.category.lowercase().contains(q) ||
            vid.hashtags.any { it.lowercase().contains(q.removePrefix("#")) }
        }
        .sortedByDescending { it.viewsCount + it.likesCount * 3L }
    }

  LazyColumn(
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = Modifier
      .fillMaxSize()
      .background(LoopNavy)
      .statusBarsPadding(),
  ) {
    item {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(
          text = "Explore Bharat",
          style = MaterialTheme.typography.headlineLarge,
          color = LoopWhite,
        )
        Text(
          text = "Discover trending creators, sounds, live rooms & categories",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search videos, @creators, #hashtags...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = {
            if (searchQuery.isNotBlank()) onRecordSearch(searchQuery)
          }),
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_search_field"),
        )

        if (recentSearches.isNotEmpty()) {
          Spacer(Modifier.height(8.dp))
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Recent Searches", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onClearSearches) { Text("Clear", color = LoopOrange) }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(recentSearches) { item ->
              FilterChip(
                selected = searchQuery == item,
                onClick = { searchQuery = item },
                label = { Text(item) },
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedButton(
            onClick = onOpenAudioLibrary,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("open_audio_library_button"),
          ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Audio Library", color = LoopWhite)
          }
          OutlinedButton(
            onClick = onOpenLiveStreams,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("open_live_rooms_button"),
          ) {
            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = LoopGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Live Rooms", color = LoopWhite)
          }
        }
      }
    }

    // Regional Language Filters
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(regionalFilters) { lang ->
          val active = selectedRegion == lang
          FilterChip(
            selected = active,
            onClick = { selectedRegion = lang },
            label = { Text(if (lang == "All") "All Regions" else lang) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = LoopOrange,
              selectedLabelColor = LoopWhite,
            ),
          )
        }
      }
    }

    // Trending Hashtags
    item {
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 16.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = LoopOrange,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = "Trending Hashtags",
            style = MaterialTheme.typography.titleMedium,
            color = LoopWhite,
          )
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(LoopCatalog.trendingHashtags) { tag ->
            val selected = selectedHashtag == tag
            FilterChip(
              selected = selected,
              onClick = { selectedHashtag = if (selected) null else tag },
              label = { Text(tag) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = LoopOrange,
                selectedLabelColor = LoopWhite,
              ),
            )
          }
        }
      }
    }

    // Categories
    item {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(LoopCatalog.categories) { cat ->
          val active = selectedCategory == cat
          Surface(
            color = if (active) LoopOrange else LoopNavySurface,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable { selectedCategory = cat },
          ) {
            Text(
              text = cat,
              style = MaterialTheme.typography.labelLarge,
              color = LoopWhite,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }
    }

    // Recommended Creators
    if (filteredCreators.isNotEmpty()) {
      item {
        Column {
          Text(
            text = "Recommended Creators",
            style = MaterialTheme.typography.titleLarge,
            color = LoopWhite,
            modifier = Modifier.padding(horizontal = 16.dp),
          )
          Spacer(Modifier.height(10.dp))
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(filteredCreators, key = { it.userId }) { creator ->
              val isFollowing = creator.userId in followingIds
              Card(
                colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.width(172.dp),
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(14.dp),
                ) {
                  Surface(
                    color = LoopOrange,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = creator.displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = LoopWhite,
                      )
                    }
                  }
                  Spacer(Modifier.height(8.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = creator.displayName,
                      style = MaterialTheme.typography.titleMedium,
                      color = LoopWhite,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (creator.premiumActive || creator.monetizedCreator) {
                      Spacer(Modifier.width(4.dp))
                      Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Verified",
                        tint = LoopGold,
                        modifier = Modifier.size(14.dp),
                      )
                    }
                  }
                  Text(
                    text = "@${creator.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = "${formatCompactCount(creator.followersCount)} followers",
                    style = MaterialTheme.typography.labelSmall,
                    color = LoopOrange,
                  )
                  Spacer(Modifier.height(10.dp))
                  Button(
                    onClick = { onToggleFollowCreator(creator, isFollowing) },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = if (isFollowing) LoopNavyElevated else LoopOrange,
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = if (isFollowing) "Following" else "Follow",
                      style = MaterialTheme.typography.labelLarge,
                    )
                  }
                  Spacer(Modifier.height(4.dp))
                  OutlinedButton(
                    onClick = { onOpenChatWithCreator(creator) },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Message", style = MaterialTheme.typography.labelMedium, color = LoopWhite)
                  }
                }
              }
            }
          }
        }
      }
    }

    // Popular Videos Grid (2-column pairs)
    item {
      Text(
        text = "Popular Videos (${filteredVideos.size})",
        style = MaterialTheme.typography.titleLarge,
        color = LoopWhite,
        modifier = Modifier.padding(horizontal = 16.dp),
      )
    }

    if (filteredVideos.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
          ) {
            Text(
              text = "No matching reels found",
              style = MaterialTheme.typography.titleMedium,
              color = LoopWhite,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Try clearing filters or search keywords.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      val rows = filteredVideos.chunked(2)
      items(rows) { rowVideos ->
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          rowVideos.forEach { video ->
            ExploreVideoTile(
              video = video,
              modifier = Modifier.weight(1f),
              onClick = { previewVideo = video },
            )
          }
          if (rowVideos.size == 1) {
            Spacer(Modifier.weight(1f))
          }
        }
      }
    }
  }

  previewVideo?.let { vid ->
    VideoPreviewDialog(
      video = vid,
      onDismiss = { previewVideo = null },
    )
  }
}

@Composable
private fun ExploreVideoTile(
  video: ShortVideo,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = LoopNavySurface),
    modifier = modifier
      .aspectRatio(0.68f)
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("explore_video_tile_${video.id}"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (!video.thumbnailUrl.isNullOrBlank()) {
        AsyncImage(
          model = video.thumbnailUrl,
          contentDescription = video.caption,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.linearGradient(
                colors = listOf(LoopNavyElevated, LoopNavyDeep)
              )
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = LoopOrange.copy(alpha = 0.8f),
            modifier = Modifier.size(44.dp),
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                androidx.compose.ui.graphics.Color.Transparent,
                LoopNavyDeep.copy(alpha = 0.88f),
              )
            )
          )
      )

      Surface(
        color = LoopNavyDeep.copy(alpha = 0.78f),
        shape = RoundedCornerShape(50),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(8.dp),
      ) {
        Text(
          text = "${video.durationSec}s • ${video.qualityLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = LoopWhite,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }

      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(10.dp),
      ) {
        Text(
          text = video.category,
          style = MaterialTheme.typography.labelSmall,
          color = LoopOrange,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = video.caption,
          style = MaterialTheme.typography.bodyMedium,
          color = LoopWhite,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "@${video.creatorUsername} • ${formatCompactCount(video.viewsCount)} views",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPreviewDialog(
  video: ShortVideo,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val player = remember(video.id) {
    ExoPlayerCacheManager.createPlayer(context, "Auto").apply {
      ExoPlayerCacheManager.prepareVideo(this, video.videoUrl)
      playWhenReady = true
    }
  }
  DisposableEffect(player) {
    onDispose { player.release() }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(LoopNavyDeep),
    ) {
      AndroidView(
        factory = { ctx ->
          PlayerView(ctx).apply {
            useController = true
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            this.player = player
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .statusBarsPadding()
          .padding(16.dp)
          .background(LoopNavyDeep.copy(alpha = 0.7f), CircleShape),
      ) {
        Icon(Icons.Rounded.Close, contentDescription = "Close video", tint = LoopWhite)
      }
      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .navigationBarsPadding()
          .padding(18.dp),
      ) {
        Text(
          text = "@${video.creatorUsername}",
          style = MaterialTheme.typography.titleMedium,
          color = LoopOrange,
        )
        Text(
          text = video.caption,
          style = MaterialTheme.typography.bodyLarge,
          color = LoopWhite,
        )
      }
    }
  }
}
