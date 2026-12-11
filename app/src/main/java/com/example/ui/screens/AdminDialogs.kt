package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.data.local.HomeSectionEntity
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.data.local.UserPlaylistEntity
import com.example.data.repository.RevolutionRepository
import com.example.ui.i18n.AppStrings

@Composable
fun EditHomeSectionDialog(
    section: HomeSectionEntity,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSaveText: (String, String) -> Unit,
    onPickCover: (Uri) -> Unit
) {
    var title by remember { mutableStateOf(section.title) }
    var subtitle by remember { mutableStateOf(section.subtitle) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickCover(uri) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editSection) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text(strings.subtitleOrYearLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.changeCover)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSaveText(title, subtitle)
                onDismiss()
            }) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun UploadAudioDialog(
    initialType: AudioType,
    categories: List<CategoryEntity>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onUpload: (
        title: String,
        type: AudioType,
        categoryId: String,
        collectionName: String,
        yearLabel: String,
        audioUrl: String,
        pickedAudioUri: Uri?,
        pickedCoverUri: Uri?,
        isFeatured: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var audioType by remember { mutableStateOf(initialType) }
    val typeCategories = categories.filter { it.audioType == audioType }
    var selectedCategoryId by remember(audioType, categories) {
        mutableStateOf(typeCategories.firstOrNull()?.id.orEmpty())
    }
    var yearLabel by remember { mutableStateOf("Vrindavan") }
    var audioUrl by remember { mutableStateOf("") }
    var pickedAudioUri by remember { mutableStateOf<Uri?>(null) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }
    var isFeatured by remember { mutableStateOf(true) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pickedAudioUri = uri }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pickedCoverUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.uploadAudio) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = audioType == AudioType.KIRTAN,
                        onClick = { audioType = AudioType.KIRTAN },
                        label = { Text(strings.kirtanSingular) }
                    )
                    FilterChip(
                        selected = audioType == AudioType.LECTURE,
                        onClick = { audioType = AudioType.LECTURE },
                        label = { Text(strings.lectureSingular) }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (typeCategories.isNotEmpty()) {
                    Text(strings.selectCategory, style = MaterialTheme.typography.labelLarge)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        typeCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = yearLabel,
                    onValueChange = { yearLabel = it },
                    label = { Text(strings.subtitleOrYearLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = audioUrl,
                    onValueChange = { audioUrl = it },
                    label = { Text(strings.audioUrlOrFileLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pickedAudioUri != null) "✓ ${strings.pickAudioFile}"
                        else strings.pickAudioFile,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 2
                    )
                }

                OutlinedButton(
                    onClick = {
                        coverPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pickedCoverUri != null) "✓ ${strings.pickCoverPhoto}"
                        else strings.pickCoverPhoto,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 2
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isFeatured = !isFeatured }
                ) {
                    Checkbox(checked = isFeatured, onCheckedChange = { isFeatured = it })
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.featuredToggle)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && (pickedAudioUri != null || audioUrl.isNotBlank()),
                onClick = {
                    val colName = typeCategories.firstOrNull { it.id == selectedCategoryId }?.name.orEmpty()
                    onUpload(
                        title,
                        audioType,
                        selectedCategoryId,
                        colName,
                        yearLabel,
                        audioUrl,
                        pickedAudioUri,
                        pickedCoverUri,
                        isFeatured
                    )
                    onDismiss()
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun AddCategoryDialog(
    initialType: AudioType,
    initialKind: CategoryKind,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onCreate: (name: String, type: AudioType, kind: CategoryKind, description: String, coverUri: Uri?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var audioType by remember { mutableStateOf(initialType) }
    var categoryKind by remember { mutableStateOf(initialKind) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pickedCoverUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addCategory) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = audioType == AudioType.KIRTAN,
                        onClick = { audioType = AudioType.KIRTAN },
                        label = { Text(strings.kirtanSingular) }
                    )
                    FilterChip(
                        selected = audioType == AudioType.LECTURE,
                        onClick = { audioType = AudioType.LECTURE },
                        label = { Text(strings.lectureSingular) }
                    )
                }
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = categoryKind == CategoryKind.CATEGORY,
                        onClick = { categoryKind = CategoryKind.CATEGORY },
                        label = { Text(strings.categoryKindLabel) }
                    )
                    FilterChip(
                        selected = categoryKind == CategoryKind.COLLECTION,
                        onClick = { categoryKind = CategoryKind.COLLECTION },
                        label = { Text(strings.collectionKindLabel) }
                    )
                    FilterChip(
                        selected = categoryKind == CategoryKind.PLAYLIST,
                        onClick = { categoryKind = CategoryKind.PLAYLIST },
                        label = { Text(strings.playlistKindLabel) }
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.subtitleOrYearLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        coverPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pickedCoverUri != null) "✓ ${strings.pickCoverPhoto}"
                        else strings.pickCoverPhoto,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 2
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(name, audioType, categoryKind, description, pickedCoverUri)
                    onDismiss()
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun RenameDialog(
    initialName: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.rename) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(strings.titleLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = value.isNotBlank(),
                onClick = {
                    onConfirm(value)
                    onDismiss()
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun UploadPhotoDialog(
    photoCategories: List<PhotoCategoryEntity>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onUpload: (title: String, categoryId: String, caption: String, imageUri: Uri) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var selectedCatId by remember { mutableStateOf(photoCategories.firstOrNull()?.id.orEmpty()) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) pickedUri = uri }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.uploadPhoto) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text(strings.subtitleOrYearLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (photoCategories.isNotEmpty()) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        photoCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pickedUri != null) "✓ ${strings.pickGalleryPhoto}"
                        else strings.pickGalleryPhoto,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 2
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && pickedUri != null,
                onClick = {
                    pickedUri?.let { uri ->
                        onUpload(title, selectedCatId, caption, uri)
                        onDismiss()
                    }
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: AudioTrackEntity,
    playlists: List<UserPlaylistEntity>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSelectPlaylist: (UserPlaylistEntity) -> Unit,
    onCreatePlaylist: (String, AudioType) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    val matchingPlaylists = remember(playlists, track.audioType) {
        playlists.filter { it.audioType == track.audioType }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addToPlaylist) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (matchingPlaylists.isEmpty()) {
                    Text(
                        text = if (track.audioType == AudioType.KIRTAN) strings.noKirtanPlaylistsYet else strings.noKathaPlaylistsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    matchingPlaylists.forEach { pl ->
                        OutlinedButton(
                            onClick = {
                                onSelectPlaylist(pl)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = pl.name,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(strings.playlistNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = newName.isNotBlank(),
                onClick = {
                    onCreatePlaylist(newName, track.audioType)
                    newName = ""
                }
            ) { Text(strings.createPlaylist) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun CreateTypedPlaylistDialog(
    initialType: AudioType,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onCreate: (String, AudioType) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var audioType by remember { mutableStateOf(initialType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createPlaylist) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = audioType == AudioType.KIRTAN,
                        onClick = { audioType = AudioType.KIRTAN },
                        label = { Text(strings.kirtanSingular) }
                    )
                    FilterChip(
                        selected = audioType == AudioType.LECTURE,
                        onClick = { audioType = AudioType.LECTURE },
                        label = { Text(strings.lectureSingular) }
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.playlistNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(name, audioType)
                    onDismiss()
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun ManagePlaylistTracksDialog(
    playlist: UserPlaylistEntity,
    allTracks: List<AudioTrackEntity>,
    currentTrackIds: Set<String>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onToggleTrack: (AudioTrackEntity, Boolean) -> Unit
) {
    val eligibleTracks = remember(allTracks, playlist.audioType) {
        allTracks.filter { it.audioType == playlist.audioType }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.managePlaylistTracks} — ${playlist.name}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (eligibleTracks.isEmpty()) {
                    Text(
                        text = strings.noTracksHere,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    eligibleTracks.forEach { track ->
                        val checked = track.id in currentTrackIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTrack(track, !checked) }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleTrack(track, it) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.save) }
        }
    )
}

@Composable
fun EditSocialAndSupportDialog(
    initialYoutubeUrl: String,
    initialInstagramUrl: String,
    initialWhatsappUrl: String,
    initialSupportEmail: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (youtube: String, instagram: String, whatsapp: String, supportEmail: String) -> Unit
) {
    var youtube by remember { mutableStateOf(initialYoutubeUrl) }
    var instagram by remember { mutableStateOf(initialInstagramUrl) }
    var whatsapp by remember { mutableStateOf(initialWhatsappUrl) }
    var email by remember { mutableStateOf(initialSupportEmail) }
    val emailValid = email.isBlank() || RevolutionRepository.isValidEmailAddress(email)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.socialLinksAdminTitle) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = youtube,
                    onValueChange = { youtube = it },
                    label = { Text("${strings.youtubeLabel} URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instagram,
                    onValueChange = { instagram = it },
                    label = { Text("${strings.instagramLabel} URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("${strings.whatsappChannelLabel} URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.supportEmailLabel) },
                    isError = !emailValid,
                    supportingText = if (!emailValid) {
                        { Text(strings.invalidEmailError) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = emailValid,
                onClick = {
                    onSave(youtube, instagram, whatsapp, email)
                    onDismiss()
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun EditSupportEmailDialog(
    initialSupportEmail: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var email by remember { mutableStateOf(initialSupportEmail) }
    val isValid = RevolutionRepository.isValidEmailAddress(email)
    val showError = email.isNotBlank() && !isValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.editSupportEmailTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.supportEmailLabel) },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(strings.invalidEmailError) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_support_email_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    onSave(email.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("save_support_email_button")
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
