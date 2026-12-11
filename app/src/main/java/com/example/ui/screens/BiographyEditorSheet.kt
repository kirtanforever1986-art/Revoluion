package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.cache.PhotoSaver
import com.example.data.local.BiographyBlock
import com.example.data.local.BiographyBlockType
import com.example.data.local.BiographyContentCodec
import com.example.ui.components.CoverArtwork
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private enum class CropAspectPreset(val ratio: Float?) {
    ORIGINAL(null),
    SQUARE(1f),
    PORTRAIT_4_5(0.8f),
    PORTRAIT_3_4(0.75f),
    LANDSCAPE_16_9(16f / 9f)
}

@Composable
fun BiographyEditorDialog(
    initialTitle: String,
    initialPortraitUri: String,
    initialContent: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        blocks: List<BiographyBlock>,
        pickedPortraitUri: Uri?,
        processedPortraitBitmap: Bitmap?,
        existingPortraitUri: String,
        resetToDefaultPortrait: Boolean
    ) -> Unit
) {
    var heading by remember(initialTitle) { mutableStateOf(initialTitle) }
    var blocks by remember(initialContent) {
        val parsed = BiographyContentCodec.parse(initialContent)
        mutableStateOf(
            if (parsed.isNotEmpty()) parsed
            else listOf(BiographyBlock(type = BiographyBlockType.PARAGRAPH, text = ""))
        )
    }

    var stagedPickedUri by remember { mutableStateOf<Uri?>(null) }
    var stagedProcessedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var resetToDefaultPortrait by remember { mutableStateOf(false) }
    var cropSourceCandidate by remember { mutableStateOf<Pair<Uri?, String>?>(null) }

    val portraitPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            stagedPickedUri = uri
            stagedProcessedBitmap = null
            resetToDefaultPortrait = false
            cropSourceCandidate = uri to initialPortraitUri
        }
    }

    val effectivePreviewUri = when {
        resetToDefaultPortrait -> "drawable://app_icon_portrait"
        stagedPickedUri != null -> stagedPickedUri.toString()
        else -> initialPortraitUri.ifBlank { "drawable://app_icon_portrait" }
    }

    val canSave = heading.isNotBlank() && blocks.any { it.text.isNotBlank() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("biography_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Sticky Editor Header
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("bio_editor_cancel_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.cancel,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(strings.cancel)
                        }

                        Text(
                            text = strings.editBiography,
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

                        Button(
                            enabled = canSave,
                            onClick = {
                                onSave(
                                    heading.trim(),
                                    blocks,
                                    stagedPickedUri,
                                    stagedProcessedBitmap,
                                    initialPortraitUri,
                                    resetToDefaultPortrait
                                )
                                onDismiss()
                            },
                            modifier = Modifier.testTag("bio_editor_save_btn")
                        ) {
                            Text(strings.save)
                        }
                    }
                }

                // Editor Body
                LazyColumn(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // 1. Main Heading
                    item(key = "editor_main_heading") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = strings.biographyMainHeadingLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = heading,
                                    onValueChange = { heading = it },
                                    singleLine = true,
                                    placeholder = { Text(strings.whoIsPrabhu) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bio_editor_heading_input")
                                )
                            }
                        }
                    }

                    // 2. Portrait Photo Manager
                    item(key = "editor_portrait") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.biographyPhotoSectionLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = strings.originalQualityBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    val editedBmp = stagedProcessedBitmap
                                    if (editedBmp != null) {
                                        Image(
                                            bitmap = editedBmp.asImageBitmap(),
                                            contentDescription = strings.splashName,
                                            contentScale = ContentScale.FillWidth,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 280.dp)
                                        )
                                    } else {
                                        CoverArtwork(
                                            coverUri = effectivePreviewUri,
                                            contentDescription = strings.splashName,
                                            shape = RoundedCornerShape(16.dp),
                                            preserveAspectRatio = true,
                                            originalSize = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 280.dp)
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            portraitPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("bio_editor_upload_photo_btn")
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.uploadPhotoAction,
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            cropSourceCandidate = stagedPickedUri to effectivePreviewUri
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .testTag("bio_editor_crop_photo_btn")
                                    ) {
                                        Icon(Icons.Rounded.Crop, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.cropAndAdjustPhoto,
                                            textAlign = TextAlign.Center,
                                            softWrap = true,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }

                                if (effectivePreviewUri != "drawable://app_icon_portrait" || stagedProcessedBitmap != null) {
                                    TextButton(
                                        onClick = {
                                            stagedPickedUri = null
                                            stagedProcessedBitmap = null
                                            resetToDefaultPortrait = true
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.resetDefaultPhoto)
                                    }
                                }
                            }
                        }
                    }

                    // 3. Text Sections Header + Add Buttons
                    item(key = "editor_sections_header") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${strings.biographySectionsLabel} (${blocks.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        blocks = blocks + BiographyBlock(
                                            id = "blk_${UUID.randomUUID()}",
                                            type = BiographyBlockType.SUBHEADING,
                                            text = ""
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("bio_editor_add_subheading_btn")
                                ) {
                                    Icon(Icons.Rounded.Title, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.addSubheading,
                                        textAlign = TextAlign.Center,
                                        softWrap = true,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Button(
                                    onClick = {
                                        blocks = blocks + BiographyBlock(
                                            id = "blk_${UUID.randomUUID()}",
                                            type = BiographyBlockType.PARAGRAPH,
                                            text = ""
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("bio_editor_add_paragraph_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.addParagraph,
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

                    // 4. Reorderable Block Cards
                    itemsIndexed(
                        items = blocks,
                        key = { _, block -> block.id }
                    ) { index, block ->
                        val isIntro = index == 0 && block.type == BiographyBlockType.PARAGRAPH
                        val blockBadge = when (block.type) {
                            BiographyBlockType.SUBHEADING -> strings.subheadingLabel
                            BiographyBlockType.PARAGRAPH -> {
                                if (isIntro) strings.introParagraphLabel else "${strings.paragraphLabel} ${index + 1}"
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = if (block.type == BiographyBlockType.SUBHEADING) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .testTag("bio_block_card_$index")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilterChip(
                                        selected = block.type == BiographyBlockType.SUBHEADING,
                                        onClick = {
                                            val toggled = if (block.type == BiographyBlockType.SUBHEADING) {
                                                BiographyBlockType.PARAGRAPH
                                            } else {
                                                BiographyBlockType.SUBHEADING
                                            }
                                            blocks = blocks.toMutableList().apply {
                                                this[index] = block.copy(type = toggled)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = blockBadge,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            enabled = index > 0,
                                            onClick = {
                                                blocks = BiographyContentCodec.moveBlock(blocks, index, -1)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = strings.moveUp
                                            )
                                        }
                                        IconButton(
                                            enabled = index < blocks.lastIndex,
                                            onClick = {
                                                blocks = BiographyContentCodec.moveBlock(blocks, index, 1)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = strings.moveDown
                                            )
                                        }
                                        IconButton(
                                            enabled = blocks.size > 1,
                                            onClick = {
                                                blocks = blocks.toMutableList().apply { removeAt(index) }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("bio_block_delete_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.delete,
                                                tint = if (blocks.size > 1) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = block.text,
                                    onValueChange = { updated ->
                                        blocks = blocks.toMutableList().apply {
                                            this[index] = block.copy(text = updated)
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (block.type == BiographyBlockType.SUBHEADING) {
                                                strings.subheadingLabel
                                            } else {
                                                strings.paragraphLabel
                                            }
                                        )
                                    },
                                    textStyle = if (block.type == BiographyBlockType.SUBHEADING) {
                                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    } else {
                                        MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp)
                                    },
                                    singleLine = block.type == BiographyBlockType.SUBHEADING,
                                    minLines = if (block.type == BiographyBlockType.SUBHEADING) 1 else 3,
                                    maxLines = if (block.type == BiographyBlockType.SUBHEADING) 2 else 10,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bio_block_input_$index")
                                )
                            }
                        }
                    }

                    item(key = "editor_bottom_spacer") {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    cropSourceCandidate?.let { (pickedUri, fallbackUri) ->
        BiographyPhotoCropDialog(
            pickedUri = pickedUri,
            fallbackUriString = fallbackUri,
            initialBitmap = if (pickedUri == null) stagedProcessedBitmap else null,
            strings = strings,
            onDismiss = { cropSourceCandidate = null },
            onApplyOriginalUri = { untouchedUri ->
                stagedPickedUri = untouchedUri
                stagedProcessedBitmap = null
                resetToDefaultPortrait = false
                cropSourceCandidate = null
            },
            onApplyEditedBitmap = { editedBitmap ->
                stagedProcessedBitmap = editedBitmap
                stagedPickedUri = null
                resetToDefaultPortrait = false
                cropSourceCandidate = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BiographyPhotoCropDialog(
    pickedUri: Uri?,
    fallbackUriString: String,
    initialBitmap: Bitmap?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onApplyOriginalUri: (Uri) -> Unit,
    onApplyEditedBitmap: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(initialBitmap) }
    var isLoading by remember { mutableStateOf(initialBitmap == null) }
    var isSaving by remember { mutableStateOf(false) }

    var aspectPreset by remember { mutableStateOf(CropAspectPreset.ORIGINAL) }
    var rotationSteps by remember { mutableIntStateOf(0) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(pickedUri, fallbackUriString, initialBitmap) {
        if (initialBitmap != null) {
            sourceBitmap = initialBitmap
            isLoading = false
        } else {
            isLoading = true
            sourceBitmap = withContext(Dispatchers.IO) {
                loadEditableBitmap(context, pickedUri, fallbackUriString)
            }
            isLoading = false
        }
    }

    val rotatedPreviewBitmap = remember(sourceBitmap, rotationSteps) {
        val base = sourceBitmap ?: return@remember null
        if (rotationSteps % 4 == 0) base else rotateBitmap(base, (rotationSteps % 4) * 90f)
    }

    val liveAspectRatio = remember(rotatedPreviewBitmap, aspectPreset) {
        aspectPreset.ratio ?: rotatedPreviewBitmap?.let {
            (it.width.toFloat() / it.height.toFloat()).coerceIn(0.55f, 1.85f)
        } ?: 1f
    }

    val colorMatrixValues = remember(brightness, contrast, saturation) {
        buildAdjustmentMatrix(brightness = brightness, contrast = contrast, saturation = saturation)
    }

    val hasAnyTransformOrAdjustment = aspectPreset != CropAspectPreset.ORIGINAL ||
        (rotationSteps % 4) != 0 ||
        zoom > 1.01f ||
        panOffset != Offset.Zero ||
        brightness != 0f ||
        contrast != 1f ||
        saturation != 1f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("bio_photo_crop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(strings.cancel)
                        }
                        Text(
                            text = strings.cropAndAdjustPhoto,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp)
                        )
                        Button(
                            enabled = rotatedPreviewBitmap != null && !isSaving,
                            onClick = {
                                val bmp = rotatedPreviewBitmap ?: return@Button
                                if (!hasAnyTransformOrAdjustment && pickedUri != null) {
                                    onApplyOriginalUri(pickedUri)
                                } else {
                                    isSaving = true
                                    scope.launch {
                                        val processed = withContext(Dispatchers.IO) {
                                            renderCroppedAdjustedBitmap(
                                                rotated = bmp,
                                                viewportSize = viewportSize,
                                                zoom = zoom,
                                                panOffset = panOffset,
                                                brightness = brightness,
                                                contrast = contrast,
                                                saturation = saturation
                                            )
                                        }
                                        isSaving = false
                                        onApplyEditedBitmap(processed)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("bio_photo_crop_apply_btn")
                        ) {
                            Text(strings.applyPhoto)
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Interactive Crop Preview Frame
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 360.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black)
                    ) {
                        when {
                            isLoading || isSaving -> {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                            rotatedPreviewBitmap != null -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(liveAspectRatio)
                                        .heightIn(max = 360.dp)
                                        .clipToBounds()
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                                        .onSizeChanged { viewportSize = it }
                                        .pointerInput(rotatedPreviewBitmap, liveAspectRatio) {
                                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                                val newZoom = (zoom * gestureZoom).coerceIn(1f, 3.5f)
                                                val maxX = (viewportSize.width * (newZoom - 1f) * 0.5f)
                                                val maxY = (viewportSize.height * (newZoom - 1f) * 0.5f)
                                                val nextOffset = panOffset + pan
                                                zoom = newZoom
                                                panOffset = Offset(
                                                    x = nextOffset.x.coerceIn(-maxX - 80f, maxX + 80f),
                                                    y = nextOffset.y.coerceIn(-maxY - 80f, maxY + 80f)
                                                )
                                            }
                                        }
                                ) {
                                    Image(
                                        bitmap = rotatedPreviewBitmap.asImageBitmap(),
                                        contentDescription = strings.cropAndAdjustPhoto,
                                        contentScale = ContentScale.Crop,
                                        colorFilter = ColorFilter.colorMatrix(
                                            androidx.compose.ui.graphics.ColorMatrix(colorMatrixValues)
                                        ),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer(
                                                scaleX = zoom,
                                                scaleY = zoom,
                                                translationX = panOffset.x,
                                                translationY = panOffset.y
                                            )
                                    )
                                }
                            }
                        }
                    }

                    // Aspect Ratio Chips + Rotate Controls
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val labels = mapOf(
                            CropAspectPreset.ORIGINAL to strings.cropAspectOriginal,
                            CropAspectPreset.SQUARE to "1:1",
                            CropAspectPreset.PORTRAIT_4_5 to "4:5",
                            CropAspectPreset.PORTRAIT_3_4 to "3:4",
                            CropAspectPreset.LANDSCAPE_16_9 to "16:9"
                        )
                        CropAspectPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = aspectPreset == preset,
                                onClick = {
                                    aspectPreset = preset
                                    panOffset = Offset.Zero
                                },
                                label = { Text(labels[preset].orEmpty()) }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                    ) {
                        OutlinedButton(
                            onClick = {
                                rotationSteps = (rotationSteps + 3) % 4
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateLeft, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.rotateLeft,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                rotationSteps = (rotationSteps + 1) % 4
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.rotateRight,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }

                    HorizontalDivider()

                    AdjustmentSlider(
                        label = "${strings.zoomLabel}: ${String.format("%.1fx", zoom)}",
                        value = zoom,
                        range = 1f..3.5f,
                        onValueChange = { nextZoom ->
                            zoom = nextZoom
                            if (nextZoom <= 1.01f) panOffset = Offset.Zero
                        }
                    )
                    AdjustmentSlider(
                        label = strings.brightnessLabel,
                        value = brightness,
                        range = -0.25f..0.25f,
                        onValueChange = { brightness = it }
                    )
                    AdjustmentSlider(
                        label = strings.contrastLabel,
                        value = contrast,
                        range = 0.75f..1.35f,
                        onValueChange = { contrast = it }
                    )
                    AdjustmentSlider(
                        label = strings.warmthSaturationLabel,
                        value = saturation,
                        range = 0.65f..1.40f,
                        onValueChange = { saturation = it }
                    )

                    TextButton(
                        onClick = {
                            aspectPreset = CropAspectPreset.ORIGINAL
                            rotationSteps = 0
                            zoom = 1f
                            panOffset = Offset.Zero
                            brightness = 0f
                            contrast = 1f
                            saturation = 1f
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.resetAdjustments)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustmentSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

private fun buildAdjustmentMatrix(
    brightness: Float,
    contrast: Float,
    saturation: Float
): FloatArray {
    val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
    val translate = 128f * (1f - contrast) + brightness * 255f
    val cbMatrix = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    satMatrix.postConcat(cbMatrix)
    return satMatrix.array
}

private fun loadEditableBitmap(
    context: Context,
    pickedUri: Uri?,
    fallbackUriString: String
): Bitmap? {
    val maxDimension = 3072
    return runCatching {
        when {
            pickedUri != null -> decodeBitmapFromUri(context, pickedUri, maxDimension)
            fallbackUriString.startsWith("drawable://") -> {
                val resId = PhotoSaver.resolveDrawableId(fallbackUriString)
                BitmapFactory.decodeResource(context.resources, resId)
            }
            fallbackUriString.startsWith("file://") -> {
                val path = Uri.parse(fallbackUriString).path ?: return null
                decodeBitmapFromFile(File(path), maxDimension)
            }
            fallbackUriString.startsWith("content://") -> {
                decodeBitmapFromUri(context, Uri.parse(fallbackUriString), maxDimension)
            }
            else -> {
                val file = File(fallbackUriString)
                if (file.exists()) decodeBitmapFromFile(file, maxDimension) else null
            }
        }
    }.getOrNull()
}

private fun decodeBitmapFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            val longest = maxOf(w, h)
            if (longest > maxDim && w > 0 && h > 0) {
                val scale = maxDim.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (w * scale).roundToInt().coerceAtLeast(1),
                    (h * scale).roundToInt().coerceAtLeast(1)
                )
            }
        }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return null
    val orientation = context.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL
    return applyExifOrientation(raw, orientation)
}

private fun decodeBitmapFromFile(file: File, maxDim: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
    val raw = BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply { inSampleSize = sample }
    ) ?: return null
    val orientation = ExifInterface(file.absolutePath).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL
    )
    return applyExifOrientation(raw, orientation)
}

private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var sample = 1
    while (width / sample > maxDim || height / sample > maxDim) {
        sample *= 2
    }
    return sample
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    return if (degrees == 0f) bitmap else rotateBitmap(bitmap, degrees)
}

private fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}

private fun renderCroppedAdjustedBitmap(
    rotated: Bitmap,
    viewportSize: IntSize,
    zoom: Float,
    panOffset: Offset,
    brightness: Float,
    contrast: Float,
    saturation: Float
): Bitmap {
    val imgW = rotated.width.toFloat()
    val imgH = rotated.height.toFloat()

    val cropped = if (viewportSize.width > 0 && viewportSize.height > 0) {
        val frameW = viewportSize.width.toFloat()
        val frameH = viewportSize.height.toFloat()
        val baseScale = maxOf(frameW / imgW, frameH / imgH)
        val totalScale = baseScale * zoom.coerceAtLeast(1f)
        val dispW = imgW * totalScale
        val dispH = imgH * totalScale
        val leftDisp = (dispW - frameW) / 2f - panOffset.x
        val topDisp = (dispH - frameH) / 2f - panOffset.y

        val cropX = (leftDisp / totalScale).roundToInt().coerceIn(0, rotated.width - 1)
        val cropY = (topDisp / totalScale).roundToInt().coerceIn(0, rotated.height - 1)
        val cropW = (frameW / totalScale).roundToInt().coerceIn(1, rotated.width - cropX)
        val cropH = (frameH / totalScale).roundToInt().coerceIn(1, rotated.height - cropY)
        Bitmap.createBitmap(rotated, cropX, cropY, cropW, cropH)
    } else {
        rotated
    }

    if (brightness == 0f && contrast == 1f && saturation == 1f) {
        return cropped
    }

    val output = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(
            ColorMatrix(buildAdjustmentMatrix(brightness, contrast, saturation))
        )
    }
    canvas.drawBitmap(cropped, 0f, 0f, paint)
    return output
}
