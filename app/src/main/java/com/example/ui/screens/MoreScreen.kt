package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.BiographyBlockType
import com.example.data.local.BiographyContentCodec
import com.example.data.local.BiographyEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.data.local.HomeSectionEntity
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.data.local.UserPlaylistEntity
import com.example.ui.RevolutionUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.PlaylistDetailHeader
import com.example.ui.components.TrackRow
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AppThemeMode

enum class MoreDestination {
    MENU,
    BIOGRAPHY,
    ABOUT_US,
    PRIVACY_POLICY,
    PHOTOS,
    DOWNLOADS,
    LIBRARY,
    FAVOURITES,
    HISTORY,
    SETTINGS,
    ADMIN_STUDIO
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    uiState: RevolutionUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    strings: AppStrings,
    destination: MoreDestination,
    onNavigate: (MoreDestination) -> Unit,
    onPlayTrack: (AudioTrackEntity, List<AudioTrackEntity>) -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onDeleteSelectedDownloads: (List<String>) -> Unit,
    onDeleteSelectedHistory: (List<String>) -> Unit,
    onPurgeExpiredHistory: () -> Unit,
    onSavePhotoToPhone: (PhotoItemEntity) -> Unit,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onClearStreamCache: () -> Unit,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onUpdateAdminPin: (String) -> Unit,
    onUpdateSplashTitle: (String) -> Unit,
    onAdminUploadAudio: (AudioType) -> Unit,
    onAdminAddCategory: (AudioType, CategoryKind) -> Unit,
    onAdminRenameCategory: (CategoryEntity) -> Unit,
    onAdminUpdateCategoryCover: (String, Uri) -> Unit,
    onAdminDeleteCategory: (CategoryEntity) -> Unit,
    onAdminEditSection: (HomeSectionEntity) -> Unit,
    onAdminUpdateSectionCover: (HomeSectionEntity, Uri) -> Unit,
    onAdminEditBiography: () -> Unit,
    onAdminEditAboutUs: () -> Unit,
    onAdminEditPrivacyPolicy: () -> Unit,
    onAdminEditSocialAndSupport: () -> Unit,
    onAdminEditSupportEmail: () -> Unit,
    onAdminSetTrackFeatured: (String, Boolean) -> Unit,
    onAdminMoveFeaturedTrack: (String, Int) -> Unit,
    onAdminUploadPhoto: () -> Unit,
    onAdminAddPhotoCategory: () -> Unit,
    onAdminRenamePhotoCategory: (PhotoCategoryEntity) -> Unit,
    onAdminUpdatePhotoCategoryCover: (String, Uri) -> Unit,
    onAdminDeletePhotoCategory: (PhotoCategoryEntity) -> Unit,
    onAdminRenamePhoto: (PhotoItemEntity) -> Unit,
    onAdminUpdatePhotoImage: (String, Uri) -> Unit,
    onAdminReplacePhotoImage: (PhotoItemEntity) -> Unit,
    onAdminDeletePhoto: (PhotoItemEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onToggleTrackFeatured: (AudioTrackEntity) -> Unit,
    onUpdateTrackCover: (String, Uri) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onCreateUserPlaylist: (AudioType) -> Unit,
    onRenameUserPlaylist: (UserPlaylistEntity) -> Unit,
    onDeleteUserPlaylist: (UserPlaylistEntity) -> Unit,
    onManagePlaylistTracks: (UserPlaylistEntity) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    onToggleFavoriteCategory: (CategoryEntity) -> Unit,
    onToggleFavoriteUserPlaylist: (UserPlaylistEntity) -> Unit,
    onDownloadPlaylistTracks: (List<AudioTrackEntity>) -> Unit,
    onOpenFavoriteCategory: (CategoryEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAdmin = uiState.preferences.isAdminUnlocked
    val context = LocalContext.current

    when (destination) {
        MoreDestination.BIOGRAPHY -> {
            BiographyScreen(
                biography = uiState.biography,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onAdminEditBiography = onAdminEditBiography,
                modifier = modifier
            )
        }

        MoreDestination.ABOUT_US -> {
            AboutUsScreen(
                aboutUs = uiState.aboutUs,
                photos = uiState.aboutUsPhotos,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onAdminEditAboutUs = onAdminEditAboutUs,
                modifier = modifier
            )
        }

        MoreDestination.PRIVACY_POLICY -> {
            PrivacyPolicyScreen(
                privacyPolicy = uiState.privacyPolicy,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onAdminEditPrivacyPolicy = onAdminEditPrivacyPolicy,
                modifier = modifier
            )
        }

        MoreDestination.PHOTOS -> {
            PhotoGalleryScreen(
                uiState = uiState,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onSavePhotoToPhone = onSavePhotoToPhone,
                onAdminUploadPhoto = onAdminUploadPhoto,
                onAdminAddPhotoCategory = onAdminAddPhotoCategory,
                onAdminRenamePhotoCategory = onAdminRenamePhotoCategory,
                onAdminRenamePhoto = onAdminRenamePhoto,
                onAdminReplacePhotoImage = onAdminReplacePhotoImage,
                onAdminDeletePhoto = onAdminDeletePhoto,
                modifier = modifier
            )
        }

        MoreDestination.DOWNLOADS -> {
            TrackCollectionSubscreen(
                title = strings.downloads,
                emptyMessage = strings.emptyDownloads,
                tracks = uiState.downloads,
                headerNote = strings.offlinePrivacyNote,
                supportsMultiSelectDelete = true,
                confirmDeleteTitle = strings.confirmDeleteDownloadsTitle,
                confirmDeleteMessage = strings.confirmDeleteDownloadsMessage,
                onDeleteSelected = onDeleteSelectedDownloads,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onToggleDownload = onToggleDownload,
                onMarkPlayed = onMarkPlayed,
                onShare = onShare,
                onRenameTrack = onRenameTrack,
                onChangeTrackCover = onChangeTrackCover,
                onDeleteTrack = onDeleteTrack,
                modifier = modifier
            )
        }

        MoreDestination.LIBRARY -> {
            LibraryHubScreen(
                uiState = uiState,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onToggleDownload = onToggleDownload,
                onMarkPlayed = onMarkPlayed,
                onShare = onShare,
                onRenameTrack = onRenameTrack,
                onChangeTrackCover = onChangeTrackCover,
                onDeleteTrack = onDeleteTrack,
                onCreateUserPlaylist = onCreateUserPlaylist,
                onRenameUserPlaylist = onRenameUserPlaylist,
                onDeleteUserPlaylist = onDeleteUserPlaylist,
                onManagePlaylistTracks = onManagePlaylistTracks,
                onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
                onToggleFavoriteCategory = onToggleFavoriteCategory,
                onToggleFavoriteUserPlaylist = onToggleFavoriteUserPlaylist,
                onDownloadPlaylistTracks = onDownloadPlaylistTracks,
                onOpenFavoriteCategory = onOpenFavoriteCategory,
                onShowMessage = onShowMessage,
                modifier = modifier
            )
        }

        MoreDestination.FAVOURITES -> {
            FavouritesHubSubscreen(
                uiState = uiState,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onToggleDownload = onToggleDownload,
                onMarkPlayed = onMarkPlayed,
                onShare = onShare,
                onRenameTrack = onRenameTrack,
                onChangeTrackCover = onChangeTrackCover,
                onDeleteTrack = onDeleteTrack,
                onToggleFavoriteCategory = onToggleFavoriteCategory,
                onToggleFavoriteUserPlaylist = onToggleFavoriteUserPlaylist,
                onDownloadPlaylistTracks = onDownloadPlaylistTracks,
                onOpenFavoriteCategory = onOpenFavoriteCategory,
                onRenameUserPlaylist = onRenameUserPlaylist,
                onDeleteUserPlaylist = onDeleteUserPlaylist,
                onManagePlaylistTracks = onManagePlaylistTracks,
                onRemoveTrackFromPlaylist = onRemoveTrackFromPlaylist,
                onShowMessage = onShowMessage,
                modifier = modifier
            )
        }

        MoreDestination.HISTORY -> {
            LaunchedEffect(Unit) {
                onPurgeExpiredHistory()
            }
            TrackCollectionSubscreen(
                title = strings.listeningHistory,
                emptyMessage = strings.emptyHistory,
                tracks = uiState.listeningHistoryTracks,
                footerNote = strings.historyRetentionNotice,
                supportsMultiSelectDelete = true,
                confirmDeleteTitle = strings.confirmDeleteHistoryTitle,
                confirmDeleteMessage = strings.confirmDeleteHistoryMessage,
                onDeleteSelected = onDeleteSelectedHistory,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onToggleDownload = onToggleDownload,
                onMarkPlayed = onMarkPlayed,
                onShare = onShare,
                onRenameTrack = onRenameTrack,
                onChangeTrackCover = onChangeTrackCover,
                onDeleteTrack = onDeleteTrack,
                modifier = modifier
            )
        }

        MoreDestination.SETTINGS -> {
            SettingsSubscreen(
                uiState = uiState,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onSetTheme = onSetTheme,
                onSetLanguage = onSetLanguage,
                onClearStreamCache = onClearStreamCache,
                onUnlockAdmin = onUnlockAdmin,
                onLockAdmin = onLockAdmin,
                onUpdateAdminPin = onUpdateAdminPin,
                onAdminUploadAudio = onAdminUploadAudio,
                onAdminAddCategory = onAdminAddCategory,
                onAdminUploadPhoto = onAdminUploadPhoto,
                onOpenAdminConsole = { onNavigate(MoreDestination.ADMIN_STUDIO) },
                modifier = modifier
            )
        }

        MoreDestination.ADMIN_STUDIO -> {
            AdminManagementScreen(
                uiState = uiState,
                strings = strings,
                onBack = { onNavigate(MoreDestination.MENU) },
                onUnlockAdmin = onUnlockAdmin,
                onLockAdmin = onLockAdmin,
                onUpdateAdminPin = onUpdateAdminPin,
                onUpdateSplashTitle = onUpdateSplashTitle,
                onOpenUploadAudio = onAdminUploadAudio,
                onRenameTrack = onRenameTrack,
                onToggleTrackFeatured = onToggleTrackFeatured,
                onSetTrackFeatured = onAdminSetTrackFeatured,
                onMoveFeaturedTrack = onAdminMoveFeaturedTrack,
                onUpdateTrackCover = onUpdateTrackCover,
                onDeleteTrack = onDeleteTrack,
                onOpenAddCategory = onAdminAddCategory,
                onRenameCategory = onAdminRenameCategory,
                onUpdateCategoryCover = onAdminUpdateCategoryCover,
                onDeleteCategory = onAdminDeleteCategory,
                onEditSection = onAdminEditSection,
                onUpdateSectionCover = onAdminUpdateSectionCover,
                onEditBiography = onAdminEditBiography,
                onEditAboutUs = onAdminEditAboutUs,
                onEditPrivacyPolicy = onAdminEditPrivacyPolicy,
                onEditSocialAndSupport = onAdminEditSocialAndSupport,
                onOpenUploadPhoto = onAdminUploadPhoto,
                onOpenAddPhotoCategory = onAdminAddPhotoCategory,
                onRenamePhotoCategory = onAdminRenamePhotoCategory,
                onUpdatePhotoCategoryCover = onAdminUpdatePhotoCategoryCover,
                onDeletePhotoCategory = onAdminDeletePhotoCategory,
                onRenamePhoto = onAdminRenamePhoto,
                onUpdatePhotoImage = onAdminUpdatePhotoImage,
                onDeletePhoto = onAdminDeletePhoto,
                modifier = modifier
            )
        }

        MoreDestination.MENU -> {
            val appSettings = uiState.appSettings
            val hasSocialLinks = appSettings.youtubeUrl.isNotBlank() ||
                appSettings.instagramUrl.isNotBlank() ||
                appSettings.whatsappUrl.isNotBlank()

            fun openExternalUrl(rawUrl: String) {
                val trimmed = rawUrl.trim()
                if (trimmed.isBlank()) return
                val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                    trimmed
                } else {
                    "https://$trimmed"
                }
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
            }

            fun openSupportEmail(email: String) {
                val targetEmail = email.trim()
                if (targetEmail.isBlank()) return
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$targetEmail")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(targetEmail))
                    putExtra(Intent.EXTRA_SUBJECT, "${strings.appTitle} Support")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(intent, strings.supportHeading).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }.onFailure {
                    onShowMessage(strings.noEmailAppMessage)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = modifier
                    .fillMaxSize()
                    .testTag("more_screen")
            ) {
                item(key = "more_header", contentType = "header") {
                    Text(
                        text = strings.moreTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // 1. Who is Śrīpād Aindra Prabhu?
                item(key = "more_bio", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Rounded.Person,
                        title = strings.whoIsPrabhu,
                        badge = "",
                        onClick = { onNavigate(MoreDestination.BIOGRAPHY) },
                        testTag = "more_biography"
                    )
                }

                // 2. Photos
                item(key = "more_photos", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Filled.PhotoLibrary,
                        title = strings.photos,
                        badge = uiState.photos.size.toString(),
                        onClick = { onNavigate(MoreDestination.PHOTOS) },
                        testTag = "more_photos"
                    )
                }

                // 3. Downloads
                item(key = "more_downloads", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Filled.CloudDone,
                        title = strings.downloads,
                        badge = uiState.downloads.size.toString(),
                        onClick = { onNavigate(MoreDestination.DOWNLOADS) },
                        testTag = "more_downloads"
                    )
                }

                // 4. Library (immediately below Downloads: Your Favourites + Your Playlists)
                item(key = "more_library", contentType = "menu_item") {
                    val libraryCount = uiState.favorites.size + uiState.userPlaylists.size
                    MoreMenuCard(
                        icon = Icons.Filled.LibraryMusic,
                        title = strings.libraryTitle,
                        badge = if (libraryCount > 0) libraryCount.toString() else "",
                        onClick = { onNavigate(MoreDestination.LIBRARY) },
                        testTag = "more_library"
                    )
                }

                // 5. Favourites & Listening History
                item(key = "more_favourites", contentType = "menu_item") {
                    val totalFavs = uiState.favorites.size +
                        uiState.favoriteCategories.size +
                        uiState.favoritePlaylists.size
                    MoreMenuCard(
                        icon = Icons.Filled.Favorite,
                        title = strings.favourites,
                        badge = totalFavs.toString(),
                        onClick = { onNavigate(MoreDestination.FAVOURITES) },
                        testTag = "more_favourites"
                    )
                }

                item(key = "more_history", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Filled.History,
                        title = strings.listeningHistory,
                        badge = uiState.listeningHistoryTracks.size.toString(),
                        onClick = { onNavigate(MoreDestination.HISTORY) },
                        testTag = "more_history"
                    )
                }

                // 6. Instant Language Switch Card
                item(key = "more_language", contentType = "language_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.language,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = uiState.preferences.language == lang,
                                        onClick = { onSetLanguage(lang) },
                                        label = { Text(lang.displayName) },
                                        modifier = Modifier.testTag("lang_chip_${lang.code}")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "more_settings", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Filled.Settings,
                        title = strings.settings,
                        badge = "",
                        onClick = { onNavigate(MoreDestination.SETTINGS) },
                        testTag = "more_settings"
                    )
                }

                item(key = "more_admin_studio", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = strings.adminStudio,
                        badge = if (isAdmin) "OPEN" else "",
                        onClick = { onNavigate(MoreDestination.ADMIN_STUDIO) },
                        testTag = "more_admin_studio"
                    )
                }

