package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.ui.RevolutionUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.PlaylistDetailHeader
import com.example.ui.components.TrackRow
import com.example.ui.i18n.AppStrings

private enum class CatalogSegment {
    CATEGORIES,
    PLAYLISTS,
    COLLECTIONS,
    EPISODES
}

@Composable
fun LibraryCatalogScreen(
    audioType: AudioType,
    uiState: RevolutionUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    strings: AppStrings,
    selectedCategory: CategoryEntity?,
    onSelectCategory: (CategoryEntity?) -> Unit,
    onPlayTrack: (AudioTrackEntity, List<AudioTrackEntity>) -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onToggleFavoriteCategory: (CategoryEntity) -> Unit,
    onSaveCategoryAsPlaylist: (CategoryEntity, List<AudioTrackEntity>) -> Unit,
    onDownloadPlaylistTracks: (List<AudioTrackEntity>) -> Unit,
    onAdminAddCategory: (AudioType, CategoryKind) -> Unit,
    onAdminUploadAudio: (AudioType) -> Unit,
    onAdminRenameCategory: (CategoryEntity) -> Unit,
    onAdminChangeCategoryCover: (CategoryEntity) -> Unit,
    onAdminDeleteCategory: (CategoryEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdmin = uiState.preferences.isAdminUnlocked
    var activeSegment by remember(audioType) { mutableStateOf(CatalogSegment.CATEGORIES) }

    val typeCategories = remember(uiState.categories, audioType) {
        uiState.categories.filter { it.audioType == audioType }
    }
    val typeTracks = remember(uiState.allTracks, audioType) {
        uiState.allTracks.filter { it.audioType == audioType }
    }
    val categoryTrackCounts = remember(typeCategories, typeTracks) {
        typeCategories.associate { cat ->
            cat.id to typeTracks.count {
                it.categoryId == cat.id || it.collectionName.equals(cat.name, ignoreCase = true)
            }
        }
    }

    // Subscreen: Category/Collection/Admin Playlist Detail
    if (selectedCategory != null) {
        BackHandler { onSelectCategory(null) }
        val categoryTracks = remember(typeTracks, selectedCategory) {
            typeTracks.filter {
                it.categoryId == selectedCategory.id ||
                    it.collectionName.equals(selectedCategory.name, ignoreCase = true)
            }
        }
        val kindLabel = when (selectedCategory.kind) {
            CategoryKind.PLAYLIST -> strings.playlistKindLabel
            CategoryKind.COLLECTION -> strings.collectionKindLabel
            CategoryKind.CATEGORY -> strings.categoryKindLabel
        }
        CollectionDetailView(
            title = selectedCategory.name,
            description = selectedCategory.description,
            coverUri = selectedCategory.coverUri,
            badgeLabel = kindLabel,
            tracks = categoryTracks,
            isFavorite = selectedCategory.id in uiState.favoriteCategoryIds,
            isSavedInLibrary = selectedCategory.id in uiState.savedSourceCategoryIds,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            isAdmin = isAdmin,
            strings = strings,
            onBack = { onSelectCategory(null) },
            onToggleFavoriteCollection = { onToggleFavoriteCategory(selectedCategory) },
            onSavePlaylist = { onSaveCategoryAsPlaylist(selectedCategory, categoryTracks) },
            onDownloadPlaylist = { onDownloadPlaylistTracks(categoryTracks) },
            onPlayTrack = { track -> onPlayTrack(track, categoryTracks) },
            onPlayAll = {
                if (categoryTracks.isNotEmpty()) onPlayTrack(categoryTracks.first(), categoryTracks)
            },
            onShuffleAll = {
                if (categoryTracks.isNotEmpty()) {
                    val shuffled = categoryTracks.shuffled()
                    onPlayTrack(shuffled.first(), shuffled)
                }
            },
            onToggleFavorite = onToggleFavorite,
            onToggleDownload = onToggleDownload,
            onMarkPlayed = onMarkPlayed,
            onShare = onShare,
            onRenameTrack = onRenameTrack,
            onChangeTrackCover = onChangeTrackCover,
            onDeleteTrack = onDeleteTrack,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag(if (audioType == AudioType.KIRTAN) "kirtans_screen" else "lectures_screen")
    ) {
        // Header
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = if (audioType == AudioType.KIRTAN) strings.navKirtans else strings.navLectures,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (isAdmin) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                ) {
                    OutlinedButton(
                        onClick = {
                            val kind = when (activeSegment) {
                                CatalogSegment.COLLECTIONS -> CategoryKind.COLLECTION
                                CatalogSegment.PLAYLISTS -> CategoryKind.PLAYLIST
                                else -> CategoryKind.CATEGORY
                            }
                            onAdminAddCategory(audioType, kind)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.addCategory,
                            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Button(
                        onClick = { onAdminUploadAudio(audioType) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.uploadAudio,
                            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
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

        // Segment Filter Bar
        val segments = remember(strings) {
            listOf(
                CatalogSegment.CATEGORIES to strings.categoriesTab,
                CatalogSegment.PLAYLISTS to strings.playlistsTab,
                CatalogSegment.COLLECTIONS to strings.collectionsTab,
                CatalogSegment.EPISODES to strings.episodesTab
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            items(segments, key = { it.first.name }) { (segment, label) ->
                FilterChip(
                    selected = activeSegment == segment,
                    onClick = { activeSegment = segment },
                    label = { Text(label) }
                )
            }
        }

        when (activeSegment) {
            CatalogSegment.CATEGORIES, CatalogSegment.COLLECTIONS -> {
                val filteredCats = remember(typeCategories, activeSegment) {
                    if (activeSegment == CatalogSegment.COLLECTIONS) {
                        typeCategories.filter { it.kind == CategoryKind.COLLECTION || it.kind == CategoryKind.CATEGORY }
                    } else {
                        typeCategories
                    }
                }
                if (filteredCats.isEmpty()) {
                    EmptyCatalogMessage(strings.noTracksHere)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 164.dp),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 6.dp,
                            bottom = 148.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = filteredCats,
                            key = { it.id },
                            contentType = { "category_card" }
                        ) { cat ->
                            val count = categoryTrackCounts[cat.id] ?: 0
                            CategoryGridCard(
                                category = cat,
                                episodeCount = count,
                                episodesLabel = strings.episodesLabel,
                                isFavorite = cat.id in uiState.favoriteCategoryIds,
                                isAdmin = isAdmin,
                                strings = strings,
                                onClick = { onSelectCategory(cat) },
                                onRename = { onAdminRenameCategory(cat) },
                                onChangeCover = { onAdminChangeCategoryCover(cat) },
                                onDelete = { onAdminDeleteCategory(cat) }
                            )
                        }
                    }
                }
            }

            // Strictly admin-curated playlists here; personal user playlists live exclusively in More -> Library -> Your Playlists
            CatalogSegment.PLAYLISTS -> {
                val officialPlaylists = remember(typeCategories) {
                    typeCategories.filter { it.kind == CategoryKind.PLAYLIST }
                }
                if (officialPlaylists.isEmpty()) {
                    EmptyCatalogMessage(strings.noTracksHere)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 148.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = officialPlaylists,
                            key = { "op_${it.id}" },
                            contentType = { "official_playlist_tile" }
                        ) { cat ->
                            PlaylistListTile(
                                name = cat.name,
                                subtitle = cat.description.ifBlank { strings.playlistsTab },
                                coverUri = cat.coverUri,
                                isFavorite = cat.id in uiState.favoriteCategoryIds,
                                isAdmin = isAdmin,
                                onClick = { onSelectCategory(cat) },
                                onRename = { onAdminRenameCategory(cat) },
                                onDelete = { onAdminDeleteCategory(cat) }
                            )
                        }
                    }
                }
            }

            CatalogSegment.EPISODES -> {
                if (typeTracks.isEmpty()) {
                    EmptyCatalogMessage(strings.noTracksHere)
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 148.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = typeTracks,
                            key = { it.id },
                            contentType = { "track_row" }
                        ) { track ->
                            TrackRow(
                                track = track,
                                isCurrent = currentTrackId == track.id,
                                isPlaying = isPlaying,
                                isAdminUnlocked = isAdmin,
                                strings = strings,
                                onPlay = { onPlayTrack(track, typeTracks) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onToggleDownload = { onToggleDownload(track) },
                                onMarkPlayed = { onMarkPlayed(track) },
                                onShare = { onShare(track) },
                                onAdminRename = { onRenameTrack(track) },
                                onAdminChangeCover = { onChangeTrackCover(track) },
                                onAdminDelete = { onDeleteTrack(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGridCard(
    category: CategoryEntity,
    episodeCount: Int,
    episodesLabel: String,
    isFavorite: Boolean,
    isAdmin: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onChangeCover: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box {
                CoverArtwork(
                    coverUri = category.coverUri,
                    contentDescription = category.name,
                    shape = RoundedCornerShape(12.dp),
                    showAdminEditOverlay = isAdmin,
                    onAdminEditClick = onChangeCover,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                )
                if (isFavorite) {
                    Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.80f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = strings.favourites,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = true,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (category.description.isNotBlank()) {
                        Text(
                            text = category.description,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = true,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$episodeCount $episodesLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        softWrap = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isAdmin) {
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Admin menu",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(strings.rename) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                onClick = {
                                    menuOpen = false
                                    onRename()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.changeCover) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                onClick = {
                                    menuOpen = false
                                    onChangeCover()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistListTile(
    name: String,
    subtitle: String,
    coverUri: String,
    isFavorite: Boolean,
    isAdmin: Boolean,
    onClick: () -> Unit,
    onRename: (() -> Unit)?,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            CoverArtwork(
                coverUri = coverUri,
                contentDescription = name,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(62.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(18.dp)
                )
            }
            if (isAdmin) {
                onRename?.let {
                    IconButton(onClick = it) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun CollectionDetailView(
    title: String,
    description: String,
    coverUri: String,
    badgeLabel: String?,
    tracks: List<AudioTrackEntity>,
    isFavorite: Boolean,
    isSavedInLibrary: Boolean,
    currentTrackId: String?,
    isPlaying: Boolean,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onToggleFavoriteCollection: () -> Unit,
    onSavePlaylist: () -> Unit,
    onDownloadPlaylist: () -> Unit,
    onPlayTrack: (AudioTrackEntity) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 148.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("collection_detail_screen")
    ) {
        item(key = "detail_header", contentType = "header") {
            PlaylistDetailHeader(
                title = title,
                description = description,
                coverUri = coverUri,
                badgeLabel = badgeLabel,
                tracks = tracks,
                isFavorite = isFavorite,
                isSavedInLibrary = isSavedInLibrary,
                strings = strings,
                onBack = onBack,
                onToggleFavorite = onToggleFavoriteCollection,
                onSavePlaylist = onSavePlaylist,
                onDownloadPlaylist = onDownloadPlaylist,
                onPlayAll = onPlayAll,
                onShuffleAll = onShuffleAll
            )
        }

        if (tracks.isEmpty()) {
            item(key = "detail_empty", contentType = "empty") {
                EmptyCatalogMessage(strings.noTracksHere)
            }
        } else {
            item(key = "detail_divider", contentType = "divider") {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
            items(
                items = tracks,
                key = { it.id },
                contentType = { "track_row" }
            ) { track ->
                TrackRow(
                    track = track,
                    isCurrent = currentTrackId == track.id,
                    isPlaying = isPlaying,
                    isAdminUnlocked = isAdmin,
                    strings = strings,
                    onPlay = { onPlayTrack(track) },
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
fun EmptyCatalogMessage(message: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(36.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
