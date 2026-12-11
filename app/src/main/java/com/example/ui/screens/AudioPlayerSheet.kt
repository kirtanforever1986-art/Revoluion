package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.DownloadState
import com.example.player.PlaybackUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.Skip15Icon
import com.example.ui.components.formatDuration
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

@Composable
fun AudioPlayerSheet(
    track: AudioTrackEntity,
    allTracks: List<AudioTrackEntity>,
    tracksById: Map<String, AudioTrackEntity>,
    playbackFlow: StateFlow<PlaybackUiState>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipBack15: () -> Unit,
    onSkipForward15: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearUpcomingQueue: () -> Unit,
    onAddRecommendedToQueue: (AudioTrackEntity) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onSetSleepTimerEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showQueue by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    val playback by playbackFlow.collectAsStateWithLifecycle()

    BackHandler {
        if (showQueue) showQueue = false else onDismiss()
    }

    val primaryGold = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val onBgColor = MaterialTheme.colorScheme.onBackground

    Surface(
        color = bgColor,
        contentColor = onBgColor,
        modifier = modifier
            .fillMaxSize()
            .testTag("full_audio_player")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGold.copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = center.copy(y = size.height * 0.28f),
                        radius = size.maxDimension * 0.52f
                    ),
                    radius = size.maxDimension * 0.52f,
                    center = center.copy(y = size.height * 0.28f)
                )
            }

            if (showQueue) {
                QueueView(
                    queueIds = playback.queueTrackIds,
                    currentIndex = playback.currentQueueIndex,
                    allTracks = allTracks,
                    tracksById = tracksById,
                    strings = strings,
                    onClose = { showQueue = false },
                    onJump = onJumpToQueueIndex,
                    onRemove = onRemoveFromQueue,
                    onMove = onMoveQueueItem,
                    onClearUpcoming = onClearUpcomingQueue,
                    onAddRecommended = onAddRecommendedToQueue
                )
            } else {
                val nextTrack = remember(playback.queueTrackIds, playback.currentQueueIndex, tracksById) {
                    val nextIdx = playback.currentQueueIndex + 1
                    playback.queueTrackIds.getOrNull(nextIdx)?.let { tracksById[it] }
                }
                val upcomingCount = remember(playback.queueTrackIds, playback.currentQueueIndex) {
                    (playback.queueTrackIds.size - (playback.currentQueueIndex + 1)).coerceAtLeast(0)
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val artworkSide = minOf(maxWidth * 0.86f, maxHeight * 0.42f).coerceIn(190.dp, 380.dp)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = maxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 12.dp)
                    ) {
                        // 1. Top Bar: Collapse + NOW PLAYING + Queue
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
                                    .testTag("player_collapse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Collapse player",
                                    tint = onBgColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = strings.nowPlaying.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    ),
                                    color = primaryGold,
                                    textAlign = TextAlign.Center
                                )
                                if (track.collectionName.isNotBlank()) {
                                    Text(
                                        text = track.collectionName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        softWrap = true,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showQueue = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f))
                                    .testTag("open_queue_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QueueMusic,
                                    contentDescription = strings.upNextQueue,
                                    tint = onBgColor,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // 2. Hero Artwork scaled harmoniously to screen height
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            tonalElevation = 4.dp,
                            shadowElevation = 14.dp,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .size(artworkSide)
                        ) {
                            CoverArtwork(
                                coverUri = track.coverUri,
                                contentDescription = track.title,
                                shape = RoundedCornerShape(26.dp),
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 3. Title, Artist/Note & Seek + Transport Section
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp)
                                ) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 28.sp
                                        ),
                                        color = onBgColor,
                                        softWrap = true,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val subLine = remember(track.artist, track.yearLabel) {
                                        if (track.yearLabel.isNotBlank()) "${track.artist} • ${track.yearLabel}"
                                        else track.artist
                                    }
                                    Text(
                                        text = subLine,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        softWrap = true,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onToggleFavorite,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = strings.favourites,
                                        tint = if (track.isFavorite) primaryGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            SlimSeekBarSection(
                                playbackFlow = playbackFlow,
                                fallbackDurationMs = track.durationMs,
                                onSeekTo = onSeekTo
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(onClick = onToggleShuffle) {
                                    Icon(
                                        imageVector = Icons.Filled.Shuffle,
                                        contentDescription = strings.shuffleLabel,
                                        tint = if (playback.shuffleEnabled) primaryGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                IconButton(
                                    onClick = onSkipPrevious,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("player_skip_previous")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = onBgColor,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Skip15Button(
                                    isForward = false,
                                    onClick = onSkipBack15,
                                    modifier = Modifier.testTag("player_skip_back_15")
                                )

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(70.dp)
                                        .clip(CircleShape)
                                        .background(primaryGold)
                                        .clickable(onClick = onTogglePlayPause)
                                        .testTag("player_play_pause")
                                ) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }

                                Skip15Button(
                                    isForward = true,
                                    onClick = onSkipForward15,
                                    modifier = Modifier.testTag("player_skip_forward_15")
                                )

                                IconButton(
                                    onClick = onSkipNext,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("player_skip_next")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next",
                                        tint = onBgColor,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                IconButton(onClick = onCycleRepeat) {
                                    val repeatIcon = if (playback.repeatMode == Player.REPEAT_MODE_ONE) {
                                        Icons.Filled.RepeatOne
                                    } else {
                                        Icons.Filled.Repeat
                                    }
                                    Icon(
                                        imageVector = repeatIcon,
                                        contentDescription = "Repeat",
                                        tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) primaryGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 4. Lower Section: Elevated Action Dock + Interactive Up Next Card
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max)
                                        .padding(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    // 1. Download
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(onClick = onToggleDownload)
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                            .testTag("player_download_button")
                                    ) {
                                        when (track.downloadState) {
                                            DownloadState.DOWNLOADING -> {
                                                CircularProgressIndicator(
                                                    progress = { track.downloadProgress / 100f },
                                                    color = primaryGold,
                                                    trackColor = primaryGold.copy(alpha = 0.22f),
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            DownloadState.DOWNLOADED -> {
                                                Icon(
                                                    imageVector = Icons.Rounded.CloudDone,
                                                    contentDescription = strings.downloadedLabel,
                                                    tint = primaryGold,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            else -> {
                                                Icon(
                                                    imageVector = Icons.Rounded.CloudDownload,
                                                    contentDescription = strings.downloadLabel,
                                                    tint = onBgColor,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (track.downloadState == DownloadState.DOWNLOADED) {
                                                strings.downloadedLabel
                                            } else {
                                                strings.downloadLabel
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                            color = if (track.downloadState == DownloadState.DOWNLOADED) {
                                                primaryGold
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // 2. Speed
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(onClick = onCycleSpeed)
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                            .testTag("player_speed_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Speed,
                                                contentDescription = strings.speedLabel,
                                                tint = if (playback.playbackSpeed != 1.0f) primaryGold else onBgColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "${playback.playbackSpeed}x",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (playback.playbackSpeed != 1.0f) primaryGold else onBgColor
                                            )
                                        }
                                        Text(
                                            text = strings.speedLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // 3. Sleep Timer
                                    val hasTimer = playback.sleepTimerRemainingMs != null || playback.sleepTimerEndOfTrack
                                    val timerSubLabel = when {
                                        playback.sleepTimerEndOfTrack -> strings.sleepTimerEndOfTrack
                                        playback.sleepTimerRemainingMs != null -> formatDuration(playback.sleepTimerRemainingMs!!)
                                        else -> strings.sleepTimerLabel
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showSleepTimerDialog = true }
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                            .testTag("player_sleep_timer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = strings.sleepTimerLabel,
                                            tint = if (hasTimer) primaryGold else onBgColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = timerSubLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                            color = if (hasTimer) primaryGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // 4. Add to Playlist
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(onClick = onAddToPlaylist)
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                            .testTag("player_add_playlist_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlaylistAdd,
                                            contentDescription = strings.addToPlaylist,
                                            tint = onBgColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = strings.addToPlaylist,
                                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Up Next / Playback Queue Preview Card
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.66f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { showQueue = true }
                                    .testTag("now_playing_up_next_card")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    if (nextTrack != null) {
                                        CoverArtwork(
                                            coverUri = nextTrack.coverUri,
                                            contentDescription = nextTrack.title,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.size(42.dp)
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(primaryGold.copy(alpha = 0.14f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.QueueMusic,
                                                contentDescription = strings.upNextQueue,
                                                tint = primaryGold,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                        Text(
                                            text = if (upcomingCount > 0) {
                                                "${strings.upNextQueue.uppercase()} • $upcomingCount"
                                            } else {
                                                strings.upNextQueue.uppercase()
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = primaryGold,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = nextTrack?.title ?: strings.recommendedForYou,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = onBgColor,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = strings.upNextQueue,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showSleepTimerDialog) {
                AlertDialog(
                    onDismissRequest = { showSleepTimerDialog = false },
                    title = { Text(strings.sleepTimerLabel) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 45, 60).forEach { mins ->
                                OutlinedButton(
                                    onClick = {
                                        onSetSleepTimerMinutes(mins)
                                        showSleepTimerDialog = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.sleepTimerMinutes(mins))
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onSetSleepTimerEndOfTrack()
                                    showSleepTimerDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.sleepTimerEndOfTrack)
                            }
                            if (playback.sleepTimerRemainingMs != null || playback.sleepTimerEndOfTrack) {
                                TextButton(
                                    onClick = {
                                        onCancelSleepTimer()
                                        showSleepTimerDialog = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.sleepTimerOff, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showSleepTimerDialog = false }) {
                            Text(strings.cancel)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SlimSeekBarSection(
    playbackFlow: StateFlow<PlaybackUiState>,
    fallbackDurationMs: Long,
    onSeekTo: (Long) -> Unit
) {
    val playback by playbackFlow.collectAsStateWithLifecycle()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val durationMs = playback.durationMs.takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1L)
    val fraction = if (isDragging) {
        dragFraction
    } else {
        (playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    val primaryGold = MaterialTheme.colorScheme.primary
    val inactiveTrack = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val thumbGlow = primaryGold.copy(alpha = 0.28f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeekTo((f * durationMs).toLong())
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            isDragging = true
                            dragFraction = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeekTo((dragFraction * durationMs).toLong())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false }
                    )
                }
                .testTag("player_slim_seekbar")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
            ) {
                val trackHeight = 3.2.dp.toPx()
                val topY = (size.height - trackHeight) / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                // Inactive track
                drawRoundRect(
                    color = inactiveTrack,
                    topLeft = Offset(0f, topY),
                    size = Size(size.width, trackHeight),
                    cornerRadius = corner
                )
                // Active fill
                val activeW = (size.width * fraction).coerceIn(0f, size.width)
                drawRoundRect(
                    color = primaryGold,
                    topLeft = Offset(0f, topY),
                    size = Size(activeW, trackHeight),
                    cornerRadius = corner
                )
                // Sleek golden thumb
                val thumbCenter = Offset(activeW, size.height / 2f)
                if (isDragging) {
                    drawCircle(
                        color = thumbGlow,
                        radius = 12.dp.toPx(),
                        center = thumbCenter
                    )
                }
                drawCircle(
                    color = primaryGold,
                    radius = if (isDragging) 7.dp.toPx() else 5.5.dp.toPx(),
                    center = thumbCenter
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            val displayedPos = if (isDragging) {
                (dragFraction * durationMs).toLong()
            } else {
                playback.positionMs
            }
            Text(
                text = formatDuration(displayedPos),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatDuration(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Skip15Button(
    isForward: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labelText = if (isForward) "+15s" else "-15s"
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .semantics(mergeDescendants = true) { contentDescription = labelText }
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Skip15Icon(
            isForward = isForward,
            tint = MaterialTheme.colorScheme.onBackground,
            size = 26.dp
        )
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun QueueView(
    queueIds: List<String>,
    currentIndex: Int,
    allTracks: List<AudioTrackEntity>,
    tracksById: Map<String, AudioTrackEntity>,
    strings: AppStrings,
    onClose: () -> Unit,
    onJump: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onAddRecommended: (AudioTrackEntity) -> Unit
) {
    val recommendedKirtans = remember(allTracks) {
        allTracks.filter { it.audioType == AudioType.KIRTAN }.take(10)
    }
    val recommendedKathas = remember(allTracks) {
        allTracks.filter { it.audioType == AudioType.LECTURE }.take(10)
    }

    val occurrenceKeys = remember(queueIds) {
        val seenCounts = HashMap<String, Int>(queueIds.size)
        queueIds.map { trackId ->
            val occ = seenCounts.getOrDefault(trackId, 0)
            seenCounts[trackId] = occ + 1
            "q_${trackId}_$occ"
        }
    }
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 74.dp.toPx() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("player_queue_sheet")
    ) {
        // Prominent, visible Top Bar respecting insets & never clipped
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("queue_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close queue",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = strings.upNextQueue,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )
                TextButton(
                    onClick = onClearUpcoming,
                    modifier = Modifier.testTag("queue_clear_button")
                ) {
                    Text(
                        text = strings.clearQueue,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(
                items = queueIds,
                key = { index, id -> occurrenceKeys.getOrElse(index) { "q_${index}_$id" } },
                contentType = { _, _ -> "queue_item" }
            ) { index, id ->
                val item = tracksById[id]
                if (item != null) {
                    val itemKey = occurrenceKeys.getOrElse(index) { "q_${index}_$id" }
                    val isCurrent = index == currentIndex
                    val isDragging = draggingKey == itemKey
                    val latestIndex by rememberUpdatedState(index)
                    val latestQueueSize by rememberUpdatedState(queueIds.size)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isDragging -> MaterialTheme.colorScheme.surfaceContainerHigh
                            isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        shadowElevation = if (isDragging) 8.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .offset { IntOffset(0, if (isDragging) dragOffsetY.roundToInt() else 0) }
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onJump(index) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Reorder",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(28.dp)
                                    .pointerInput(itemKey) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingKey = itemKey
                                                dragOffsetY = 0f
                                            },
                                            onDragEnd = {
                                                draggingKey = null
                                                dragOffsetY = 0f
                                            },
                                            onDragCancel = {
                                                draggingKey = null
                                                dragOffsetY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetY += dragAmount.y
                                                val idx = latestIndex
                                                val size = latestQueueSize
                                                if (dragOffsetY > rowHeightPx * 0.65f && idx < size - 1) {
                                                    onMove(idx, idx + 1)
                                                    dragOffsetY -= rowHeightPx
                                                } else if (dragOffsetY < -rowHeightPx * 0.65f && idx > 0) {
                                                    onMove(idx, idx - 1)
                                                    dragOffsetY += rowHeightPx
                                                }
                                            }
                                        )
                                    }
                                    .padding(end = 6.dp)
                            )

                            CoverArtwork(
                                coverUri = item.coverUri,
                                contentDescription = item.title,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.collectionName.ifBlank { item.artist },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Playing",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                IconButton(onClick = { onRemove(index) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove from queue",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recommended for You Section
            if (recommendedKirtans.isNotEmpty() || recommendedKathas.isNotEmpty()) {
                item(key = "recommended_header", contentType = "header") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = strings.recommendedForYou,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("recommended_for_you_header")
                        )
                    }
                }
            }

            if (recommendedKirtans.isNotEmpty()) {
                item(key = "recommended_kirtans_section", contentType = "recommended_carousel") {
                    RecommendedSectionCarousel(
                        title = strings.recommendedKirtans,
                        tracks = recommendedKirtans,
                        strings = strings,
                        onAdd = onAddRecommended
                    )
                }
            }

            if (recommendedKathas.isNotEmpty()) {
                item(key = "recommended_kathas_section", contentType = "recommended_carousel") {
                    RecommendedSectionCarousel(
                        title = strings.recommendedKathas,
                        tracks = recommendedKathas,
                        strings = strings,
                        onAdd = onAddRecommended
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedSectionCarousel(
    title: String,
    tracks: List<AudioTrackEntity>,
    strings: AppStrings,
    onAdd: (AudioTrackEntity) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = tracks,
                key = { "rec_${it.id}" },
                contentType = { "rec_card" }
            ) { track ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.width(186.dp)
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        CoverArtwork(
                            coverUri = track.coverUri,
                            contentDescription = track.title,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = true,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = track.collectionName.ifBlank { track.yearLabel.ifBlank { track.artist } },
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = true,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAdd(track) }
                                .testTag("rec_add_queue_${track.id}")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.addToQueue,
                                    style = MaterialTheme.typography.labelMedium.copy(lineHeight = 15.sp),
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