                item(key = "more_about_us", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Rounded.Info,
                        title = strings.aboutUs,
                        badge = "",
                        onClick = { onNavigate(MoreDestination.ABOUT_US) },
                        testTag = "more_about_us"
                    )
                }

                item(key = "more_privacy_policy", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.privacyPolicy,
                        badge = "",
                        onClick = { onNavigate(MoreDestination.PRIVACY_POLICY) },
                        testTag = "more_privacy_policy"
                    )
                }

                // 7. Connect With Us (Social Channels — hidden unless admin sets URL)
                if (hasSocialLinks || isAdmin) {
                    item(key = "more_connect_with_us", contentType = "social_section") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("connect_with_us_section")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.connectWithUs,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = true,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                                    )
                                    if (isAdmin) {
                                        IconButton(onClick = onAdminEditSocialAndSupport) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = strings.socialLinksAdminTitle,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                if (!hasSocialLinks && isAdmin) {
                                    Text(
                                        text = strings.adminOnlyNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (appSettings.youtubeUrl.isNotBlank()) {
                                    SocialChannelRow(
                                        label = strings.youtubeLabel,
                                        iconType = SocialBrandType.YOUTUBE,
                                        onClick = { openExternalUrl(appSettings.youtubeUrl) },
                                        testTag = "social_youtube"
                                    )
                                }
                                if (appSettings.instagramUrl.isNotBlank()) {
                                    SocialChannelRow(
                                        label = strings.instagramLabel,
                                        iconType = SocialBrandType.INSTAGRAM,
                                        onClick = { openExternalUrl(appSettings.instagramUrl) },
                                        testTag = "social_instagram"
                                    )
                                }
                                if (appSettings.whatsappUrl.isNotBlank()) {
                                    SocialChannelRow(
                                        label = strings.whatsappChannelLabel,
                                        iconType = SocialBrandType.WHATSAPP,
                                        onClick = { openExternalUrl(appSettings.whatsappUrl) },
                                        testTag = "social_whatsapp"
                                    )
                                }
                            }
                        }
                    }
                }

                // 8. Technical Support / Contact Information
                item(key = "more_support", contentType = "support_section") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_contact_section")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.supportHeading,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 24.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isAdmin) {
                                    IconButton(
                                        onClick = onAdminEditSupportEmail,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("more_edit_support_email_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.editSupportEmailTitle,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Text(
                                text = strings.supportBody,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { openSupportEmail(appSettings.supportEmail) }
                                    .testTag("support_email_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = strings.supportEmailLabel,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = appSettings.supportEmail,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        softWrap = true,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 9. Free platform notice & App Version footer (v 1.0)
                item(key = "more_version_footer", contentType = "footer") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 8.dp)
                    ) {
                        Text(
                            text = strings.noAccountNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "v ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            modifier = Modifier.testTag("app_version_footer")
                        )
                    }
                }
            }
        }
    }
}

