package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AboutUsEntity
import com.example.data.local.AboutUsPhotoEntity
import com.example.data.local.BiographyBlock
import com.example.data.local.BiographyBlockType
import com.example.data.local.BiographyContentCodec
import com.example.data.local.PrivacyPolicyEntity
import com.example.data.repository.AboutUsPhotoDraft
import com.example.ui.components.CoverArtwork
import com.example.ui.i18n.AppStrings
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutUsScreen(
    aboutUs: AboutUsEntity?,
    photos: List<AboutUsPhotoEntity>,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onAdminEditAboutUs: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val title = aboutUs?.title?.ifBlank { strings.aboutUs } ?: strings.aboutUs
    val blocks = remember(aboutUs?.content) {
        BiographyContentCodec.parse(aboutUs?.content.orEmpty())
    }
    val orderedPhotos = remember(photos) {
        photos.sortedWith(compareBy<AboutUsPhotoEntity> { it.sortOrder }.thenBy { it.createdAt })
    }

    LazyColumn(
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = 148.dp),
        modifier = modifier
            .fillMaxSize()
            .animateContentSize()
            .testTag("about_us_screen")
    ) {
        item(key = "about_topbar", contentType = "header") {
            CmsTopBar(
                title = title,
                isAdmin = isAdmin,
                editContentDescription = strings.editAboutUs,
                onBack = onBack,
                onEdit = onAdminEditAboutUs,
                editButtonTag = "about_us_admin_edit_btn"
            )
        }

        // Premium Mission Hero Banner
        item(key = "about_hero", contentType = "hero") {
            val primary = MaterialTheme.colorScheme.primary
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, primary.copy(alpha = 0.25f)),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    primary.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(primary.copy(alpha = 0.18f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appTitle.uppercase(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 2.sp
                                    ),
                                    color = primary
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 30.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CmsBadgePill(
                                icon = Icons.Rounded.VerifiedUser,
                                label = strings.aboutUsBadgeFreeForever
                            )
                            CmsBadgePill(
                                icon = Icons.Rounded.Info,
                                label = strings.aboutUsBadgeZeroAds
                            )
                        }
                    }
                }
            }
        }

        // High-Resolution Admin-Managed Photos Showcase
        if (orderedPhotos.isNotEmpty()) {
            itemsIndexed(
                items = orderedPhotos,
                key = { _, ph -> "about_photo_${ph.id}" },
                contentType = { _, _ -> "photo" }
            ) { idx, photo ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("about_us_photo_card_$idx")
                ) {
                    Column {
                        CoverArtwork(
                            coverUri = photo.imageUri,
                            contentDescription = photo.caption.ifBlank { title },
                            shape = RoundedCornerShape(
                                topStart = 22.dp,
                                topEnd = 22.dp,
                                bottomStart = if (photo.caption.isBlank()) 22.dp else 0.dp,
                                bottomEnd = if (photo.caption.isBlank()) 22.dp else 0.dp
                            ),
                            transparentBackground = true,
                            originalSize = true,
                            preserveAspectRatio = true,
                            showAdminEditOverlay = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 460.dp)
                        )
                        if (photo.caption.isNotBlank()) {
                            Text(
                                text = photo.caption,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (blocks.isEmpty() && orderedPhotos.isEmpty()) {
            item(key = "about_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = strings.emptyAboutUsMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = blocks,
                key = { idx, block -> "about_block_${block.id}_$idx" },
                contentType = { _, block -> block.type }
            ) { idx, block ->
                StructuredContentBlockItem(
                    block = block,
                    isIntroLead = idx == 0 && block.type == BiographyBlockType.PARAGRAPH
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyPolicyScreen(
    privacyPolicy: PrivacyPolicyEntity?,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onAdminEditPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val title = privacyPolicy?.title?.ifBlank { strings.privacyPolicy } ?: strings.privacyPolicy
    val blocks = remember(privacyPolicy?.content) {
        BiographyContentCodec.parse(privacyPolicy?.content.orEmpty())
    }
    val sections = remember(blocks) {
        groupBlocksIntoSections(blocks)
    }
    val formattedDate = remember(privacyPolicy?.updatedAt) {
        val ts = privacyPolicy?.updatedAt ?: System.currentTimeMillis()
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ts))
    }

    LazyColumn(
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = 148.dp),
        modifier = modifier
            .fillMaxSize()
            .animateContentSize()
            .testTag("privacy_policy_screen")
    ) {
        item(key = "privacy_topbar", contentType = "header") {
            CmsTopBar(
                title = title,
                isAdmin = isAdmin,
                editContentDescription = strings.editPrivacyPolicy,
                onBack = onBack,
                onEdit = onAdminEditPrivacyPolicy,
                editButtonTag = "privacy_policy_admin_edit_btn"
            )
        }

        // Privacy Trust Summary Card
        item(key = "privacy_trust_card", contentType = "hero") {
            val primary = MaterialTheme.colorScheme.primary
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, primary.copy(alpha = 0.24f)),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.lastUpdatedLabel(formattedDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CmsBadgePill(
                            icon = Icons.Rounded.VerifiedUser,
                            label = strings.privacyBadgeNoTracking
                        )
                        CmsBadgePill(
                            icon = Icons.Rounded.Lock,
                            label = strings.privacyBadgeLocalStorage
                        )
                    }
                }
            }
        }

        if (sections.isEmpty()) {
            item(key = "privacy_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = strings.emptyPrivacyPolicyMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        } else {
            itemsIndexed(
                items = sections,
                key = { idx, sec -> "privacy_sec_${idx}_${sec.heading.hashCode()}" },
                contentType = { _, _ -> "policy_section" }
            ) { idx, section ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (idx == 0 && section.heading == null) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                    ) {
                        if (!section.heading.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = section.heading,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 26.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        section.paragraphs.forEachIndexed { pIdx, paragraph ->
                            if (pIdx > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                                )
                            }
                            Text(
                                text = paragraph,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class PolicySectionCardData(
    val heading: String?,
    val paragraphs: List<String>
)

private fun groupBlocksIntoSections(blocks: List<BiographyBlock>): List<PolicySectionCardData> {
    if (blocks.isEmpty()) return emptyList()
    val result = mutableListOf<PolicySectionCardData>()
    var currentHeading: String? = null
    val currentParagraphs = mutableListOf<String>()

    fun flush() {
        if (currentHeading != null || currentParagraphs.isNotEmpty()) {
            result += PolicySectionCardData(
                heading = currentHeading,
                paragraphs = currentParagraphs.toList()
            )
            currentHeading = null
            currentParagraphs.clear()
        }
    }

    blocks.forEach { block ->
        when (block.type) {
            BiographyBlockType.SUBHEADING -> {
                flush()
                currentHeading = block.text
            }
            BiographyBlockType.PARAGRAPH -> {
                currentParagraphs += block.text
            }
        }
    }
    flush()
    return result
}

@Composable
private fun CmsTopBar(
    title: String,
    isAdmin: Boolean,
    editContentDescription: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    editButtonTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                softWrap = true,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        if (isAdmin) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(editButtonTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = editContentDescription,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CmsBadgePill(
    icon: ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun StructuredContentBlockItem(
    block: BiographyBlock,
    isIntroLead: Boolean
) {
    when (block.type) {
        BiographyBlockType.SUBHEADING -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = block.text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 29.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        BiographyBlockType.PARAGRAPH -> {
            Text(
                text = block.text,
                style = if (isIntroLead) {
                    MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        lineHeight = 27.sp
                    )
                } else {
                    MaterialTheme.typography.bodyLarge.copy(lineHeight = 27.sp)
                },
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 22.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
fun StructuredPageEditorDialog(
    dialogTitle: String,
    headingPlaceholder: String,
    initialTitle: String,
    initialContent: String,
    initialPhotos: List<AboutUsPhotoEntity>? = null,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        blocks: List<BiographyBlock>,
        photoDrafts: List<AboutUsPhotoDraft>
    ) -> Unit
) {
    val supportsPhotos = initialPhotos != null
    var heading by remember(initialTitle) { mutableStateOf(initialTitle) }
    var blocks by remember(initialContent) {
        val parsed = BiographyContentCodec.parse(initialContent)
        mutableStateOf(parsed)
    }
    var photoDrafts by remember(initialPhotos) {
        mutableStateOf(
            initialPhotos
                ?.sortedWith(compareBy<AboutUsPhotoEntity> { it.sortOrder }.thenBy { it.createdAt })
                ?.map {
                    AboutUsPhotoDraft(
                        id = it.id,
                        existingUri = it.imageUri,
                        pendingPickedUri = null,
                        caption = it.caption
                    )
                }
                .orEmpty()
        )
    }
    var pendingPhotoTargetIndex by remember { mutableStateOf<Int?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri: Uri? ->
        val replaceIdx = pendingPhotoTargetIndex
        pendingPhotoTargetIndex = null
        if (pickedUri != null) {
            if (replaceIdx != null && replaceIdx in photoDrafts.indices) {
                photoDrafts = photoDrafts.toMutableList().apply {
                    this[replaceIdx] = this[replaceIdx].copy(pendingPickedUri = pickedUri)
                }
            } else {
                val newId = "about_ph_${UUID.randomUUID().toString().take(8)}"
                photoDrafts = photoDrafts + AboutUsPhotoDraft(
                    id = newId,
                    existingUri = pickedUri.toString(),
                    pendingPickedUri = pickedUri,
                    caption = ""
                )
            }
        }
    }

    val canSave = heading.isNotBlank()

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
                .testTag("structured_page_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Sticky Header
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
                            modifier = Modifier.testTag("cms_editor_cancel_btn")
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
                            text = dialogTitle,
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
                                onSave(heading.trim(), blocks, photoDrafts)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("cms_editor_save_btn")
                        ) {
                            Text(strings.save)
                        }
                    }
                }

                LazyColumn(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // 1. Main Heading
                    item(key = "cms_heading") {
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
                                    placeholder = { Text(headingPlaceholder) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cms_editor_heading_input")
                                )
                            }
                        }
                    }

                    // 2. Photos Manager (only for About Us)
                    if (supportsPhotos) {
                        item(key = "cms_photos_header") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${strings.aboutUsPhotosSectionLabel} (${photoDrafts.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                pendingPhotoTargetIndex = null
                                                imagePickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.testTag("cms_editor_add_photo_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.addPhotoAction)
                                        }
                                    }

                                    if (photoDrafts.isEmpty()) {
                                        Text(
                                            text = strings.noTracksHere.replace("recordings", "photos"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(
                            items = photoDrafts,
                            key = { _, draft -> "cms_photo_${draft.id}" }
                        ) { idx, draft ->
                            val previewUri = draft.pendingPickedUri?.toString() ?: draft.existingUri
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                                    .animateContentSize()
                                    .testTag("cms_photo_card_$idx")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${strings.photos} ${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                enabled = idx > 0,
                                                onClick = {
                                                    val list = photoDrafts.toMutableList()
                                                    val item = list.removeAt(idx)
                                                    list.add(idx - 1, item)
                                                    photoDrafts = list
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = strings.moveUp)
                                            }
                                            IconButton(
                                                enabled = idx < photoDrafts.lastIndex,
                                                onClick = {
                                                    val list = photoDrafts.toMutableList()
                                                    val item = list.removeAt(idx)
                                                    list.add(idx + 1, item)
                                                    photoDrafts = list
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = strings.moveDown)
                                            }
                                            IconButton(
                                                onClick = {
                                                    photoDrafts = photoDrafts.toMutableList().apply { removeAt(idx) }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("cms_photo_delete_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.delete,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }

                                    CoverArtwork(
                                        coverUri = previewUri,
                                        contentDescription = draft.caption.ifBlank { heading },
                                        shape = RoundedCornerShape(14.dp),
                                        preserveAspectRatio = true,
                                        originalSize = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 220.dp)
                                    )

                                    OutlinedButton(
                                        onClick = {
                                            pendingPhotoTargetIndex = idx
                                            imagePickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.replacePhoto)
                                    }

                                    OutlinedTextField(
                                        value = draft.caption,
                                        onValueChange = { updatedCaption ->
                                            photoDrafts = photoDrafts.toMutableList().apply {
                                                this[idx] = draft.copy(caption = updatedCaption)
                                            }
                                        },
                                        label = { Text(strings.photoCaptionLabel) },
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // 3. Text Sections Header + Add Buttons
                    item(key = "cms_sections_header") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        ) {
                            Text(
                                text = "${strings.pageSectionsLabel} (${blocks.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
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
                                        .testTag("cms_editor_add_subheading_btn")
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
                                        .testTag("cms_editor_add_paragraph_btn")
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

                    // 4. Reorderable / Editable / Deletable Text Block Cards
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
                                .widthIn(max = 680.dp)
                                .animateContentSize()
                                .testTag("cms_block_card_$index")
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
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = strings.moveUp)
                                        }
                                        IconButton(
                                            enabled = index < blocks.lastIndex,
                                            onClick = {
                                                blocks = BiographyContentCodec.moveBlock(blocks, index, 1)
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = strings.moveDown)
                                        }
                                        IconButton(
                                            onClick = {
                                                blocks = blocks.toMutableList().apply { removeAt(index) }
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("cms_block_delete_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = strings.delete,
                                                tint = MaterialTheme.colorScheme.error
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
                                    maxLines = if (block.type == BiographyBlockType.SUBHEADING) 2 else 12,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cms_block_input_$index")
                                )
                            }
                        }
                    }

                    item(key = "cms_editor_bottom_spacer") {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
