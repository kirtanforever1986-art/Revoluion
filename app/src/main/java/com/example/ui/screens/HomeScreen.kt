package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.CategoryEntity
import com.example.data.local.HomeSectionEntity
import com.example.ui.RevolutionUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.TrackRow
import com.example.ui.i18n.AppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: RevolutionUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    strings: AppStrings,
    onPlayTrack: (AudioTrackEntity, List<AudioTrackEntity>) -> Unit,
    onRandomKirtan: () -> Unit,
    onRandomLecture: () -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onOpenCategory: (CategoryEntity) -> Unit,
    onEditSection: (HomeSectionEntity) -> Unit,
    onEditSectionCover: (HomeSectionEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onOpenAdminStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdmin = uiState.preferences.isAdminUnlocked
    val sectionsByKey = remember(uiState.homeSections) {
        uiState.homeSections.associateBy { it.sectionKey }
    }
    val mastheadSec = sectionsByKey["masthead"]
    val featuredSec = sectionsByKey["featured"]
    val recentPlayedSec = sectionsByKey["recently_played"]
    val recentAddedSec = sectionsByKey["recently_added"]
    val collectionsSec = sectionsByKey["collections"]
    val listState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .testTag("home_pull_to_refresh_indicator")
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Hero Editorial Masthead
            item(key = "home_masthead", contentType = "masthead") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                CoverArtwork(
                                    coverUri = mastheadSec?.coverUri ?: "drawable://app_icon_portrait",
                                    contentDescription = strings.splashName,
                                    shape = RectangleShape,
                                    contentScale = ContentScale.Fit,
                                    transparentBackground = true,
                                    showAdminEditOverlay = false,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .then(
                                            if (isAdmin && mastheadSec != null) {
                                                Modifier.clickable { onEditSectionCover(mastheadSec) }
                                            } else Modifier
                                        )
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = mastheadSec?.title ?: strings.appTitle,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        softWrap = true,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = mastheadSec?.subtitle?.ifBlank { strings.homeGreeting }
                                            ?: strings.homeGreeting,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        softWrap = true,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isAdmin && mastheadSec != null) {
                                    IconButton(onClick = { onEditSection(mastheadSec) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.editSection,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (isAdmin) 0.18f else 0.08f
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable(onClick = onOpenAdminStudio)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AdminPanelSettings,
                                            contentDescription = strings.adminStudio,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        if (isAdmin) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "ADMIN",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Random Kirtan & Random Katha equally highlighted pills
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            Button(
                                onClick = onRandomKirtan,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .fillMaxHeight()
                                    .testTag("random_kirtan_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.randomKirtan,
                                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp),
                                    textAlign = TextAlign.Center,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            Button(
                                onClick = onRandomLecture,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .fillMaxHeight()
                                    .testTag("random_lecture_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.randomLecture,
                                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp),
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

            // Featured Section
            if (uiState.featuredTracks.isNotEmpty()) {
                item(key = "home_featured", contentType = "carousel") {
                    EditableSectionHeader(
                        title = featuredSec?.title ?: strings.featuredDefaultTitle,
                        subtitle = featuredSec?.subtitle.orEmpty(),
                        coverUri = featuredSec?.coverUri,
                        isAdmin = isAdmin,
                        onEdit = { featuredSec?.let(onEditSection) },
                        onEditCover = { featuredSec?.let(onEditSectionCover) }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = uiState.featuredTracks,
                            key = { it.id },
                            contentType = { "featured_card" }
                        ) { track ->
                            FeaturedCard(
                                track = track,
                                typeLabel = if (track.audioType == AudioType.KIRTAN) strings.kirtanSingular else strings.lectureSingular,
                                isCurrent = currentTrackId == track.id,
                                isAdmin = isAdmin,
                                onPlay = { onPlayTrack(track, uiState.featuredTracks) },
                                onEditCover = { onChangeTrackCover(track) }
                            )
                        }
                    }
                }
            }

            // Recently Played Section
            if (uiState.recentlyPlayed.isNotEmpty()) {
                item(key = "home_recently_played", contentType = "carousel") {
                    EditableSectionHeader(
                        title = recentPlayedSec?.title ?: strings.recentlyPlayedDefaultTitle,
                        subtitle = recentPlayedSec?.subtitle.orEmpty(),
                        coverUri = recentPlayedSec?.coverUri,
                        isAdmin = isAdmin,
                        onEdit = { recentPlayedSec?.let(onEditSection) },
                        onEditCover = { recentPlayedSec?.let(onEditSectionCover) }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = uiState.recentlyPlayed,
                            key = { "rp_${it.id}" },
                            contentType = { "shelf_card" }
                        ) { track ->
                            SquareShelfCard(
                                title = track.title,
                                subtitle = track.collectionName.ifBlank { track.artist },
                                coverUri = track.coverUri,
                                isAdmin = isAdmin,
                                onClick = { onPlayTrack(track, uiState.recentlyPlayed) },
                                onEditCover = { onChangeTrackCover(track) }
                            )
                        }
                    }
                }
            }

            // Sacred Collections Carousel
            if (uiState.categories.isNotEmpty()) {
                item(key = "home_collections", contentType = "carousel") {
                    EditableSectionHeader(
                        title = collectionsSec?.title ?: strings.collectionsDefaultTitle,
                        subtitle = collectionsSec?.subtitle.orEmpty(),
                        coverUri = collectionsSec?.coverUri,
                        isAdmin = isAdmin,
                        onEdit = { collectionsSec?.let(onEditSection) },
                        onEditCover = { collectionsSec?.let(onEditSectionCover) }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = uiState.categories,
                            key = { "hc_${it.id}" },
                            contentType = { "collection_card" }
                        ) { cat ->
                            SquareShelfCard(
                                title = cat.name,
                                subtitle = if (cat.audioType == AudioType.KIRTAN) strings.kirtanSingular else strings.lectureSingular,
                                coverUri = cat.coverUri,
                                isAdmin = false,
                                onClick = { onOpenCategory(cat) },
                                onEditCover = {}
                            )
                        }
                    }
                }
            }

            // Recently Added Section
            item(key = "home_recently_added_header", contentType = "header") {
                EditableSectionHeader(
                    title = recentAddedSec?.title ?: strings.recentlyAddedDefaultTitle,
                    subtitle = recentAddedSec?.subtitle.orEmpty(),
                    coverUri = recentAddedSec?.coverUri,
                    isAdmin = isAdmin,
                    onEdit = { recentAddedSec?.let(onEditSection) },
                    onEditCover = { recentAddedSec?.let(onEditSectionCover) }
                )
            }

            items(
                items = uiState.recentlyAdded.take(8),
                key = { "ra_${it.id}" },
                contentType = { "track_row" }
            ) { track ->
                TrackRow(
                    track = track,
                    isCurrent = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isAdminUnlocked = isAdmin,
                    strings = strings,
                    onPlay = { onPlayTrack(track, uiState.recentlyAdded) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onToggleDownload = { onToggleDownload(track) },
                    onMarkPlayed = { onMarkPlayed(track) },
                    onShare = { onShare(track) },
                    onAdminRename = { onRenameTrack(track) },
                    onAdminChangeCover = { onChangeTrackCover(track) },
                    onAdminDelete = { onDeleteTrack(track) },
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
    }
}

@Composable
fun EditableSectionHeader(
    title: String,
    subtitle: String,
    coverUri: String?,
    isAdmin: Boolean,
    onEdit: () -> Unit,
    onEditCover: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (!coverUri.isNullOrBlank()) {
                CoverArtwork(
                    coverUri = coverUri,
                    contentDescription = title,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .size(38.dp)
                        .then(if (isAdmin) Modifier.clickable(onClick = onEditCover) else Modifier)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (isAdmin) {
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit section",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FeaturedCard(
    track: AudioTrackEntity,
    typeLabel: String,
    isCurrent: Boolean,
    isAdmin: Boolean,
    onPlay: () -> Unit,
    onEditCover: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(280.dp)
            .heightIn(min = 228.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
    ) {
        CoverArtwork(
            coverUri = track.coverUri,
            contentDescription = track.title,
            shape = RoundedCornerShape(20.dp),
            showAdminEditOverlay = isAdmin,
            onAdminEditClick = onEditCover,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.42f),
                            Color.Black.copy(alpha = 0.90f)
                        )
                    )
                )
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 108.dp, bottom = 16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = track.collectionName.ifBlank { typeLabel },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 21.sp
                    ),
                    color = Color.White,
                    softWrap = true,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCurrent) MaterialTheme.colorScheme.primary
                        else Color.White.copy(alpha = 0.92f)
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun SquareShelfCard(
    title: String,
    subtitle: String,
    coverUri: String,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onEditCover: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(178.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            CoverArtwork(
                coverUri = coverUri,
                contentDescription = title,
                shape = RoundedCornerShape(13.dp),
                showAdminEditOverlay = isAdmin,
                onAdminEditClick = onEditCover,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp),
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
