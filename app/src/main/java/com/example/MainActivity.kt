package com.example

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.data.local.HomeSectionEntity
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.data.local.UserPlaylistEntity
import com.example.ui.RevolutionViewModel
import com.example.ui.components.AnimatedBottomNavBar
import com.example.ui.components.MainTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SplashScreen
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AddCategoryDialog
import com.example.ui.screens.AddToPlaylistDialog
import com.example.ui.screens.AudioPlayerSheet
import com.example.ui.screens.BiographyEditorDialog
import com.example.ui.screens.CreateTypedPlaylistDialog
import com.example.ui.screens.EditHomeSectionDialog
import com.example.ui.screens.EditSocialAndSupportDialog
import com.example.ui.screens.EditSupportEmailDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryCatalogScreen
import com.example.ui.screens.ManagePlaylistTracksDialog
import com.example.ui.screens.MoreDestination
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.RenameDialog
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.StructuredPageEditorDialog
import com.example.ui.screens.UploadAudioDialog
import com.example.ui.screens.UploadPhotoDialog
import com.example.ui.theme.RevolutionTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RevolutionRootApp()
        }
    }
}

private sealed interface CoverEditTarget {
    data class Track(val entity: AudioTrackEntity) : CoverEditTarget
    data class Category(val entity: CategoryEntity) : CoverEditTarget
    data class Section(val entity: HomeSectionEntity) : CoverEditTarget
    data class Photo(val entity: PhotoItemEntity) : CoverEditTarget
}