private enum class SocialBrandType { YOUTUBE, INSTAGRAM, WHATSAPP }

@Composable
private fun SocialChannelRow(
    label: String,
    iconType: SocialBrandType,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            SocialBrandIcon(iconType = iconType, modifier = Modifier.size(34.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SocialBrandIcon(
    iconType: SocialBrandType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        when (iconType) {
            SocialBrandType.YOUTUBE -> {
                drawRoundRect(
                    color = Color(0xFFFF0000),
                    topLeft = Offset(0f, size.height * 0.14f),
                    size = Size(size.width, size.height * 0.72f),
                    cornerRadius = CornerRadius(size.width * 0.22f, size.width * 0.22f)
                )
                val play = Path().apply {
                    moveTo(size.width * 0.40f, size.height * 0.34f)
                    lineTo(size.width * 0.68f, size.height * 0.50f)
                    lineTo(size.width * 0.40f, size.height * 0.66f)
                    close()
                }
                drawPath(play, color = Color.White)
            }

            SocialBrandType.INSTAGRAM -> {
                drawRoundRect(
                    color = Color(0xFFE1306C),
                    cornerRadius = CornerRadius(size.width * 0.28f, size.width * 0.28f)
                )
                val strokeW = size.width * 0.085f
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(size.width * 0.20f, size.height * 0.20f),
                    size = Size(size.width * 0.60f, size.height * 0.60f),
                    cornerRadius = CornerRadius(size.width * 0.18f, size.width * 0.18f),
                    style = Stroke(width = strokeW)
                )
                drawCircle(
                    color = Color.White,
                    radius = size.width * 0.14f,
                    center = Offset(size.width * 0.50f, size.height * 0.50f),
                    style = Stroke(width = strokeW)
                )
                drawCircle(
                    color = Color.White,
                    radius = size.width * 0.045f,
                    center = Offset(size.width * 0.68f, size.height * 0.32f)
                )
            }

            SocialBrandType.WHATSAPP -> {
                drawCircle(color = Color(0xFF25D366))
                val strokeW = size.width * 0.09f
                drawCircle(
                    color = Color.White,
                    radius = size.width * 0.27f,
                    center = Offset(size.width * 0.50f, size.height * 0.48f),
                    style = Stroke(width = strokeW)
                )
                val tail = Path().apply {
                    moveTo(size.width * 0.34f, size.height * 0.68f)
                    lineTo(size.width * 0.23f, size.height * 0.80f)
                    lineTo(size.width * 0.44f, size.height * 0.74f)
                    close()
                }
                drawPath(tail, color = Color.White)
                drawLine(
                    color = Color.White,
                    start = Offset(size.width * 0.40f, size.height * 0.40f),
                    end = Offset(size.width * 0.60f, size.height * 0.58f),
                    strokeWidth = strokeW * 1.05f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun BiographyScreen(
    biography: BiographyEntity?,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onAdminEditBiography: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val title = biography?.title?.ifBlank { strings.whoIsPrabhu } ?: strings.whoIsPrabhu
    val portraitUri = biography?.portraitUri?.ifBlank { "drawable://app_icon_portrait" }
        ?: "drawable://app_icon_portrait"
    val blocks = remember(biography?.content) {
        BiographyContentCodec.parse(biography?.content.orEmpty())
    }

    LazyColumn(
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = 148.dp),
        modifier = modifier
            .fillMaxSize()
            .animateContentSize()
            .testTag("biography_screen")
    ) {
        item(key = "bio_topbar", contentType = "header") {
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onAdminEditBiography,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bio_admin_edit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editBiography,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Ultra-HD portrait display (preserves aspect ratio & full quality, zero cropping/compression)
        item(key = "bio_portrait", contentType = "portrait") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                CoverArtwork(
                    coverUri = portraitUri,
                    contentDescription = strings.splashName,
                    shape = RoundedCornerShape(24.dp),
                    transparentBackground = true,
                    originalSize = true,
                    preserveAspectRatio = true,
                    showAdminEditOverlay = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 500.dp)
                        .testTag("biography_portrait_image")
                )
            }
        }

        items(
            items = blocks.indices.toList(),
            key = { idx -> "bio_block_${blocks[idx].id}_$idx" },
            contentType = { idx -> blocks[idx].type }
        ) { idx ->
            val block = blocks[idx]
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
                    val isIntroLead = idx == 0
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
    }
}

private enum class LibrarySubView {
    HUB,
    FAVOURITE_KIRTANS,
    FAVOURITE_KATHAS,
    FAVOURITE_PLAYLISTS,
    KIRTAN_PLAYLISTS,
    KATHA_PLAYLISTS
}

@Composable
private fun LibraryHubScreen(
    uiState: RevolutionUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onPlayTrack: (AudioTrackEntity, List<AudioTrackEntity>) -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onCreateUserPlaylist: (AudioType) -> Unit,
    onRenameUserPlaylist: (UserPlaylistEntity) -> Unit,
    onDeleteUserPlaylist: (UserPlaylistEntity) -> Unit,
    onManagePlaylistTracks: (UserPlaylistEntity) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    onToggleFavoriteCategory: (CategoryEntity) -> Unit,
    onToggleFavoriteUserPlaylist: (UserPlaylistEntity) -> Unit,
    onDownloadPlaylistTracks: (List<AudioTrackEntity>) -> Unit,
    onOpenFavoriteCategory: (CategoryEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subView by remember { mutableStateOf(LibrarySubView.HUB) }
    var selectedPlaylist by remember { mutableStateOf<UserPlaylistEntity?>(null) }

    val playlistTrackCounts = remember(uiState.playlistCrossRefs) {
        uiState.playlistCrossRefs.groupingBy { it.playlistId }.eachCount()
    }

    // Playlist Detail View
    selectedPlaylist?.let { rawPl ->
        val currentPlaylist = uiState.userPlaylists.firstOrNull { it.id == rawPl.id }
        if (currentPlaylist == null) {
            selectedPlaylist = null
        } else {
            UserPlaylistDetailScreen(
                playlist = currentPlaylist,
                uiState = uiState,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { selectedPlaylist = null },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onToggleDownload = onToggleDownload,
                onMarkPlayed = onMarkPlayed,
                onShare = onShare,
                onRenameTrack = onRenameTrack,
                onChangeTrackCover = onChangeTrackCover,
                onDeleteTrack = onDeleteTrack,
                onToggleFavoriteUserPlaylist = { onToggleFavoriteUserPlaylist(currentPlaylist) },
                onSavePlaylist = { onShowMessage(strings.playlistAlreadySavedMessage) },
                onDownloadPlaylistTracks = onDownloadPlaylistTracks,
                onManagePlaylistTracks = { onManagePlaylistTracks(currentPlaylist) },
                onRenameUserPlaylist = { onRenameUserPlaylist(currentPlaylist) },
                onDeleteUserPlaylist = {
                    onDeleteUserPlaylist(currentPlaylist)
                    selectedPlaylist = null
                },
                onRemoveTrackFromPlaylist = { trackId ->
                    onRemoveTrackFromPlaylist(currentPlaylist.id, trackId)
                },
                modifier = modifier
            )
            return
        }
    }

    when (subView) {
        LibrarySubView.FAVOURITE_KIRTANS -> {
            TrackCollectionSubscreen(
                title = strings.favouriteKirtans,
                emptyMessage = strings.noFavouriteKirtansYet,
                tracks = uiState.favoriteKirtans,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { subView = LibrarySubView.HUB },
                onPlayTrack = onPlayTrack,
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

        LibrarySubView.FAVOURITE_KATHAS -> {
            TrackCollectionSubscreen(
                title = strings.favouriteKathas,
                emptyMessage = strings.noFavouriteKathasYet,
                tracks = uiState.favoriteKathas,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { subView = LibrarySubView.HUB },
                onPlayTrack = onPlayTrack,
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

        LibrarySubView.FAVOURITE_PLAYLISTS -> {
            BackHandler { subView = LibrarySubView.HUB }
            FavoriteCollectionsListScreen(
                uiState = uiState,
                strings = strings,
                onBack = { subView = LibrarySubView.HUB },
                onOpenCategory = onOpenFavoriteCategory,
                onToggleFavoriteCategory = onToggleFavoriteCategory,
                onOpenUserPlaylist = { selectedPlaylist = it },
                onToggleFavoriteUserPlaylist = onToggleFavoriteUserPlaylist,
                modifier = modifier
            )
            return
        }

        LibrarySubView.KIRTAN_PLAYLISTS -> {
            BackHandler { subView = LibrarySubView.HUB }
            UserPlaylistsTypeScreen(
                title = strings.kirtanPlaylists,
                emptyMessage = strings.noKirtanPlaylistsYet,
                playlists = uiState.kirtanPlaylists,
                favoritePlaylistIds = uiState.favoriteUserPlaylistIds,
                playlistTrackCounts = playlistTrackCounts,
                strings = strings,
                onBack = { subView = LibrarySubView.HUB },
                onCreatePlaylist = { onCreateUserPlaylist(AudioType.KIRTAN) },
                onOpenPlaylist = { selectedPlaylist = it },
                onRenamePlaylist = onRenameUserPlaylist,
                onDeletePlaylist = onDeleteUserPlaylist,
                modifier = modifier
            )
            return
        }

        LibrarySubView.KATHA_PLAYLISTS -> {
            BackHandler { subView = LibrarySubView.HUB }
            UserPlaylistsTypeScreen(
                title = strings.kathaPlaylists,
                emptyMessage = strings.noKathaPlaylistsYet,
                playlists = uiState.kathaPlaylists,
                favoritePlaylistIds = uiState.favoriteUserPlaylistIds,
                playlistTrackCounts = playlistTrackCounts,
                strings = strings,
                onBack = { subView = LibrarySubView.HUB },
                onCreatePlaylist = { onCreateUserPlaylist(AudioType.LECTURE) },
                onOpenPlaylist = { selectedPlaylist = it },
                onRenamePlaylist = onRenameUserPlaylist,
                onDeletePlaylist = onDeleteUserPlaylist,
                modifier = modifier
            )
            return
        }

        LibrarySubView.HUB -> {
            BackHandler(onBack = onBack)
            val favCollectionsCount = uiState.favoriteCategories.size + uiState.favoritePlaylists.size
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = modifier
                    .fillMaxSize()
                    .testTag("library_hub_screen")
            ) {
                item(key = "lib_top", contentType = "header") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = strings.libraryTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // Section A: Your Favourites
                item(key = "lib_fav_header", contentType = "section_label") {
                    Text(
                        text = strings.yourFavourites,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }

                item(key = "lib_fav_kirtans", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Rounded.MusicNote,
                        title = strings.favouriteKirtans,
                        badge = uiState.favoriteKirtans.size.toString(),
                        onClick = { subView = LibrarySubView.FAVOURITE_KIRTANS },
                        testTag = "library_favourite_kirtans"
                    )
                }

                item(key = "lib_fav_kathas", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Rounded.Mic,
                        title = strings.favouriteKathas,
                        badge = uiState.favoriteKathas.size.toString(),
                        onClick = { subView = LibrarySubView.FAVOURITE_KATHAS },
                        testTag = "library_favourite_kathas"
                    )
                }

                item(key = "lib_fav_playlists", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Filled.Favorite,
                        title = strings.favouritePlaylistsAndCategories,
                        badge = favCollectionsCount.toString(),
                        onClick = { subView = LibrarySubView.FAVOURITE_PLAYLISTS },
                        testTag = "library_favourite_playlists"
                    )
                }

                item(key = "lib_divider", contentType = "divider") {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                }

                // Section B: Your Playlists
                item(key = "lib_pl_header", contentType = "section_label") {
                    Text(
                        text = strings.yourPlaylists,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                item(key = "lib_pl_kirtans", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Rounded.MusicNote,
                        title = strings.kirtanPlaylists,
                        badge = uiState.kirtanPlaylists.size.toString(),
                        onClick = { subView = LibrarySubView.KIRTAN_PLAYLISTS },
                        testTag = "library_kirtan_playlists"
                    )
                }

                item(key = "lib_pl_kathas", contentType = "menu_item") {
                    MoreMenuCard(
                        icon = Icons.Rounded.Mic,
                        title = strings.kathaPlaylists,
                        badge = uiState.kathaPlaylists.size.toString(),
                        onClick = { subView = LibrarySubView.KATHA_PLAYLISTS },
                        testTag = "library_katha_playlists"
                    )
                }
            }
        }
    }
}

@Composable
private fun UserPlaylistDetailScreen(
    playlist: UserPlaylistEntity,
    uiState: RevolutionUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onPlayTrack: (AudioTrackEntity, List<AudioTrackEntity>) -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onToggleFavoriteUserPlaylist: () -> Unit,
    onSavePlaylist: () -> Unit,
    onDownloadPlaylistTracks: (List<AudioTrackEntity>) -> Unit,
    onManagePlaylistTracks: () -> Unit,
    onRenameUserPlaylist: () -> Unit,
    onDeleteUserPlaylist: () -> Unit,
    onRemoveTrackFromPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val playlistTracks = remember(uiState.playlistCrossRefs, uiState.allTracks, playlist.id) {
        val trackIds = uiState.playlistCrossRefs
            .filter { it.playlistId == playlist.id }
            .mapTo(HashSet()) { it.trackId }
        uiState.allTracks.filter { it.id in trackIds }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 148.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("user_playlist_detail")
    ) {
        item(key = "upl_header", contentType = "header") {
            val typeBadge = if (playlist.audioType == AudioType.KIRTAN) {
                strings.kirtanSingular
            } else {
                strings.lectureSingular
            }
            PlaylistDetailHeader(
                title = playlist.name,
                description = "",
                coverUri = playlist.coverUri,
                badgeLabel = typeBadge,
                tracks = playlistTracks,
                isFavorite = playlist.id in uiState.favoriteUserPlaylistIds,
                isSavedInLibrary = true,
                strings = strings,
                onBack = onBack,
                onToggleFavorite = onToggleFavoriteUserPlaylist,
                onSavePlaylist = onSavePlaylist,
                onDownloadPlaylist = { onDownloadPlaylistTracks(playlistTracks) },
                onPlayAll = {
                    if (playlistTracks.isNotEmpty()) {
                        onPlayTrack(playlistTracks.first(), playlistTracks)
                    }
                },
                onShuffleAll = {
                    if (playlistTracks.isNotEmpty()) {
                        val shuffled = playlistTracks.shuffled()
                        onPlayTrack(shuffled.first(), shuffled)
                    }
                },
                extraTopActions = {
                    IconButton(
                        onClick = onManagePlaylistTracks,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = strings.managePlaylistTracks
                        )
                    }
                    IconButton(
                        onClick = onRenameUserPlaylist,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.rename
                        )
                    }
                    IconButton(
                        onClick = onDeleteUserPlaylist,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                secondaryAction = {
                    OutlinedButton(
                        onClick = onManagePlaylistTracks,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.managePlaylistTracks,
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }

        if (playlistTracks.isEmpty()) {
            item(key = "upl_empty", contentType = "empty") {
                EmptyCatalogMessage(strings.noTracksHere)
            }
        } else {
            item(key = "upl_divider", contentType = "divider") {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
            items(
                items = playlistTracks,
                key = { "pl_${playlist.id}_${it.id}" },
                contentType = { "playlist_track_row" }
            ) { track ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    TrackRow(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying,
                        isAdminUnlocked = isAdmin,
                        strings = strings,
                        onPlay = { onPlayTrack(track, playlistTracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onToggleDownload = { onToggleDownload(track) },
                        onMarkPlayed = { onMarkPlayed(track) },
                        onShare = { onShare(track) },
                        onAdminRename = { onRenameTrack(track) },
                        onAdminChangeCover = { onChangeTrackCover(track) },
                        onAdminDelete = { onDeleteTrack(track) },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onRemoveTrackFromPlaylist(track.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavouritesHubSubscreen(
    uiState: RevolutionUiState,
    currentTrackId: String?,
    isPlaying: Boolean,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onPlayTrack: (AudioTrackEntity, List<AudioTrackEntity>) -> Unit,
    onToggleFavorite: (AudioTrackEntity) -> Unit,
    onToggleDownload: (AudioTrackEntity) -> Unit,
    onMarkPlayed: (AudioTrackEntity) -> Unit,
    onShare: (AudioTrackEntity) -> Unit,
    onRenameTrack: (AudioTrackEntity) -> Unit,
    onChangeTrackCover: (AudioTrackEntity) -> Unit,
    onDeleteTrack: (AudioTrackEntity) -> Unit,
    onToggleFavoriteCategory: (CategoryEntity) -> Unit,
    onToggleFavoriteUserPlaylist: (UserPlaylistEntity) -> Unit,
    onDownloadPlaylistTracks: (List<AudioTrackEntity>) -> Unit,
    onOpenFavoriteCategory: (CategoryEntity) -> Unit,
    onRenameUserPlaylist: (UserPlaylistEntity) -> Unit,
    onDeleteUserPlaylist: (UserPlaylistEntity) -> Unit,
    onManagePlaylistTracks: (UserPlaylistEntity) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFavPlaylist by remember { mutableStateOf<UserPlaylistEntity?>(null) }

    selectedFavPlaylist?.let { rawPl ->
        val currentPlaylist = uiState.userPlaylists.firstOrNull { it.id == rawPl.id }
        if (currentPlaylist == null) {
            selectedFavPlaylist = null
        } else {
            UserPlaylistDetailScreen(
                playlist = currentPlaylist,
                uiState = uiState,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                isAdmin = isAdmin,
                strings = strings,
                onBack = { selectedFavPlaylist = null },
                onPlayTrack = onPlayTrack,
                onToggleFavorite = onToggleFavorite,
                onToggleDownload = onToggleDownload,
                onMarkPlayed = onMarkPlayed,
                onShare = onShare,
                onRenameTrack = onRenameTrack,
                onChangeTrackCover = onChangeTrackCover,
                onDeleteTrack = onDeleteTrack,
                onToggleFavoriteUserPlaylist = { onToggleFavoriteUserPlaylist(currentPlaylist) },
                onSavePlaylist = { onShowMessage(strings.playlistAlreadySavedMessage) },
                onDownloadPlaylistTracks = onDownloadPlaylistTracks,
                onManagePlaylistTracks = { onManagePlaylistTracks(currentPlaylist) },
                onRenameUserPlaylist = { onRenameUserPlaylist(currentPlaylist) },
                onDeleteUserPlaylist = {
                    onDeleteUserPlaylist(currentPlaylist)
                    selectedFavPlaylist = null
                },
                onRemoveTrackFromPlaylist = { trackId ->
                    onRemoveTrackFromPlaylist(currentPlaylist.id, trackId)
                },
                modifier = modifier
            )
            return
        }
    }

    BackHandler(onBack = onBack)

    val playlistTrackCounts = remember(uiState.playlistCrossRefs) {
        uiState.playlistCrossRefs.groupingBy { it.playlistId }.eachCount()
    }
    val categoryTrackCounts = remember(uiState.favoriteCategories, uiState.allTracks) {
        uiState.favoriteCategories.associate { cat ->
            cat.id to uiState.allTracks.count {
                it.audioType == cat.audioType &&
                    (it.categoryId == cat.id || it.collectionName.equals(cat.name, ignoreCase = true))
            }
        }
    }

    val hasFavCollections = uiState.favoriteCategories.isNotEmpty() || uiState.favoritePlaylists.isNotEmpty()
    val hasFavTracks = uiState.favorites.isNotEmpty()

    LazyColumn(
        contentPadding = PaddingValues(bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("favourites_screen")
    ) {
        item(key = "fav_top_header", contentType = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = strings.favourites,
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!hasFavCollections && !hasFavTracks) {
            item(key = "fav_all_empty", contentType = "empty") {
                EmptyCatalogMessage(strings.emptyFavourites)
            }
        } else {
            if (hasFavCollections) {
                item(key = "fav_collections_title", contentType = "section_label") {
                    Text(
                        text = strings.favouritePlaylistsAndCategories,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }

                items(
                    items = uiState.favoriteCategories,
                    key = { "fav_cat_${it.id}" },
                    contentType = { "fav_collection_tile" }
                ) { cat ->
                    val typeLabel = if (cat.audioType == AudioType.KIRTAN) {
                        strings.kirtanSingular
                    } else {
                        strings.lectureSingular
                    }
                    val count = categoryTrackCounts[cat.id] ?: 0
                    FavoriteCollectionTile(
                        title = cat.name,
                        subtitle = "$typeLabel • $count ${strings.episodesLabel}",
                        coverUri = cat.coverUri,
                        strings = strings,
                        onClick = { onOpenFavoriteCategory(cat) },
                        onUnfavorite = { onToggleFavoriteCategory(cat) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                items(
                    items = uiState.favoritePlaylists,
                    key = { "fav_pl_${it.id}" },
                    contentType = { "fav_collection_tile" }
                ) { pl ->
                    val typeLabel = if (pl.audioType == AudioType.KIRTAN) {
                        strings.kirtanSingular
                    } else {
                        strings.lectureSingular
                    }
                    val count = playlistTrackCounts[pl.id] ?: 0
                    FavoriteCollectionTile(
                        title = pl.name,
                        subtitle = "$typeLabel • $count ${strings.episodesLabel}",
                        coverUri = pl.coverUri,
                        strings = strings,
                        onClick = { selectedFavPlaylist = pl },
                        onUnfavorite = { onToggleFavoriteUserPlaylist(pl) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (hasFavTracks) {
                if (hasFavCollections) {
                    item(key = "fav_tracks_title", contentType = "section_label") {
                        Text(
                            text = "${strings.kirtanSingular} & ${strings.lectureSingular}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 2.dp)
                        )
                    }
                }
                items(
                    items = uiState.favorites,
                    key = { "fav_trk_${it.id}" },
                    contentType = { "track_row" }
                ) { track ->
                    TrackRow(
                        track = track,
                        isCurrent = currentTrackId == track.id,
                        isPlaying = isPlaying,
                        isAdminUnlocked = isAdmin,
                        strings = strings,
                        onPlay = { onPlayTrack(track, uiState.favorites) },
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
}

@Composable
private fun FavoriteCollectionsListScreen(
    uiState: RevolutionUiState,
    strings: AppStrings,
    onBack: () -> Unit,
    onOpenCategory: (CategoryEntity) -> Unit,
    onToggleFavoriteCategory: (CategoryEntity) -> Unit,
    onOpenUserPlaylist: (UserPlaylistEntity) -> Unit,
    onToggleFavoriteUserPlaylist: (UserPlaylistEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val playlistTrackCounts = remember(uiState.playlistCrossRefs) {
        uiState.playlistCrossRefs.groupingBy { it.playlistId }.eachCount()
    }
    val categoryTrackCounts = remember(uiState.favoriteCategories, uiState.allTracks) {
        uiState.favoriteCategories.associate { cat ->
            cat.id to uiState.allTracks.count {
                it.audioType == cat.audioType &&
                    (it.categoryId == cat.id || it.collectionName.equals(cat.name, ignoreCase = true))
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("favourite_collections_screen")
    ) {
        item(key = "fav_col_header", contentType = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = strings.favouritePlaylistsAndCategories,
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (uiState.favoriteCategories.isEmpty() && uiState.favoritePlaylists.isEmpty()) {
            item(key = "fav_col_empty", contentType = "empty") {
                EmptyCatalogMessage(strings.noFavouritePlaylistsYet)
            }
        } else {
            items(
                items = uiState.favoriteCategories,
                key = { "lib_fav_cat_${it.id}" },
                contentType = { "fav_collection_tile" }
            ) { cat ->
                val typeLabel = if (cat.audioType == AudioType.KIRTAN) {
                    strings.kirtanSingular
                } else {
                    strings.lectureSingular
                }
                val count = categoryTrackCounts[cat.id] ?: 0
                FavoriteCollectionTile(
                    title = cat.name,
                    subtitle = "$typeLabel • $count ${strings.episodesLabel}",
                    coverUri = cat.coverUri,
                    strings = strings,
                    onClick = { onOpenCategory(cat) },
                    onUnfavorite = { onToggleFavoriteCategory(cat) }
                )
            }
            items(
                items = uiState.favoritePlaylists,
                key = { "lib_fav_pl_${it.id}" },
                contentType = { "fav_collection_tile" }
            ) { pl ->
                val typeLabel = if (pl.audioType == AudioType.KIRTAN) {
                    strings.kirtanSingular
                } else {
                    strings.lectureSingular
                }
                val count = playlistTrackCounts[pl.id] ?: 0
                FavoriteCollectionTile(
                    title = pl.name,
                    subtitle = "$typeLabel • $count ${strings.episodesLabel}",
                    coverUri = pl.coverUri,
                    strings = strings,
                    onClick = { onOpenUserPlaylist(pl) },
                    onUnfavorite = { onToggleFavoriteUserPlaylist(pl) }
                )
            }
        }
    }
}

@Composable
private fun FavoriteCollectionTile(
    title: String,
    subtitle: String,
    coverUri: String,
    strings: AppStrings,
    onClick: () -> Unit,
    onUnfavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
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
                contentDescription = title,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(62.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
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
            IconButton(
                onClick = onUnfavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = strings.removeFromFavourites,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun UserPlaylistsTypeScreen(
    title: String,
    emptyMessage: String,
    playlists: List<UserPlaylistEntity>,
    favoritePlaylistIds: Set<String>,
    playlistTrackCounts: Map<String, Int>,
    strings: AppStrings,
    onBack: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (UserPlaylistEntity) -> Unit,
    onRenamePlaylist: (UserPlaylistEntity) -> Unit,
    onDeletePlaylist: (UserPlaylistEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "upl_type_header", contentType = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item(key = "upl_create_btn", contentType = "action") {
            Button(
                onClick = onCreatePlaylist,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_create_playlist_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.createPlaylist)
            }
        }

        if (playlists.isEmpty()) {
            item(key = "upl_type_empty", contentType = "empty") {
                EmptyCatalogMessage(emptyMessage)
            }
        } else {
            items(
                items = playlists,
                key = { it.id },
                contentType = { "user_playlist_tile" }
            ) { pl ->
                val count = playlistTrackCounts[pl.id] ?: 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenPlaylist(pl) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        CoverArtwork(
                            coverUri = pl.coverUri,
                            contentDescription = pl.name,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(62.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$count ${strings.episodesLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pl.id in favoritePlaylistIds) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = strings.favourites,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(18.dp)
                            )
                        }
                        IconButton(onClick = { onRenamePlaylist(pl) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.rename)
                        }
                        IconButton(onClick = { onDeletePlaylist(pl) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = strings.delete,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreMenuCard(
    icon: ImageVector,
    title: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badge.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TrackCollectionSubscreen(
    title: String,
    emptyMessage: String,
    tracks: List<AudioTrackEntity>,
    headerNote: String? = null,
    footerNote: String? = null,
    supportsMultiSelectDelete: Boolean = false,
    confirmDeleteTitle: String = "",
    confirmDeleteMessage: (Int) -> String = { "" },
    onDeleteSelected: ((List<String>) -> Unit)? = null,
    currentTrackId: String?,
    isPlaying: Boolean,
    isAdmin: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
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
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    val availableIds = remember(tracks) { tracks.mapTo(HashSet()) { it.id } }
    val validSelectedIds = remember(selectedIds, availableIds) {
        selectedIds.filterTo(HashSet()) { it in availableIds }
    }
    val allSelected = tracks.isNotEmpty() && validSelectedIds.size == tracks.size

    fun exitSelectionMode() {
        selectionMode = false
        selectedIds = emptySet()
        showConfirmDelete = false
    }

    fun toggleTrackSelection(id: String) {
        val next = if (id in validSelectedIds) validSelectedIds - id else validSelectedIds + id
        selectedIds = next
        if (next.isEmpty()) {
            selectionMode = false
        }
    }

    BackHandler {
        if (selectionMode) exitSelectionMode() else onBack()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                if (selectionMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = { exitSelectionMode() }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                        }
                        Text(
                            text = strings.selectedCountLabel(validSelectedIds.size),
                            style = MaterialTheme.typography.titleLarge,
                            softWrap = true,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                    }
                    TextButton(
                        onClick = {
                            selectedIds = if (allSelected) {
                                emptySet()
                            } else {
                                tracks.mapTo(HashSet()) { it.id }
                            }
                        },
                        modifier = Modifier.testTag("select_all_button")
                    ) {
                        Text(
                            text = if (allSelected) strings.deselectAll else strings.selectAll,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (headerNote != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = headerNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (tracks.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    EmptyCatalogMessage(emptyMessage)
                }
                if (footerNote != null) {
                    HistoryRetentionFooterBanner(
                        note = footerNote,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 108.dp)
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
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
                            isSelectionMode = supportsMultiSelectDelete && selectionMode,
                            isSelected = track.id in validSelectedIds,
                            onLongPress = if (supportsMultiSelectDelete) {
                                {
                                    selectionMode = true
                                    selectedIds = validSelectedIds + track.id
                                }
                            } else null,
                            onToggleSelect = if (supportsMultiSelectDelete) {
                                { toggleTrackSelection(track.id) }
                            } else null,
                            onPlay = { onPlayTrack(track, tracks) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onToggleDownload = { onToggleDownload(track) },
                            onMarkPlayed = { onMarkPlayed(track) },
                            onShare = { onShare(track) },
                            onAdminRename = { onRenameTrack(track) },
                            onAdminChangeCover = { onChangeTrackCover(track) },
                            onAdminDelete = { onDeleteTrack(track) }
                        )
                    }

                    if (footerNote != null) {
                        item(key = "history_retention_footer", contentType = "footer") {
                            HistoryRetentionFooterBanner(
                                note = footerNote,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Red bottom Delete action bar during selection mode
        AnimatedVisibility(
            visible = supportsMultiSelectDelete && selectionMode && validSelectedIds.isNotEmpty(),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Button(
                onClick = { showConfirmDelete = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("selection_delete_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${strings.deleteSelected} (${validSelectedIds.size})",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showConfirmDelete && onDeleteSelected != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text(confirmDeleteTitle) },
            text = { Text(confirmDeleteMessage(validSelectedIds.size)) },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = validSelectedIds.toList()
                        exitSelectionMode()
                        onDeleteSelected(toDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(strings.deleteSelected)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun HistoryRetentionFooterBanner(
    note: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = note,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("history_retention_notice")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSubscreen(
    uiState: RevolutionUiState,
    strings: AppStrings,
    onBack: () -> Unit,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onClearStreamCache: () -> Unit,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onUpdateAdminPin: (String) -> Unit,
    onAdminUploadAudio: (AudioType) -> Unit,
    onAdminAddCategory: (AudioType, CategoryKind) -> Unit,
    onAdminUploadPhoto: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var pinInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    val isAdmin = uiState.preferences.isAdminUnlocked

    val cacheMb = remember(uiState.cacheSizeBytes) {
        String.format("%.1f MB", uiState.cacheSizeBytes / (1024f * 1024f))
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen")
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = strings.settings,
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Theme Mode
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.themeTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            AppThemeMode.DARK to strings.themeDark,
                            AppThemeMode.LIGHT to strings.themeLight,
                            AppThemeMode.SYSTEM to strings.themeSystem
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = uiState.preferences.themeMode == mode,
                                onClick = { onSetTheme(mode) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name}")
                            )
                        }
                    }
                }
            }
        }

        // Language
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.language, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = uiState.preferences.language == lang,
                                onClick = { onSetLanguage(lang) },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                }
            }
        }

        // Internal Audio Cache
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = strings.cacheUsageLabel(cacheMb),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = strings.offlinePrivacyNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onClearStreamCache) {
                        Text(strings.clearStreamCache)
                    }
                }
            }
        }

        // Admin Studio
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_studio_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.adminStudio, style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        text = strings.adminOnlyNotice,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!isAdmin) {
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { pinInput = it },
                            label = { Text(strings.enterAdminPin) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pin_input")
                        )
                        Button(
                            onClick = {
                                if (onUnlockAdmin(pinInput)) {
                                    pinInput = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unlock_admin_button")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.unlockAdmin)
                        }
                    } else {
                        Text(
                            text = strings.adminUnlockedBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Button(
                            onClick = onOpenAdminConsole,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.adminStudio)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max)
                        ) {
                            Button(
                                onClick = { onAdminUploadAudio(AudioType.KIRTAN) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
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
                            Button(
                                onClick = onAdminUploadPhoto,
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
                        }

                        OutlinedButton(
                            onClick = { onAdminAddCategory(AudioType.KIRTAN, CategoryKind.CATEGORY) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.addCategory)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                onClick = {
                                    if (newPinInput.isNotBlank()) {
                                        onUpdateAdminPin(newPinInput)
                                        newPinInput = ""
                                    }
                                }
                            ) {
                                Text(strings.save)
                            }
                        }

                        OutlinedButton(
                            onClick = onLockAdmin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.lockAdmin)
                        }
                    }
                }
            }
        }

        // No account disclaimer
        item {
            Text(
                text = strings.noAccountNotice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
