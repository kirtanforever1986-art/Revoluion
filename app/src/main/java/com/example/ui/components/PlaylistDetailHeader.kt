package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AudioTrackEntity
import com.example.data.repository.RevolutionRepository
import com.example.ui.i18n.AppStrings

@Composable
fun PlaylistDetailHeader(
    title: String,
    description: String,
    coverUri: String,
    tracks: List<AudioTrackEntity>,
    isFavorite: Boolean,
    isSavedInLibrary: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSavePlaylist: () -> Unit,
    onDownloadPlaylist: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    badgeLabel: String? = null,
    extraTopActions: (@Composable RowScope.() -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val downloadSummary = remember(tracks) {
        RevolutionRepository.summarizePlaylistDownloads(tracks)
    }

    val favScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.14f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "playlist_fav_scale"
    )

    val playInteraction = remember { MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "play_btn_scale"
    )

    val shuffleInteraction = remember { MutableInteractionSource() }
    val isShufflePressed by shuffleInteraction.collectIsPressedAsState()
    val shuffleScale by animateFloatAsState(
        targetValue = if (isShufflePressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shuffle_btn_scale"
    )

    val primaryGlow = MaterialTheme.colorScheme.primary
    val bgTop = MaterialTheme.colorScheme.surfaceContainerHigh
    val bgBottom = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.16f),
                        bgTop.copy(alpha = 0.45f),
                        bgBottom
                    )
                )
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Top bar: Back on left, Favourite ♥ + ••• (+ owner actions) on right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("playlist_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    extraTopActions?.invoke(this)

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("playlist_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                            contentDescription = strings.favourites,
                            tint = if (isFavorite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = favScale
                                    scaleY = favScale
                                }
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("playlist_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Options",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            offset = DpOffset(x = (-8).dp, y = 4.dp),
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.testTag("playlist_more_menu")
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isSavedInLibrary) strings.savedInLibrary else strings.savePlaylist,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSavedInLibrary) {
                                            Icons.Rounded.BookmarkAdded
                                        } else {
                                            Icons.Rounded.BookmarkAdd
                                        },
                                        contentDescription = null,
                                        tint = if (isSavedInLibrary) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSavePlaylist()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (downloadSummary.isAllDownloaded) {
                                            strings.playlistAllDownloadedStatus
                                        } else {
                                            strings.downloadPlaylist
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (downloadSummary.isAllDownloaded) {
                                            Icons.Filled.CloudDone
                                        } else {
                                            Icons.Outlined.CloudDownload
                                        },
                                        contentDescription = null,
                                        tint = if (downloadSummary.isAllDownloaded) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDownloadPlaylist()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Hero High-Res Square Cover Art with Ambient Glow & Elevated Shadow
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                val artSize = (maxWidth * 0.68f).coerceIn(214.dp, 288.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(artSize + 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        primaryGlow.copy(alpha = 0.24f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = 1.dp,
                            color = primaryGlow.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .size(artSize)
                            .aspectRatio(1f)
                            .shadow(
                                elevation = 22.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = primaryGlow.copy(alpha = 0.35f),
                                spotColor = Color.Black.copy(alpha = 0.65f)
                            )
                    ) {
                        CoverArtwork(
                            coverUri = coverUri,
                            contentDescription = title,
                            shape = RoundedCornerShape(24.dp),
                            contentScale = ContentScale.Fit,
                            originalSize = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("playlist_hero_artwork")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Optional Kind Pill + Track Count
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!badgeLabel.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = primaryGlow.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "${tracks.size} ${strings.episodesLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Prominent Title
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 32.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                softWrap = true,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )

            // Readable Description
            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    softWrap = true,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
            }

            // Live Offline Download Progress / Status Indicator
            if (downloadSummary.totalCount > 0 &&
                (downloadSummary.isAnyDownloading ||
                    downloadSummary.downloadedCount > 0 ||
                    downloadSummary.failedCount > 0)
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        downloadSummary.failedCount > 0 && !downloadSummary.isAnyDownloading ->
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        downloadSummary.isAllDownloaded ->
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (downloadSummary.failedCount > 0 && !downloadSummary.isAnyDownloading) {
                                Modifier.clickable(onClick = onDownloadPlaylist)
                            } else {
                                Modifier
                            }
                        )
                        .testTag("playlist_download_status")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val statusIcon = when {
                                downloadSummary.isAnyDownloading -> Icons.Outlined.CloudDownload
                                downloadSummary.failedCount > 0 -> Icons.Rounded.ErrorOutline
                                else -> Icons.Filled.CloudDone
                            }
                            val statusTint = when {
                                downloadSummary.failedCount > 0 && !downloadSummary.isAnyDownloading ->
                                    MaterialTheme.colorScheme.error
                                downloadSummary.isAllDownloaded || downloadSummary.isAnyDownloading ->
                                    MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusTint,
                                modifier = Modifier.size(18.dp)
                            )
                            val statusText = when {
                                downloadSummary.isAnyDownloading ->
                                    strings.playlistDownloadingProgress(
                                        downloadSummary.downloadedCount,
                                        downloadSummary.totalCount
                                    )
                                downloadSummary.failedCount > 0 ->
                                    strings.playlistDownloadFailedHint(downloadSummary.failedCount)
                                downloadSummary.isAllDownloaded ->
                                    strings.playlistAllDownloadedStatus
                                else ->
                                    strings.playlistDownloadedCount(
                                        downloadSummary.downloadedCount,
                                        downloadSummary.totalCount
                                    )
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelLarge,
                                color = statusTint,
                                softWrap = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (downloadSummary.isAnyDownloading) {
                            LinearProgressIndicator(
                                progress = { downloadSummary.averageProgressPercent / 100f },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Play & Shuffle Primary Action Buttons with Spring Press Animation
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
            ) {
                Button(
                    onClick = onPlayAll,
                    enabled = tracks.isNotEmpty(),
                    interactionSource = playInteraction,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 1.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 50.dp)
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .testTag("playlist_play_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.playNow,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                OutlinedButton(
                    onClick = onShuffleAll,
                    enabled = tracks.isNotEmpty(),
                    interactionSource = shuffleInteraction,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = 1.25.dp,
                        color = if (tracks.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.52f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        }
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 50.dp)
                        .graphicsLayer {
                            scaleX = shuffleScale
                            scaleY = shuffleScale
                        }
                        .testTag("playlist_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = null,
                        tint = if (tracks.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.shuffleLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            if (secondaryAction != null) {
                Spacer(modifier = Modifier.height(10.dp))
                secondaryAction()
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