@Composable
fun RevolutionRootApp(
    viewModel: RevolutionViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isHomeRefreshing by viewModel.isHomeRefreshing.collectAsStateWithLifecycle()
    val currentTrackId by remember(viewModel) {
        viewModel.playbackState.map { it.currentTrackId }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = null)
    val isPlaying by remember(viewModel) {
        viewModel.playbackState.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val strings = remember(uiState.preferences.language) {
        stringsFor(uiState.preferences.language)
    }

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var moreDestination by remember { mutableStateOf(MoreDestination.MENU) }
    var selectedKirtanCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var selectedLectureCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = !showSplash && !showFullPlayer) {
        showExitConfirmDialog = true
    }

    // Dialog states
    var editingHomeSection by remember { mutableStateOf<HomeSectionEntity?>(null) }
    var uploadAudioInitialType by remember { mutableStateOf<AudioType?>(null) }
    var addCategoryInitial by remember { mutableStateOf<Pair<AudioType, CategoryKind>?>(null) }
    var renamingTrack by remember { mutableStateOf<AudioTrackEntity?>(null) }
    var renamingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var playlistTargetTrack by remember { mutableStateOf<AudioTrackEntity?>(null) }
    var createTypedPlaylistInitial by remember { mutableStateOf<AudioType?>(null) }
    var renamingUserPlaylist by remember { mutableStateOf<UserPlaylistEntity?>(null) }
    var managingTracksPlaylist by remember { mutableStateOf<UserPlaylistEntity?>(null) }
    var showEditBiographyDialog by remember { mutableStateOf(false) }
    var showEditAboutUsDialog by remember { mutableStateOf(false) }
    var showEditPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showEditSocialSupportDialog by remember { mutableStateOf(false) }
    var showEditSupportEmailDialog by remember { mutableStateOf(false) }
    var showUploadPhotoDialog by remember { mutableStateOf(false) }
    var showAddPhotoCategoryDialog by remember { mutableStateOf(false) }
    var renamingPhotoCategory by remember { mutableStateOf<PhotoCategoryEntity?>(null) }
    var renamingPhoto by remember { mutableStateOf<PhotoItemEntity?>(null) }
    var pendingCoverTarget by remember { mutableStateOf<CoverEditTarget?>(null) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingCoverTarget
        pendingCoverTarget = null
        if (uri != null && target != null) {
            when (target) {
                is CoverEditTarget.Track -> viewModel.updateTrackCover(target.entity.id, uri)
                is CoverEditTarget.Category -> viewModel.updateCategoryCover(target.entity.id, uri)
                is CoverEditTarget.Section -> viewModel.updateHomeSectionCover(target.entity, uri)
                is CoverEditTarget.Photo -> viewModel.updatePhotoImage(target.entity.id, uri)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* playback works regardless; notification shows if granted */ }

    var askedNotificationPermission by remember { mutableStateOf(false) }
    fun ensureNotificationPermission() {
        if (!askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotificationPermission = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val currentTrack = remember(currentTrackId, uiState.tracksById) {
        currentTrackId?.let { uiState.tracksById[it] }
    }

    RevolutionTheme(themeMode = uiState.preferences.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showSplash) {
                SplashScreen(
                    title = uiState.preferences.splashTitle,
                    onFinished = { showSplash = false }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 720.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (!useNavRail) {
                                Column {
                                    if (currentTrack != null) {
                                        MiniPlayerBarContainer(
                                            track = currentTrack,
                                            viewModel = viewModel,
                                            onOpenPlayer = { showFullPlayer = true }
                                        )
                                    }
                                    AnimatedBottomNavBar(
                                        currentTab = currentTab,
                                        strings = strings,
                                        onSelectTab = { tab ->
                                            currentTab = tab
                                            if (tab == MainTab.MORE && moreDestination != MoreDestination.MENU) {
                                                moreDestination = MoreDestination.MENU
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            if (useNavRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    listOf(
                                        Triple(MainTab.HOME, strings.navHome, Icons.Filled.Home),
                                        Triple(MainTab.KIRTAN, strings.navKirtans, Icons.Filled.MusicNote),
                                        Triple(MainTab.LECTURE, strings.navLectures, Icons.Filled.Mic),
                                        Triple(MainTab.SEARCH, strings.navSearch, Icons.Filled.Search),
                                        Triple(MainTab.MORE, strings.navMore, Icons.Filled.GridView)
                                    ).forEach { (tab, label, icon) ->
                                        NavigationRailItem(
                                            selected = currentTab == tab,
                                            onClick = {
                                                currentTab = tab
                                                if (tab == MainTab.MORE && moreDestination != MoreDestination.MENU) {
                                                    moreDestination = MoreDestination.MENU
                                                }
                                            },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = {
                                                Text(
                                                    text = label,
                                                    textAlign = TextAlign.Center,
                                                    softWrap = true,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                                    label = "main_tab_content"
                                ) { tab ->
                                    when (tab) {
                                        MainTab.HOME -> {
                                            HomeScreen(
                                                uiState = uiState,
                                                currentTrackId = currentTrackId,
                                                isPlaying = isPlaying,
                                                isRefreshing = isHomeRefreshing,
                                                onRefresh = { viewModel.refreshHomeContent() },
                                                strings = strings,
                                                onPlayTrack = { track, queue ->
                                                    ensureNotificationPermission()
                                                    viewModel.playTrack(track, queue)
                                                },
                                                onRandomKirtan = {
                                                    ensureNotificationPermission()
                                                    viewModel.playRandom(AudioType.KIRTAN)
                                                },
                                                onRandomLecture = {
                                                    ensureNotificationPermission()
                                                    viewModel.playRandom(AudioType.LECTURE)
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onToggleDownload = { viewModel.startOfflineDownload(it, strings.manageDownloadsInMore) },
                                                onMarkPlayed = { viewModel.markTrackAsPlayed(it, strings.markedPlayedMessage) },
                                                onShare = { viewModel.shareTrack(it) },
                                                onOpenCategory = { cat ->
                                                    if (cat.audioType == AudioType.KIRTAN) {
                                                        selectedKirtanCategory = cat
                                                        currentTab = MainTab.KIRTAN
                                                    } else {
                                                        selectedLectureCategory = cat
                                                        currentTab = MainTab.LECTURE
                                                    }
                                                },
                                                onEditSection = { editingHomeSection = it },
                                                onEditSectionCover = {
                                                    pendingCoverTarget = CoverEditTarget.Section(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onRenameTrack = { renamingTrack = it },
                                                onChangeTrackCover = {
                                                    pendingCoverTarget = CoverEditTarget.Track(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onDeleteTrack = { viewModel.deleteTrack(it) },
                                                onOpenAdminStudio = {
                                                    currentTab = MainTab.MORE
                                                    moreDestination = MoreDestination.ADMIN_STUDIO
                                                }
                                            )
                                        }

                                        MainTab.KIRTAN -> {
                                            LibraryCatalogScreen(
                                                audioType = AudioType.KIRTAN,
                                                uiState = uiState,
                                                currentTrackId = currentTrackId,
                                                isPlaying = isPlaying,
                                                strings = strings,
                                                selectedCategory = selectedKirtanCategory,
                                                onSelectCategory = { selectedKirtanCategory = it },
                                                onPlayTrack = { track, queue ->
                                                    ensureNotificationPermission()
                                                    viewModel.playTrack(track, queue)
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onToggleDownload = { viewModel.startOfflineDownload(it, strings.manageDownloadsInMore) },
                                                onMarkPlayed = { viewModel.markTrackAsPlayed(it, strings.markedPlayedMessage) },
                                                onShare = { viewModel.shareTrack(it) },
                                                onToggleFavoriteCategory = { viewModel.toggleFavoriteCategory(it.id) },
                                                onSaveCategoryAsPlaylist = { cat, trks ->
                                                    viewModel.saveCategoryAsPlaylist(
                                                        category = cat,
                                                        tracks = trks,
                                                        savedMsg = strings.playlistSavedMessage,
                                                        alreadySavedMsg = strings.playlistAlreadySavedMessage
                                                    )
                                                },
                                                onDownloadPlaylistTracks = { trks ->
                                                    viewModel.downloadPlaylistTracks(
                                                        tracks = trks,
                                                        startedMsg = strings.playlistDownloadStartedMessage,
                                                        alreadyDownloadedMsg = strings.playlistAlreadyDownloadedMessage,
                                                        emptyMsg = strings.noTracksHere
                                                    )
                                                },
                                                onAdminAddCategory = { t, k -> addCategoryInitial = t to k },
                                                onAdminUploadAudio = { t -> uploadAudioInitialType = t },
                                                onAdminRenameCategory = { renamingCategory = it },
                                                onAdminChangeCategoryCover = {
                                                    pendingCoverTarget = CoverEditTarget.Category(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onAdminDeleteCategory = { viewModel.deleteCategory(it.id) },
                                                onRenameTrack = { renamingTrack = it },
                                                onChangeTrackCover = {
                                                    pendingCoverTarget = CoverEditTarget.Track(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onDeleteTrack = { viewModel.deleteTrack(it) }
                                            )
                                        }

                                        MainTab.LECTURE -> {
                                            LibraryCatalogScreen(
                                                audioType = AudioType.LECTURE,
                                                uiState = uiState,
                                                currentTrackId = currentTrackId,
                                                isPlaying = isPlaying,
                                                strings = strings,
                                                selectedCategory = selectedLectureCategory,
                                                onSelectCategory = { selectedLectureCategory = it },
                                                onPlayTrack = { track, queue ->
                                                    ensureNotificationPermission()
                                                    viewModel.playTrack(track, queue)
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onToggleDownload = { viewModel.startOfflineDownload(it, strings.manageDownloadsInMore) },
                                                onMarkPlayed = { viewModel.markTrackAsPlayed(it, strings.markedPlayedMessage) },
                                                onShare = { viewModel.shareTrack(it) },
                                                onToggleFavoriteCategory = { viewModel.toggleFavoriteCategory(it.id) },
                                                onSaveCategoryAsPlaylist = { cat, trks ->
                                                    viewModel.saveCategoryAsPlaylist(
                                                        category = cat,
                                                        tracks = trks,
                                                        savedMsg = strings.playlistSavedMessage,
                                                        alreadySavedMsg = strings.playlistAlreadySavedMessage
                                                    )
                                                },
                                                onDownloadPlaylistTracks = { trks ->
                                                    viewModel.downloadPlaylistTracks(
                                                        tracks = trks,
                                                        startedMsg = strings.playlistDownloadStartedMessage,
                                                        alreadyDownloadedMsg = strings.playlistAlreadyDownloadedMessage,
                                                        emptyMsg = strings.noTracksHere
                                                    )
                                                },
                                                onAdminAddCategory = { t, k -> addCategoryInitial = t to k },
                                                onAdminUploadAudio = { t -> uploadAudioInitialType = t },
                                                onAdminRenameCategory = { renamingCategory = it },
                                                onAdminChangeCategoryCover = {
                                                    pendingCoverTarget = CoverEditTarget.Category(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onAdminDeleteCategory = { viewModel.deleteCategory(it.id) },
                                                onRenameTrack = { renamingTrack = it },
                                                onChangeTrackCover = {
                                                    pendingCoverTarget = CoverEditTarget.Track(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onDeleteTrack = { viewModel.deleteTrack(it) }
                                            )
                                        }

                                        MainTab.SEARCH -> {
                                            SearchScreen(
                                                uiState = uiState,
                                                currentTrackId = currentTrackId,
                                                isPlaying = isPlaying,
                                                strings = strings,
                                                onPlayTrack = { track, queue ->
                                                    ensureNotificationPermission()
                                                    viewModel.playTrack(track, queue)
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onToggleDownload = { viewModel.startOfflineDownload(it, strings.manageDownloadsInMore) },
                                                onMarkPlayed = { viewModel.markTrackAsPlayed(it, strings.markedPlayedMessage) },
                                                onShare = { viewModel.shareTrack(it) },
                                                onRenameTrack = { renamingTrack = it },
                                                onChangeTrackCover = {
                                                    pendingCoverTarget = CoverEditTarget.Track(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onDeleteTrack = { viewModel.deleteTrack(it) }
                                            )
                                        }

                                        MainTab.MORE -> {
                                            MoreScreen(
                                                uiState = uiState,
                                                currentTrackId = currentTrackId,
                                                isPlaying = isPlaying,
                                                strings = strings,
                                                destination = moreDestination,
                                                onNavigate = { moreDestination = it },
                                                onPlayTrack = { track, queue ->
                                                    ensureNotificationPermission()
                                                    viewModel.playTrack(track, queue)
                                                },
                                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                                onToggleDownload = { viewModel.startOfflineDownload(it, strings.manageDownloadsInMore) },
                                                onMarkPlayed = { viewModel.markTrackAsPlayed(it, strings.markedPlayedMessage) },
                                                onShare = { viewModel.shareTrack(it) },
                                                onDeleteSelectedDownloads = { ids ->
                                                    viewModel.deleteDownloads(ids, strings.downloadsDeletedMessage)
                                                },
                                                onDeleteSelectedHistory = { ids ->
                                                    viewModel.deleteHistoryItems(ids, strings.historyDeletedMessage)
                                                },
                                                onPurgeExpiredHistory = {
                                                    viewModel.purgeExpiredHistoryNow()
                                                },
                                                onSavePhotoToPhone = { photo ->
                                                    viewModel.savePhotoToPhone(
                                                        photo,
                                                        strings.photoSavedSuccess,
                                                        strings.photoAlreadySaved,
                                                        strings.photoSaveError
                                                    )
                                                },
                                                onSetTheme = { viewModel.setThemeMode(it) },
                                                onSetLanguage = { viewModel.setLanguage(it) },
                                                onClearStreamCache = {
                                                    viewModel.clearStreamCache(strings.streamCacheCleared)
                                                },
                                                onUnlockAdmin = { pin ->
                                                    viewModel.tryUnlockAdmin(pin, strings.wrongPinError)
                                                },
                                                onLockAdmin = { viewModel.lockAdmin() },
                                                onUpdateAdminPin = { viewModel.updateAdminPin(it) },
                                                onUpdateSplashTitle = { viewModel.updateSplashTitle(it) },
                                                onAdminUploadAudio = { t -> uploadAudioInitialType = t },
                                                onAdminAddCategory = { t, k -> addCategoryInitial = t to k },
                                                onAdminRenameCategory = { renamingCategory = it },
                                                onAdminUpdateCategoryCover = { id, uri -> viewModel.updateCategoryCover(id, uri) },
                                                onAdminDeleteCategory = { viewModel.deleteCategory(it.id) },
                                                onAdminEditSection = { editingHomeSection = it },
                                                onAdminUpdateSectionCover = { sec, uri -> viewModel.updateHomeSectionCover(sec, uri) },
                                                onAdminEditBiography = { showEditBiographyDialog = true },
                                                onAdminEditAboutUs = { showEditAboutUsDialog = true },
                                                onAdminEditPrivacyPolicy = { showEditPrivacyPolicyDialog = true },
                                                onAdminEditSocialAndSupport = { showEditSocialSupportDialog = true },
                                                onAdminEditSupportEmail = { showEditSupportEmailDialog = true },
                                                onAdminSetTrackFeatured = { id, feat -> viewModel.setTrackFeatured(id, feat) },
                                                onAdminMoveFeaturedTrack = { id, dir -> viewModel.moveFeaturedTrack(id, dir) },
                                                onAdminUploadPhoto = { showUploadPhotoDialog = true },
                                                onAdminAddPhotoCategory = { showAddPhotoCategoryDialog = true },
                                                onAdminRenamePhotoCategory = { renamingPhotoCategory = it },
                                                onAdminUpdatePhotoCategoryCover = { id, uri -> viewModel.updatePhotoCategoryCover(id, uri) },
                                                onAdminDeletePhotoCategory = { viewModel.deletePhotoCategory(it.id) },
                                                onAdminRenamePhoto = { renamingPhoto = it },
                                                onAdminUpdatePhotoImage = { id, uri -> viewModel.updatePhotoImage(id, uri) },
                                                onAdminReplacePhotoImage = { ph ->
                                                    pendingCoverTarget = CoverEditTarget.Photo(ph)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onAdminDeletePhoto = { viewModel.deletePhoto(it.id) },
                                                onRenameTrack = { renamingTrack = it },
                                                onToggleTrackFeatured = { trk ->
                                                    viewModel.setTrackFeatured(trk.id, !trk.isFeatured)
                                                },
                                                onUpdateTrackCover = { id, uri -> viewModel.updateTrackCover(id, uri) },
                                                onChangeTrackCover = {
                                                    pendingCoverTarget = CoverEditTarget.Track(it)
                                                    coverPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                onDeleteTrack = { viewModel.deleteTrack(it) },
                                                onCreateUserPlaylist = { audioType -> createTypedPlaylistInitial = audioType },
                                                onRenameUserPlaylist = { renamingUserPlaylist = it },
                                                onDeleteUserPlaylist = { viewModel.deleteUserPlaylist(it.id) },
                                                onManagePlaylistTracks = { managingTracksPlaylist = it },
                                                onRemoveTrackFromPlaylist = { plId, trkId ->
                                                    viewModel.removeTrackFromPlaylist(plId, trkId)
                                                },
                                                onToggleFavoriteCategory = { cat ->
                                                    viewModel.toggleFavoriteCategory(cat.id)
                                                },
                                                onToggleFavoriteUserPlaylist = { pl ->
                                                    viewModel.toggleFavoriteUserPlaylist(pl.id)
                                                },
                                                onDownloadPlaylistTracks = { trks ->
                                                    viewModel.downloadPlaylistTracks(
                                                        tracks = trks,
                                                        startedMsg = strings.playlistDownloadStartedMessage,
                                                        alreadyDownloadedMsg = strings.playlistAlreadyDownloadedMessage,
                                                        emptyMsg = strings.noTracksHere
                                                    )
                                                },
                                                onOpenFavoriteCategory = { cat ->
                                                    if (cat.audioType == AudioType.KIRTAN) {
                                                        selectedKirtanCategory = cat
                                                        currentTab = MainTab.KIRTAN
                                                    } else {
                                                        selectedLectureCategory = cat
                                                        currentTab = MainTab.LECTURE
                                                    }
                                                },
                                                onShowMessage = { msg ->
                                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                                }
                                            )
                                        }
                                    }
                                }

                                if (useNavRail && currentTrack != null) {
                                    MiniPlayerBarContainer(
                                        track = currentTrack,
                                        viewModel = viewModel,
                                        onOpenPlayer = { showFullPlayer = true },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth(0.7f)
                                            .padding(bottom = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Full-Screen Audio Player Sheet
                AnimatedVisibility(
                    visible = showFullPlayer && currentTrack != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    currentTrack?.let { track ->
                        AudioPlayerSheetContainer(
                            track = track,
                            allTracks = uiState.allTracks,
                            tracksById = uiState.tracksById,
                            viewModel = viewModel,
                            strings = strings,
                            onDismiss = { showFullPlayer = false },
                            onAddToPlaylist = { playlistTargetTrack = track }
                        )
                    }
                }
            }

            // Dialogs
            editingHomeSection?.let { sec ->
                EditHomeSectionDialog(
                    section = sec,
                    strings = strings,
                    onDismiss = { editingHomeSection = null },
                    onSaveText = { title, sub -> viewModel.updateHomeSectionTitle(sec, title, sub) },
                    onPickCover = { uri -> viewModel.updateHomeSectionCover(sec, uri) }
                )
            }

            uploadAudioInitialType?.let { type ->
                UploadAudioDialog(
                    initialType = type,
                    categories = uiState.categories,
                    strings = strings,
                    onDismiss = { uploadAudioInitialType = null },
                    onUpload = { title, t, catId, col, yr, url, audioUri, coverUri, feat ->
                        viewModel.uploadAdminAudio(title, t, catId, col, yr, url, audioUri, coverUri, feat)
                    }
                )
            }

            addCategoryInitial?.let { (type, kind) ->
                AddCategoryDialog(
                    initialType = type,
                    initialKind = kind,
                    strings = strings,
                    onDismiss = { addCategoryInitial = null },
                    onCreate = { name, t, k, desc, coverUri ->
                        viewModel.addCategory(name, t, k, desc, coverUri)
                    }
                )
            }

            renamingTrack?.let { trk ->
                RenameDialog(
                    initialName = trk.title,
                    strings = strings,
                    onDismiss = { renamingTrack = null },
                    onConfirm = { newName ->
                        viewModel.renameTrack(trk.id, newName, trk.collectionName, trk.isFeatured)
                    }
                )
            }

            renamingCategory?.let { cat ->
                RenameDialog(
                    initialName = cat.name,
                    strings = strings,
                    onDismiss = { renamingCategory = null },
                    onConfirm = { newName -> viewModel.renameCategory(cat.id, newName) }
                )
            }

            playlistTargetTrack?.let { trk ->
                AddToPlaylistDialog(
                    track = trk,
                    playlists = uiState.userPlaylists,
                    strings = strings,
                    onDismiss = { playlistTargetTrack = null },
                    onSelectPlaylist = { pl -> viewModel.addTrackToPlaylist(pl.id, trk.id) },
                    onCreatePlaylist = { name, type -> viewModel.createPlaylist(name, type) }
                )
            }

            createTypedPlaylistInitial?.let { initType ->
                CreateTypedPlaylistDialog(
                    initialType = initType,
                    strings = strings,
                    onDismiss = { createTypedPlaylistInitial = null },
                    onCreate = { name, type -> viewModel.createPlaylist(name, type) }
                )
            }

            renamingUserPlaylist?.let { pl ->
                RenameDialog(
                    initialName = pl.name,
                    strings = strings,
                    onDismiss = { renamingUserPlaylist = null },
                    onConfirm = { newName -> viewModel.renameUserPlaylist(pl.id, newName) }
                )
            }

            managingTracksPlaylist?.let { pl ->
                val currentTrackIds = remember(uiState.playlistCrossRefs, pl.id) {
                    uiState.playlistCrossRefs
                        .filter { it.playlistId == pl.id }
                        .mapTo(HashSet()) { it.trackId }
                }
                ManagePlaylistTracksDialog(
                    playlist = pl,
                    allTracks = uiState.allTracks,
                    currentTrackIds = currentTrackIds,
                    strings = strings,
                    onDismiss = { managingTracksPlaylist = null },
                    onToggleTrack = { trk, add ->
                        if (add) {
                            viewModel.addTrackToPlaylist(pl.id, trk.id)
                        } else {
                            viewModel.removeTrackFromPlaylist(pl.id, trk.id)
                        }
                    }
                )
            }

            if (showEditBiographyDialog && uiState.preferences.isAdminUnlocked) {
                val bio = uiState.biography
                BiographyEditorDialog(
                    initialTitle = bio?.title ?: strings.whoIsPrabhu,
                    initialPortraitUri = bio?.portraitUri ?: "drawable://app_icon_portrait",
                    initialContent = bio?.content.orEmpty(),
                    strings = strings,
                    onDismiss = { showEditBiographyDialog = false },
                    onSave = { title, blocks, pickedUri, processedBmp, existingUri, resetDefault ->
                        viewModel.updateBiographyStructured(
                            title = title,
                            blocks = blocks,
                            pickedPortraitUri = pickedUri,
                            processedPortraitBitmap = processedBmp,
                            existingPortraitUri = existingUri,
                            resetToDefaultPortrait = resetDefault,
                            successMsg = strings.biographyUpdatedMessage
                        )
                    }
                )
            }

            if (showEditAboutUsDialog && uiState.preferences.isAdminUnlocked) {
                val about = uiState.aboutUs
                StructuredPageEditorDialog(
                    dialogTitle = strings.editAboutUs,
                    headingPlaceholder = strings.aboutUs,
                    initialTitle = about?.title ?: strings.aboutUs,
                    initialContent = about?.content.orEmpty(),
                    initialPhotos = uiState.aboutUsPhotos,
                    strings = strings,
                    onDismiss = { showEditAboutUsDialog = false },
                    onSave = { title, blocks, photoDrafts ->
                        viewModel.updateAboutUsStructured(
                            title = title,
                            blocks = blocks,
                            photoDrafts = photoDrafts,
                            successMsg = strings.aboutUsUpdatedMessage
                        )
                    }
                )
            }

            if (showEditPrivacyPolicyDialog && uiState.preferences.isAdminUnlocked) {
                val policy = uiState.privacyPolicy
                StructuredPageEditorDialog(
                    dialogTitle = strings.editPrivacyPolicy,
                    headingPlaceholder = strings.privacyPolicy,
                    initialTitle = policy?.title ?: strings.privacyPolicy,
                    initialContent = policy?.content.orEmpty(),
                    initialPhotos = null,
                    strings = strings,
                    onDismiss = { showEditPrivacyPolicyDialog = false },
                    onSave = { title, blocks, _ ->
                        viewModel.updatePrivacyPolicyStructured(
                            title = title,
                            blocks = blocks,
                            successMsg = strings.privacyPolicyUpdatedMessage
                        )
                    }
                )
            }

            if (showEditSocialSupportDialog) {
                val settings = uiState.appSettings
                EditSocialAndSupportDialog(
                    initialYoutubeUrl = settings.youtubeUrl,
                    initialInstagramUrl = settings.instagramUrl,
                    initialWhatsappUrl = settings.whatsappUrl,
                    initialSupportEmail = settings.supportEmail,
                    strings = strings,
                    onDismiss = { showEditSocialSupportDialog = false },
                    onSave = { yt, ig, wa, email ->
                        viewModel.updateSocialAndSupportSettings(yt, ig, wa, email)
                    }
                )
            }

            if (showEditSupportEmailDialog) {
                EditSupportEmailDialog(
                    initialSupportEmail = uiState.appSettings.supportEmail,
                    strings = strings,
                    onDismiss = { showEditSupportEmailDialog = false },
                    onSave = { email ->
                        viewModel.updateSupportEmail(email, strings.supportEmailUpdatedMessage)
                    }
                )
            }

            if (showUploadPhotoDialog) {
                UploadPhotoDialog(
                    photoCategories = uiState.photoCategories,
                    strings = strings,
                    onDismiss = { showUploadPhotoDialog = false },
                    onUpload = { title, catId, caption, uri ->
                        viewModel.uploadAdminPhoto(title, catId, caption, uri)
                    }
                )
            }

            if (showAddPhotoCategoryDialog) {
                RenameDialog(
                    initialName = "",
                    strings = strings,
                    onDismiss = { showAddPhotoCategoryDialog = false },
                    onConfirm = { name -> viewModel.addPhotoCategory(name, null) }
                )
            }

            renamingPhotoCategory?.let { pCat ->
                RenameDialog(
                    initialName = pCat.name,
                    strings = strings,
                    onDismiss = { renamingPhotoCategory = null },
                    onConfirm = { newName -> viewModel.renamePhotoCategory(pCat.id, newName) }
                )
            }

            renamingPhoto?.let { ph ->
                RenameDialog(
                    initialName = ph.title,
                    strings = strings,
                    onDismiss = { renamingPhoto = null },
                    onConfirm = { newName -> viewModel.renamePhoto(ph.id, newName) }
                )
            }

            if (showExitConfirmDialog) {
                var dialogAppeared by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { dialogAppeared = true }
                val dialogScale by animateFloatAsState(
                    targetValue = if (dialogAppeared) 1f else 0.92f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "exit_dialog_scale"
                )
                AlertDialog(
                    onDismissRequest = { showExitConfirmDialog = false },
                    shape = RoundedCornerShape(22.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = {
                        Text(
                            text = strings.exitDialogTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showExitConfirmDialog = false
                                activity?.finish()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("exit_dialog_exit_button")
                        ) {
                            Text(
                                text = strings.exitDialogExit,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = 2
                            )
                        }
                    },
                    dismissButton = {
                        OutlinedButton(
                            onClick = { showExitConfirmDialog = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("exit_dialog_stay_button")
                        ) {
                            Text(
                                text = strings.exitDialogStay,
                                textAlign = TextAlign.Center,
                                softWrap = true,
                                maxLines = 2
                            )
                        }
                    },
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = dialogScale
                            scaleY = dialogScale
                        }
                        .testTag("exit_confirmation_dialog")
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBarContainer(
    track: AudioTrackEntity,
    viewModel: RevolutionViewModel,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    MiniPlayerBar(
        track = track,
        playback = playback,
        onOpenPlayer = onOpenPlayer,
        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
        onSkipForward15 = { viewModel.playerController.skipForward15s() },
        onToggleFavorite = { viewModel.toggleFavorite(track) },
        modifier = modifier
    )
}

@Composable
private fun AudioPlayerSheetContainer(
    track: AudioTrackEntity,
    allTracks: List<AudioTrackEntity>,
    tracksById: Map<String, AudioTrackEntity>,
    viewModel: RevolutionViewModel,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    AudioPlayerSheet(
        track = track,
        allTracks = allTracks,
        tracksById = tracksById,
        playbackFlow = viewModel.playbackState,
        strings = strings,
        onDismiss = onDismiss,
        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
        onSkipBack15 = { viewModel.playerController.skipBack15s() },
        onSkipForward15 = { viewModel.playerController.skipForward15s() },
        onSeekTo = { viewModel.playerController.seekTo(it) },
        onSkipPrevious = { viewModel.playerController.skipToPrevious() },
        onSkipNext = { viewModel.playerController.skipToNext() },
        onToggleShuffle = { viewModel.playerController.toggleShuffle() },
        onCycleRepeat = { viewModel.playerController.cycleRepeatMode() },
        onCycleSpeed = {
            val nextSpeed = when (playback.playbackSpeed) {
                0.8f -> 1.0f
                1.0f -> 1.25f
                1.25f -> 1.5f
                else -> 0.8f
            }
            viewModel.playerController.setPlaybackSpeed(nextSpeed)
        },
        onToggleFavorite = { viewModel.toggleFavorite(track) },
        onToggleDownload = { viewModel.startOfflineDownload(track, strings.manageDownloadsInMore) },
        onAddToPlaylist = onAddToPlaylist,
        onJumpToQueueIndex = { viewModel.playerController.jumpToQueueIndex(it) },
        onRemoveFromQueue = { viewModel.playerController.removeFromQueue(it) },
        onMoveQueueItem = { from, to -> viewModel.moveQueueItem(from, to) },
        onClearUpcomingQueue = { viewModel.playerController.clearUpcomingQueue() },
        onAddRecommendedToQueue = { rec ->
            viewModel.addToQueue(
                track = rec,
                addedMessage = "${rec.title} → ${strings.upNextQueue}",
                alreadyQueuedMessage = strings.alreadyInQueueMessage,
                allowDuplicate = false
            )
        },
        onSetSleepTimerMinutes = { mins -> viewModel.playerController.setSleepTimerMinutes(mins) },
        onSetSleepTimerEndOfTrack = { viewModel.playerController.setSleepTimerEndOfTrack() },
        onCancelSleepTimer = { viewModel.playerController.cancelSleepTimer() }
    )
}
