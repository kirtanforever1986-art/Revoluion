package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.ui.RevolutionUiState
import com.example.ui.components.TrackRow
import com.example.ui.i18n.AppStrings

private enum class SearchTypeFilter {
    ALL,
    KIRTAN,
    LECTURE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    uiState: RevolutionUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    strings: AppStrings,
    onPlayTrack: (AudioTrackEntity, List<AudioTrackEntity>) -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(SearchTypeFilter.ALL) }
    val isAdmin = uiState.preferences.isAdminUnlocked

    val results = remember(uiState.allTracks, query, filter) {
        val trimmed = query.trim()
        uiState.allTracks.filter { track ->
            val matchesType = when (filter) {
                SearchTypeFilter.ALL -> true
                SearchTypeFilter.KIRTAN -> track.audioType == AudioType.KIRTAN
                SearchTypeFilter.LECTURE -> track.audioType == AudioType.LECTURE
            }
            val matchesQuery = trimmed.isEmpty() ||
                track.title.contains(trimmed, ignoreCase = true) ||
                track.collectionName.contains(trimmed, ignoreCase = true) ||
                track.yearLabel.contains(trimmed, ignoreCase = true)
            matchesType && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 18.dp)
            .testTag("search_screen")
    ) {
        Text(
            text = strings.navSearch,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.searchHint) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("search_input")
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            FilterChip(
                selected = filter == SearchTypeFilter.ALL,
                onClick = { filter = SearchTypeFilter.ALL },
                label = { Text(strings.filterAll) }
            )
            FilterChip(
                selected = filter == SearchTypeFilter.KIRTAN,
                onClick = { filter = SearchTypeFilter.KIRTAN },
                label = { Text(strings.filterKirtans) }
            )
            FilterChip(
                selected = filter == SearchTypeFilter.LECTURE,
                onClick = { filter = SearchTypeFilter.LECTURE },
                label = { Text(strings.filterLectures) }
            )
        }

        Text(
            text = strings.resultsCount(results.size),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )

        if (results.isEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            ) {
                Text(
                    text = strings.searchEmptyTitle,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.searchEmptySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = results,
                    key = { it.id },
                    contentType = { "track_row" }
                ) { track ->
                    TrackRow(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying,
                        isAdminUnlocked = isAdmin,
                        strings = strings,
                        onPlay = { onPlayTrack(track, results) },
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
