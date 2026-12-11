package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.data.local.HomeSectionEntity
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.ui.RevolutionUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.i18n.AppStrings

private enum class AdminConsoleTab {
    AUDIO,
    FEATURED,
    CATEGORIES,
    SECTIONS,
    PHOTOS
}

private sealed interface AdminPhotoTarget {
    data class Track(val id: String) : AdminPhotoTarget
    data class Category(val id: String) : AdminPhotoTarget
    data class Section(val section: HomeSectionEntity) : AdminPhotoTarget
    data class PhotoCat(val id: String) : AdminPhotoTarget
    data class PhotoItem(val id: String) : AdminPhotoTarget
}

@Composable
fun AdminManagementScreen(
    uiState: RevolutionUiState,
    strings: AppStrings,
    onBack: () -> Unit,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onUpdateAdminPin: (String) -> Unit,
    onUpdateSplashTitle: (String) -> Unit,
    onOpenUploadAudio: (AudioType) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onToggleTrackFeatured: (AudioTrackEntity) -> Unit,
    onSetTrackFeatured: (String, Boolean) -> Unit,
    onMoveFeaturedTrack: (String, Int) -> Unit,
    onUpdateTrackCover: (String, Uri) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onOpenAddCategory: (AudioType, CategoryKind) -> Unit,
    onRenameCategory: (CategoryEntity) -> Unit,
    onUpdateCategoryCover: (String, Uri) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onEditSection: (HomeSectionEntity) -> Unit,
    onUpdateSectionCover: (HomeSectionEntity, Uri) -> Unit,
    onEditBiography: () -> Unit,
    onEditAboutUs: () -> Unit,
    onEditPrivacyPolicy: () -> Unit,
    onEditSocialAndSupport: () -> Unit,
    onOpenUploadPhoto: () -> Unit,
    onOpenAddPhotoCategory: () -> Unit,
    onRenamePhotoCategory: (PhotoCategoryEntity) -> Unit,
    onUpdatePhotoCategoryCover: (String, Uri) -> Unit,
    onDeletePhotoCategory: (PhotoCategoryEntity) -> Unit,
    onRenamePhoto: (PhotoItemEntity) -> Unit,
    onUpdatePhotoImage: (String, Uri) -> Unit,
    onDeletePhoto: (PhotoItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val isAdmin = uiState.preferences.isAdminUnlocked
    var activeTab by remember { mutableStateOf(AdminConsoleTab.AUDIO) }
    var pinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var splashTitleInput by remember(uiState.preferences.splashTitle) {
        mutableStateOf(uiState.preferences.splashTitle)
    }
    var pendingCoverTarget by remember { mutableStateOf<AdminPhotoTarget?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingCoverTarget
        pendingCoverTarget = null
        if (uri != null && target != null) {
            when (target) {
                is AdminPhotoTarget.Track -> onUpdateTrackCover(target.id, uri)
                is AdminPhotoTarget.Category -> onUpdateCategoryCover(target.id, uri)
                is AdminPhotoTarget.Section -> onUpdateSectionCover(target.section, uri)
                is AdminPhotoTarget.PhotoCat -> onUpdatePhotoCategoryCover(target.id, uri)
                is AdminPhotoTarget.PhotoItem -> onUpdatePhotoImage(target.id, uri)
            }
        }
    }

    fun launchCoverPicker(target: AdminPhotoTarget) {
        pendingCoverTarget = target
        coverPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_management_screen")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.adminStudio,
                    style = MaterialTheme.typography.headlineLarge
                )
            }
            if (isAdmin) {
                IconButton(onClick = onLockAdmin) {
                    Icon(Icons.Rounded.Lock, contentDescription = strings.lockAdmin)
                }
            }
        }

        if (!isAdmin) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = strings.adminOnlyNotice,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it },
                            label = { Text(strings.enterAdminPin) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_console_pin_input")
                        )
                        Button(
                            onClick = {
                                if (onUnlockAdmin(pinInput)) {
                                    pinInput = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_console_unlock_btn")
                        ) {
                            Text(strings.unlockAdmin)
                        }
                    }
                }
            }
            return
        }

        // Admin Section Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            val tabs = listOf(
                AdminConsoleTab.AUDIO to strings.episodesTab,
                AdminConsoleTab.FEATURED to strings.featuredManagerTab,
                AdminConsoleTab.CATEGORIES to "${strings.categoriesTab} & ${strings.playlistsTab}",
                AdminConsoleTab.SECTIONS to strings.editSection,
                AdminConsoleTab.PHOTOS to strings.photos
            )
            items(tabs) { (tab, label) ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(label) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (activeTab) {
                AdminConsoleTab.AUDIO -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            Button(
                                onClick = { onOpenUploadAudio(AudioType.KIRTAN) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${strings.uploadAudio} (${strings.kirtanSingular})",
                                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                                    textAlign = TextAlign.Center,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenUploadAudio(AudioType.LECTURE) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${strings.uploadAudio} (${strings.lectureSingular})",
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

                    items(uiState.allTracks, key = { "adm_trk_${it.id}" }) { track ->
                        AdminItemCard(
                            title = track.title,
                            subtitle = "${if (track.audioType == AudioType.KIRTAN) strings.kirtanSingular else strings.lectureSingular} • ${track.collectionName}",
                            coverUri = track.coverUri,
                            onRename = { onRenameTrack(track) },
                            onChangeCover = { launchCoverPicker(AdminPhotoTarget.Track(track.id)) },
                            onDelete = { onDeleteTrack(track) },
                            extraAction = {
                                IconButton(onClick = { onToggleTrackFeatured(track) }) {
                                    Icon(
                                        imageVector = if (track.isFeatured) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = strings.featuredToggle,
                                        tint = if (track.isFeatured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                    }
                }

                AdminConsoleTab.FEATURED -> {
                    val featuredList = uiState.featuredTracks
                    val nonFeaturedList = uiState.allTracks.filter { !it.isFeatured }

                    item(key = "feat_active_header") {
                        Text(
                            text = "${strings.featuredDefaultTitle} (${featuredList.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (featuredList.isEmpty()) {
                        item(key = "feat_empty") {
                            EmptyCatalogMessage(strings.noTracksHere)
                        }
                    } else {
                        itemsIndexed(featuredList, key = { _, trk -> "adm_feat_${trk.id}" }) { idx, track ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    CoverArtwork(
                                        coverUri = track.coverUri,
                                        contentDescription = track.title,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (track.audioType == AudioType.KIRTAN) strings.kirtanSingular else strings.lectureSingular,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = { onMoveFeaturedTrack(track.id, -1) }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                    }
                                    IconButton(
                                        enabled = idx < featuredList.lastIndex,
                                        onClick = { onMoveFeaturedTrack(track.id, 1) }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                    }
                                    IconButton(onClick = { launchCoverPicker(AdminPhotoTarget.Track(track.id)) }) {
                                        Icon(Icons.Rounded.Image, contentDescription = strings.changeCover)
                                    }
                                    IconButton(onClick = { onSetTrackFeatured(track.id, false) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = strings.featuredToggle,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (nonFeaturedList.isNotEmpty()) {
                        item(key = "feat_add_header") {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text(
                                text = strings.allTracks,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        items(nonFeaturedList, key = { "adm_nonfeat_${it.id}" }) { track ->
                            AdminItemCard(
                                title = track.title,
                                subtitle = if (track.audioType == AudioType.KIRTAN) strings.kirtanSingular else strings.lectureSingular,
                                coverUri = track.coverUri,
                                onRename = { onRenameTrack(track) },
                                onChangeCover = { launchCoverPicker(AdminPhotoTarget.Track(track.id)) },
                                onDelete = null,
                                extraAction = {
                                    IconButton(onClick = { onSetTrackFeatured(track.id, true) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.StarBorder,
                                            contentDescription = strings.featuredToggle,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                AdminConsoleTab.CATEGORIES -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            Button(
                                onClick = { onOpenAddCategory(AudioType.KIRTAN, CategoryKind.CATEGORY) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${strings.addCategory} (${strings.kirtanSingular})",
                                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                                    textAlign = TextAlign.Center,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenAddCategory(AudioType.LECTURE, CategoryKind.PLAYLIST) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.playlistsTab,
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

                    items(uiState.categories, key = { "adm_cat_${it.id}" }) { cat ->
                        AdminItemCard(
                            title = cat.name,
                            subtitle = "${if (cat.audioType == AudioType.KIRTAN) strings.kirtanSingular else strings.lectureSingular} • ${cat.kind.name}",
                            coverUri = cat.coverUri,
                            onRename = { onRenameCategory(cat) },
                            onChangeCover = { launchCoverPicker(AdminPhotoTarget.Category(cat.id)) },
                            onDelete = { onDeleteCategory(cat) }
                        )
                    }
                }

                AdminConsoleTab.SECTIONS -> {
                    // Biography & Social/Support Quick Admin Editors
                    item(key = "adm_bio_social_row") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            Button(
                                onClick = onEditBiography,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("admin_edit_biography_btn")
                            ) {
                                Icon(Icons.Rounded.Person, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.editBiography,
                                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                                    textAlign = TextAlign.Center,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            OutlinedButton(
                                onClick = onEditSocialAndSupport,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("admin_edit_social_btn")
                            ) {
                                Icon(Icons.Rounded.Link, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.connectWithUs,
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

                    // About Us & Privacy Policy Quick Admin Editors
                    item(key = "adm_about_privacy_row") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            OutlinedButton(
                                onClick = onEditAboutUs,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("admin_edit_about_us_btn")
                            ) {
                                Icon(Icons.Rounded.Info, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.editAboutUs,
                                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                                    textAlign = TextAlign.Center,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            OutlinedButton(
                                onClick = onEditPrivacyPolicy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("admin_edit_privacy_policy_btn")
                            ) {
                                Icon(Icons.Rounded.PrivacyTip, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.editPrivacyPolicy,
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

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                OutlinedTextField(
                                    value = splashTitleInput,
                                    onValueChange = { splashTitleInput = it },
                                    label = { Text(strings.splashNameLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    enabled = splashTitleInput.isNotBlank(),
                                    onClick = { onUpdateSplashTitle(splashTitleInput) }
                                ) {
                                    Text(strings.save)
                                }
                            }
                        }
                    }

                    items(uiState.homeSections, key = { "adm_sec_${it.sectionKey}" }) { sec ->
                        AdminItemCard(
                            title = sec.title,
                            subtitle = sec.subtitle.ifBlank { sec.sectionKey },
                            coverUri = sec.coverUri,
                            onRename = { onEditSection(sec) },
                            onChangeCover = { launchCoverPicker(AdminPhotoTarget.Section(sec)) },
                            onDelete = null
                        )
                    }
                }

                AdminConsoleTab.PHOTOS -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            Button(
                                onClick = onOpenUploadPhoto,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.uploadPhoto,
                                    style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                                    textAlign = TextAlign.Center,
                                    softWrap = true,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenAddPhotoCategory,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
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
                        }
                    }

                    items(uiState.photoCategories, key = { "adm_pcat_${it.id}" }) { pCat ->
                        AdminItemCard(
                            title = pCat.name,
                            subtitle = strings.categoriesTab,
                            coverUri = pCat.coverUri,
                            onRename = { onRenamePhotoCategory(pCat) },
                            onChangeCover = { launchCoverPicker(AdminPhotoTarget.PhotoCat(pCat.id)) },
                            onDelete = { onDeletePhotoCategory(pCat) }
                        )
                    }

                    items(uiState.photos, key = { "adm_ph_${it.id}" }) { ph ->
                        AdminItemCard(
                            title = ph.title,
                            subtitle = ph.caption.ifBlank { strings.photos },
                            coverUri = ph.imageUri,
                            onRename = { onRenamePhoto(ph) },
                            onChangeCover = { launchCoverPicker(AdminPhotoTarget.PhotoItem(ph.id)) },
                            onDelete = { onDeletePhoto(ph) }
                        )
                    }
                }
            }

            // Admin Security PIN Update Footer
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = { newPinInput = it },
                            label = { Text(strings.changeAdminPin) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = newPinInput.trim().length >= 4,
                            onClick = {
                                onUpdateAdminPin(newPinInput)
                                newPinInput = ""
                            }
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminItemCard(
    title: String,
    subtitle: String,
    coverUri: String,
    onRename: () -> Unit,
    onChangeCover: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    extraAction: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(10.dp)
        ) {
            CoverArtwork(
                coverUri = coverUri,
                contentDescription = title,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = true,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            extraAction?.invoke()
            IconButton(onClick = onRename) {
                Icon(Icons.Rounded.Edit, contentDescription = "Rename")
            }
            if (onChangeCover != null) {
                IconButton(onClick = onChangeCover) {
                    Icon(Icons.Rounded.Image, contentDescription = "Change Photo")
                }
            }
            if (onDelete != null) {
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
