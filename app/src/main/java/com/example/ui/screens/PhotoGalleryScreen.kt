package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.ui.RevolutionUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.i18n.AppStrings
import java.io.File

@Composable
fun PhotoGalleryScreen(
    uiState: RevolutionUiState,
    strings: AppStrings,
    onBack: () -> Unit,
    onSavePhotoToPhone: (PhotoItemEntity) -> Unit,
    onAdminUploadPhoto: () -> Unit,
    onAdminAddPhotoCategory: () -> Unit,
    onAdminRenamePhotoCategory: (PhotoCategoryEntity) -> Unit,
    onAdminRenamePhoto: (PhotoItemEntity) -> Unit,
    onAdminReplacePhotoImage: (PhotoItemEntity) -> Unit,
    onAdminDeletePhoto: (PhotoItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isAdmin = uiState.preferences.isAdminUnlocked
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var viewingPhoto by remember { mutableStateOf<PhotoItemEntity?>(null) }
    var pendingSavePhoto by remember { mutableStateOf<PhotoItemEntity?>(null) }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val photo = pendingSavePhoto
        pendingSavePhoto = null
        if (granted && photo != null) {
            onSavePhotoToPhone(photo)
        }
    }

    fun requestSavePhoto(photo: PhotoItemEntity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            onSavePhotoToPhone(photo)
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onSavePhotoToPhone(photo)
            } else {
                pendingSavePhoto = photo
                legacyStorageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    val filteredPhotos = remember(uiState.photos, selectedCategoryId) {
        if (selectedCategoryId == null) uiState.photos
        else uiState.photos.filter { it.categoryId == selectedCategoryId }
    }

    if (viewingPhoto != null) {
        val current = uiState.photos.firstOrNull { it.id == viewingPhoto!!.id } ?: viewingPhoto!!
        val resolvedUri = remember(current.imageUri, current.localGalleryPath) {
            current.localGalleryPath?.takeIf { File(it).exists() }?.let { "file://$it" } ?: current.imageUri
        }
        BackHandler { viewingPhoto = null }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            CoverArtwork(
                coverUri = resolvedUri,
                contentDescription = current.title,
                shape = RoundedCornerShape(0.dp),
                contentScale = ContentScale.Fit,
                originalSize = true,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                IconButton(onClick = { viewingPhoto = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
                if (isAdmin) {
                    Row {
                        IconButton(onClick = { onAdminReplacePhotoImage(current) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.replacePhoto, tint = Color.White)
                        }
                        IconButton(onClick = { onAdminRenamePhoto(current) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.rename, tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            onAdminDeletePhoto(current)
                            viewingPhoto = null
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(20.dp)
            ) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                if (current.caption.isNotBlank()) {
                    Text(
                        text = current.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                Button(
                    onClick = { requestSavePhoto(current) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_photo_button")
                ) {
                    Icon(
                        imageVector = if (current.isDownloadedToPhone) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (current.isDownloadedToPhone) strings.photoAlreadySaved else strings.savePhotoToPhone,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("photo_gallery_screen")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = strings.photoGalleryTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isAdmin) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                    OutlinedButton(
                        onClick = onAdminAddPhotoCategory,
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
                        onClick = onAdminUploadPhoto,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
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
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    label = { Text(strings.allPhotos) }
                )
            }
            items(uiState.photoCategories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategoryId == cat.id,
                    onClick = { selectedCategoryId = cat.id },
                    label = { Text(cat.name) },
                    trailingIcon = if (isAdmin) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.rename,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { onAdminRenamePhotoCategory(cat) }
                            )
                        }
                    } else null
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 162.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = filteredPhotos,
                key = { it.id },
                contentType = { "photo_card" }
            ) { photo ->
                val resolvedGridUri = remember(photo.imageUri, photo.localGalleryPath) {
                    photo.localGalleryPath?.takeIf { File(it).exists() }?.let { "file://$it" } ?: photo.imageUri
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewingPhoto = photo }
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Box {
                            CoverArtwork(
                                coverUri = resolvedGridUri,
                                contentDescription = photo.title,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                            if (photo.isDownloadedToPhone) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadDone,
                                            contentDescription = strings.savedToPhoneBadge,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = strings.savedToPhoneBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = photo.title,
                            style = MaterialTheme.typography.titleMedium.copy(lineHeight = 20.sp),
                            softWrap = true,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (photo.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = photo.caption,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
