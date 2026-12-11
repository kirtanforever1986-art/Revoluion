package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RevolutionApp
import com.example.data.cache.PhotoSaveResult
import com.example.data.local.AboutUsEntity
import com.example.data.local.AboutUsPhotoEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.BiographyBlock
import com.example.data.local.BiographyEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.data.local.DownloadState
import com.example.data.local.FavoriteCollectionTargetType
import com.example.data.local.HomeSectionEntity
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.PrivacyPolicyEntity
import com.example.data.local.UserFavoriteCollectionEntity
import com.example.data.local.UserFavoriteEntity
import com.example.data.local.UserPlaylistEntity
import com.example.data.preferences.UserPreferences
import com.example.data.repository.AboutUsPhotoDraft
import com.example.data.repository.PlaylistDownloadTriggerResult
import com.example.data.repository.RevolutionRepository
import com.example.data.repository.SavePlaylistOutcome
import com.example.player.PlaybackUiState
import com.example.player.RevolutionPlayerController
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class RevolutionUiState(
    val preferences: UserPreferences = UserPreferences(),
    val homeSections: List<HomeSectionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val allTracks: List<AudioTrackEntity> = emptyList(),
    val tracksById: Map<String, AudioTrackEntity> = emptyMap(),
    val featuredTracks: List<AudioTrackEntity> = emptyList(),
    val recentlyPlayed: List<AudioTrackEntity> = emptyList(),
    val listeningHistoryTracks: List<AudioTrackEntity> = emptyList(),
    val recentlyAdded: List<AudioTrackEntity> = emptyList(),
    val favorites: List<AudioTrackEntity> = emptyList(),
    val favoriteKirtans: List<AudioTrackEntity> = emptyList(),
    val favoriteKathas: List<AudioTrackEntity> = emptyList(),
    val favoriteCategoryIds: Set<String> = emptySet(),
    val favoriteUserPlaylistIds: Set<String> = emptySet(),
    val favoriteCategories: List<CategoryEntity> = emptyList(),
    val favoritePlaylists: List<UserPlaylistEntity> = emptyList(),
    val savedSourceCategoryIds: Set<String> = emptySet(),
    val downloads: List<AudioTrackEntity> = emptyList(),
    val userPlaylists: List<UserPlaylistEntity> = emptyList(),
    val kirtanPlaylists: List<UserPlaylistEntity> = emptyList(),
    val kathaPlaylists: List<UserPlaylistEntity> = emptyList(),
    val playlistCrossRefs: List<PlaylistTrackCrossRef> = emptyList(),
    val photoCategories: List<PhotoCategoryEntity> = emptyList(),
    val photos: List<PhotoItemEntity> = emptyList(),
    val biography: BiographyEntity? = null,
    val aboutUs: AboutUsEntity? = null,
    val aboutUsPhotos: List<AboutUsPhotoEntity> = emptyList(),
    val privacyPolicy: PrivacyPolicyEntity? = null,
    val appSettings: AppSettingsEntity = AppSettingsEntity(),
    val cacheSizeBytes: Long = 0L
)

@OptIn(ExperimentalCoroutinesApi::class)
class RevolutionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RevolutionApp
    private val repository = app.repository
    private val prefsRepo = app.preferencesRepository
    val playerController = RevolutionPlayerController(application, repository, prefsRepo)

    private val _cacheSizeBytes = MutableStateFlow(0L)
    private val _isHomeRefreshing = MutableStateFlow(false)
    val isHomeRefreshing: StateFlow<Boolean> = _isHomeRefreshing.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val playbackState: StateFlow<PlaybackUiState> = playerController.state

    private val activeProfileFlow = prefsRepo.preferencesFlow
        .map { it.profileKey }
        .distinctUntilChanged()

    private val userFavoritesFlow = activeProfileFlow.flatMapLatest { key ->
        repository.observeUserFavorites(key)
    }

    private val favoriteCollectionsFlow = activeProfileFlow.flatMapLatest { key ->
        repository.observeFavoriteCollections(key)
    }

    private val userPlaylistsFlow = activeProfileFlow.flatMapLatest { key ->
        repository.observeUserPlaylists(key)
    }

    private val coreStreams = combine(
        prefsRepo.preferencesFlow,
        repository.homeSections,
        repository.allCategories,
        repository.allTracks,
        userPlaylistsFlow
    ) { prefs, sections, cats, tracks, playlists ->
        CoreBundle(prefs, sections, cats, tracks, playlists)
    }

    private val secondaryStreams = combine(
        repository.playlistCrossRefs,
        repository.photoCategories,
        repository.allPhotos,
        repository.listeningHistory,
        _cacheSizeBytes
    ) { refs, photoCats, photos, history, cacheBytes ->
        SecondaryBundle(refs, photoCats, photos, history, cacheBytes)
    }

    private val metaStreams = combine(
        userFavoritesFlow,
        favoriteCollectionsFlow,
        repository.biography,
        repository.appSettings
    ) { userFavs, favCollections, bio, settings ->
        MetaBundle(userFavs, favCollections, bio, settings)
    }

    private val cmsStreams = combine(
        repository.aboutUs,
        repository.aboutUsPhotos,
        repository.privacyPolicy
    ) { aboutUs, aboutUsPhotos, privacyPolicy ->
        CmsBundle(aboutUs, aboutUsPhotos, privacyPolicy)
    }

    val uiState: StateFlow<RevolutionUiState> = combine(
        coreStreams,
        secondaryStreams,
        metaStreams,
        cmsStreams
    ) { core, sec, meta, cms ->
        val favoriteTrackIds = meta.userFavorites.mapTo(HashSet()) { it.trackId }
        val resolvedTracks = core.tracks.map { track ->
            val fav = track.id in favoriteTrackIds
            if (track.isFavorite == fav) track else track.copy(isFavorite = fav)
        }
        val trackMap = resolvedTracks.associateBy { it.id }
        val nowMs = System.currentTimeMillis()
        val validHistoryTracks = sec.history
            .asSequence()
            .filter { RevolutionRepository.isWithinHistoryWindow(it.playedAt, nowMs) }
            .sortedByDescending { it.playedAt }
            .mapNotNull { entry -> trackMap[entry.trackId] }
            .toList()

        val recentFallback = if (validHistoryTracks.isNotEmpty()) {
            validHistoryTracks.take(20)
        } else {
            resolvedTracks.asSequence()
                .filter { it.lastPlayedAt != null && RevolutionRepository.isWithinHistoryWindow(it.lastPlayedAt, nowMs) }
                .sortedByDescending { it.lastPlayedAt }
                .take(20)
                .toList()
        }

        val favoritesList = resolvedTracks.filter { it.isFavorite }
        val favCatIds = meta.favoriteCollections
            .filter { it.targetType == FavoriteCollectionTargetType.CATEGORY }
            .mapTo(LinkedHashSet()) { it.targetId }
        val favPlIds = meta.favoriteCollections
            .filter { it.targetType == FavoriteCollectionTargetType.PLAYLIST }
            .mapTo(LinkedHashSet()) { it.targetId }
        val catsById = core.categories.associateBy { it.id }
        val plsById = core.playlists.associateBy { it.id }
        val favCatsList = favCatIds.mapNotNull { catsById[it] }
        val favPlsList = favPlIds.mapNotNull { plsById[it] }
        val savedSourceCatIds = core.playlists.mapNotNullTo(HashSet()) { it.sourceCategoryId }

        RevolutionUiState(
            preferences = core.prefs,
            homeSections = core.sections,
            categories = core.categories,
            allTracks = resolvedTracks,
            tracksById = trackMap,
            featuredTracks = resolvedTracks
                .filter { it.isFeatured }
                .sortedWith(compareBy<AudioTrackEntity> { it.featuredOrder }.thenByDescending { it.addedAt }),
            recentlyPlayed = recentFallback,
            listeningHistoryTracks = validHistoryTracks,
            recentlyAdded = resolvedTracks.sortedByDescending { it.addedAt }.take(15),
            favorites = favoritesList,
            favoriteKirtans = favoritesList.filter { it.audioType == AudioType.KIRTAN },
            favoriteKathas = favoritesList.filter { it.audioType == AudioType.LECTURE },
            favoriteCategoryIds = favCatIds,
            favoriteUserPlaylistIds = favPlIds,
            favoriteCategories = favCatsList,
            favoritePlaylists = favPlsList,
            savedSourceCategoryIds = savedSourceCatIds,
            downloads = resolvedTracks.filter {
                it.downloadState == DownloadState.DOWNLOADED ||
                    it.downloadState == DownloadState.DOWNLOADING
            },
            userPlaylists = core.playlists,
            kirtanPlaylists = core.playlists.filter { it.audioType == AudioType.KIRTAN },
            kathaPlaylists = core.playlists.filter { it.audioType == AudioType.LECTURE },
            playlistCrossRefs = sec.refs,
            photoCategories = sec.photoCats,
            photos = sec.photos,
            biography = meta.biography,
            aboutUs = cms.aboutUs,
            aboutUsPhotos = cms.aboutUsPhotos,
            privacyPolicy = cms.privacyPolicy,
            appSettings = meta.appSettings ?: AppSettingsEntity(),
            cacheSizeBytes = sec.cacheBytes
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RevolutionUiState()
    )

    init {
        playerController.connect()
        refreshCacheSize()
        viewModelScope.launch {
            repository.purgeExpiredListeningHistory()
            repository.reconcileOfflineDownloads()
            while (isActive) {
                delay(15 * 60_000L)
                repository.purgeExpiredListeningHistory()
            }
        }
    }

    override fun onCleared() {
        playerController.disconnect()
        super.onCleared()
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeBytes.value = repository.getCacheSizeBytes()
        }
    }

    fun purgeExpiredHistoryNow() {
        viewModelScope.launch {
            repository.purgeExpiredListeningHistory()
        }
    }

    fun refreshHomeContent() {
        if (!_isHomeRefreshing.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            try {
                repository.refreshHomeCatalog()
                _cacheSizeBytes.value = repository.getCacheSizeBytes()
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < 550L) {
                    delay(550L - elapsed)
                }
            } finally {
                _isHomeRefreshing.value = false
            }
        }
    }

    fun playTrack(track: AudioTrackEntity, contextQueue: List<AudioTrackEntity>? = null) {
        val queue = contextQueue ?: uiState.value.allTracks
        playerController.playTrack(track, queue)
    }

    fun playRandom(type: AudioType) {
        val pool = uiState.value.allTracks.filter { it.audioType == type }
        if (pool.isNotEmpty()) {
            val shuffled = pool.shuffled()
            playerController.playTrack(shuffled.first(), shuffled)
        }
    }

    fun addToQueue(
        track: AudioTrackEntity,
        addedMessage: String,
        alreadyQueuedMessage: String? = null,
        allowDuplicate: Boolean = false
    ) {
        val added = playerController.addToQueue(track, allowDuplicate = allowDuplicate)
        if (added) {
            _toastEvents.tryEmit(addedMessage)
        } else if (!alreadyQueuedMessage.isNullOrBlank()) {
            _toastEvents.tryEmit(alreadyQueuedMessage)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        playerController.moveQueueItem(fromIndex, toIndex)
    }

    fun markTrackAsPlayed(track: AudioTrackEntity, message: String) {
        viewModelScope.launch {
            repository.recordTrackPlayed(track.id)
            _toastEvents.tryEmit(message)
        }
    }

    fun shareTrack(track: AudioTrackEntity) {
        val typeText = if (track.audioType == AudioType.KIRTAN) "Kirtan" else "Katha"
        val details = buildString {
            append("${track.title} — ${track.artist} ($typeText)")
            if (track.collectionName.isNotBlank()) {
                append("\n${track.collectionName}")
            }
            if (track.audioSourceUri.startsWith("http", ignoreCase = true)) {
                append("\n${track.audioSourceUri}")
            }
            append("\n\nShared via Revolution")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, track.title)
            putExtra(Intent.EXTRA_TEXT, details)
        }
        val chooser = Intent.createChooser(sendIntent, track.title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(chooser) }
    }

    fun toggleFavorite(track: AudioTrackEntity) {
        val ownerKey = uiState.value.preferences.profileKey
        viewModelScope.launch {
            repository.toggleFavorite(track, ownerKey)
        }
    }

    fun toggleFavoriteCategory(categoryId: String) {
        val ownerKey = uiState.value.preferences.profileKey
        viewModelScope.launch {
            repository.toggleFavoriteCollection(
                targetId = categoryId,
                targetType = FavoriteCollectionTargetType.CATEGORY,
                ownerKey = ownerKey
            )
        }
    }

    fun toggleFavoriteUserPlaylist(playlistId: String) {
        val ownerKey = uiState.value.preferences.profileKey
        viewModelScope.launch {
            repository.toggleFavoriteCollection(
                targetId = playlistId,
                targetType = FavoriteCollectionTargetType.PLAYLIST,
                ownerKey = ownerKey
            )
        }
    }

    fun saveCategoryAsPlaylist(
        category: CategoryEntity,
        tracks: List<AudioTrackEntity>,
        savedMsg: String,
        alreadySavedMsg: String
    ) {
        val ownerKey = uiState.value.preferences.profileKey
        viewModelScope.launch {
            val outcome = repository.saveCategoryAsPlaylist(category, tracks, ownerKey)
            _toastEvents.tryEmit(
                if (outcome == SavePlaylistOutcome.SAVED) savedMsg else alreadySavedMsg
            )
        }
    }

    fun startOfflineDownload(track: AudioTrackEntity, alreadySavedMsg: String) {
        if (track.downloadState == DownloadState.DOWNLOADED) {
            _toastEvents.tryEmit(alreadySavedMsg)
            return
        }
        viewModelScope.launch {
            repository.downloadTrackInApp(track)
            refreshCacheSize()
        }
    }

    fun downloadPlaylistTracks(
        tracks: List<AudioTrackEntity>,
        startedMsg: (Int) -> String,
        alreadyDownloadedMsg: String,
        emptyMsg: String
    ) {
        val (result, count) = repository.downloadPlaylistTracks(tracks) {
            refreshCacheSize()
        }
        when (result) {
            PlaylistDownloadTriggerResult.STARTED -> _toastEvents.tryEmit(startedMsg(count))
            PlaylistDownloadTriggerResult.ALL_ALREADY_DOWNLOADED -> _toastEvents.tryEmit(alreadyDownloadedMsg)
            PlaylistDownloadTriggerResult.EMPTY -> _toastEvents.tryEmit(emptyMsg)
        }
    }

    fun deleteDownloads(trackIds: List<String>, successMsg: String) {
        if (trackIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteDownloadsByIds(trackIds)
            refreshCacheSize()
            _toastEvents.tryEmit(successMsg)
        }
    }

    fun deleteHistoryItems(trackIds: List<String>, successMsg: String) {
        if (trackIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteListeningHistory(trackIds)
            _toastEvents.tryEmit(successMsg)
        }
    }

    // --- Personal User Playlists (More -> Library -> Your Playlists) ---
    fun createPlaylist(name: String, audioType: AudioType) {
        if (name.isBlank()) return
        val ownerKey = uiState.value.preferences.profileKey
        viewModelScope.launch {
            repository.createPlaylist(name, audioType, ownerKey)
        }
    }

    fun renameUserPlaylist(playlistId: String, newName: String) {
        if (newName.isBlank()) return
        val ownerKey = uiState.value.preferences.profileKey
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, ownerKey, newName)
        }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun deleteUserPlaylist(playlistId: String) {
        val ownerKey = uiState.value.preferences.profileKey
        viewModelScope.launch {
            repository.deletePlaylist(playlistId, ownerKey)
        }
    }

    fun savePhotoToPhone(
        photo: PhotoItemEntity,
        savedMsg: String,
        alreadySavedMsg: String,
        errorMsg: String
    ) {
        viewModelScope.launch {
            val res = repository.savePhotoToPhone(photo)
            val msg = res.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is PhotoSaveResult.Saved -> savedMsg
                        is PhotoSaveResult.AlreadySaved -> alreadySavedMsg
                    }
                },
                onFailure = { errorMsg }
            )
            refreshCacheSize()
            _toastEvents.tryEmit(msg)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun clearStreamCache(doneMsg: String) {
        viewModelScope.launch {
            repository.clearStreamCache()
            refreshCacheSize()
            _toastEvents.tryEmit(doneMsg)
        }
    }

    // --- Admin Controls ---
    fun tryUnlockAdmin(enteredPin: String, wrongPinMsg: String): Boolean {
        return if (uiState.value.preferences.verifyAdminPin(enteredPin)) {
            viewModelScope.launch { prefsRepo.setAdminUnlocked(true) }
            true
        } else {
            _toastEvents.tryEmit(wrongPinMsg)
            false
        }
    }

    fun lockAdmin() {
        viewModelScope.launch { prefsRepo.setAdminUnlocked(false) }
    }

    fun updateAdminPin(newPin: String) {
        if (!uiState.value.preferences.isAdminUnlocked) return
        viewModelScope.launch { prefsRepo.updateAdminPin(newPin) }
    }

    private fun launchAdminAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { err ->
                _toastEvents.tryEmit(err.message ?: "Admin authorization required")
            }
        }
    }

    fun updateHomeSectionTitle(section: HomeSectionEntity, newTitle: String, newSubtitle: String) {
        if (newTitle.isBlank()) return
        launchAdminAction {
            repository.updateHomeSection(
                section.copy(title = newTitle.trim(), subtitle = newSubtitle.trim())
            )
        }
    }

    fun updateHomeSectionCover(section: HomeSectionEntity, pickedUri: Uri) {
        launchAdminAction {
            repository.updateHomeSectionCoverFromPicker(section, pickedUri)
        }
    }

    fun addCategory(
        name: String,
        audioType: AudioType,
        kind: CategoryKind,
        description: String,
        pickedCoverUri: Uri?
    ) {
        if (name.isBlank()) return
        launchAdminAction {
            repository.addCategory(name, audioType, kind, description, pickedCoverUri)
        }
    }

    fun renameCategory(id: String, name: String) {
        if (name.isBlank()) return
        launchAdminAction { repository.renameCategory(id, name) }
    }

    fun updateCategoryCover(id: String, pickedUri: Uri) {
        launchAdminAction { repository.updateCategoryCover(id, pickedUri) }
    }

    fun deleteCategory(id: String) {
        launchAdminAction { repository.deleteCategory(id) }
    }

    fun uploadAdminAudio(
        title: String,
        audioType: AudioType,
        categoryId: String,
        collectionName: String,
        yearLabel: String,
        audioUrl: String,
        pickedAudioUri: Uri?,
        pickedCoverUri: Uri?,
        isFeatured: Boolean
    ) {
        if (title.isBlank()) return
        launchAdminAction {
            repository.uploadAdminAudio(
                title = title,
                audioType = audioType,
                categoryId = categoryId,
                collectionName = collectionName,
                yearLabel = yearLabel,
                audioUrl = audioUrl,
                pickedAudioUri = pickedAudioUri,
                pickedCoverUri = pickedCoverUri,
                isFeatured = isFeatured
            )
            _cacheSizeBytes.value = repository.getCacheSizeBytes()
        }
    }

    fun renameTrack(id: String, title: String, collectionName: String, featured: Boolean) {
        if (title.isBlank()) return
        launchAdminAction { repository.renameTrack(id, title, collectionName, featured) }
    }

    fun setTrackFeatured(id: String, featured: Boolean) {
        val currentFeatured = uiState.value.featuredTracks
        val nextOrder = if (featured) currentFeatured.size else 0
        launchAdminAction { repository.setTrackFeatured(id, featured, nextOrder) }
    }

    fun moveFeaturedTrack(trackId: String, direction: Int) {
        val currentIds = uiState.value.featuredTracks.map { it.id }.toMutableList()
        val idx = currentIds.indexOf(trackId)
        val target = idx + direction
        if (idx in currentIds.indices && target in currentIds.indices) {
            val item = currentIds.removeAt(idx)
            currentIds.add(target, item)
            launchAdminAction { repository.reorderFeaturedTracks(currentIds) }
        }
    }

    fun updateTrackCover(id: String, pickedUri: Uri) {
        launchAdminAction { repository.updateTrackCover(id, pickedUri) }
    }

    fun deleteTrack(track: AudioTrackEntity) {
        launchAdminAction {
            repository.deleteTrack(track)
            _cacheSizeBytes.value = repository.getCacheSizeBytes()
        }
    }

    fun updateBiography(
        title: String,
        pickedPortraitUri: Uri?,
        existingPortraitUri: String,
        content: String
    ) {
        launchAdminAction {
            repository.updateBiography(title, pickedPortraitUri, existingPortraitUri, content)
            _toastEvents.tryEmit("Biography updated")
        }
    }

    fun updateBiographyStructured(
        title: String,
        blocks: List<BiographyBlock>,
        pickedPortraitUri: Uri?,
        processedPortraitBitmap: Bitmap?,
        existingPortraitUri: String,
        resetToDefaultPortrait: Boolean,
        successMsg: String
    ) {
        if (!uiState.value.preferences.isAdminUnlocked) {
            _toastEvents.tryEmit("Admin authorization required")
            return
        }
        launchAdminAction {
            repository.updateBiographyStructured(
                title = title,
                blocks = blocks,
                pickedPortraitUri = pickedPortraitUri,
                processedPortraitBitmap = processedPortraitBitmap,
                existingPortraitUri = existingPortraitUri,
                resetToDefaultPortrait = resetToDefaultPortrait
            )
            _toastEvents.tryEmit(successMsg)
        }
    }

    fun updateAboutUsStructured(
        title: String,
        blocks: List<BiographyBlock>,
        photoDrafts: List<AboutUsPhotoDraft>,
        successMsg: String
    ) {
        if (!uiState.value.preferences.isAdminUnlocked) {
            _toastEvents.tryEmit("Admin authorization required")
            return
        }
        launchAdminAction {
            repository.updateAboutUsWithPhotos(
                title = title,
                blocks = blocks,
                photoDrafts = photoDrafts
            )
            _toastEvents.tryEmit(successMsg)
        }
    }

    fun updatePrivacyPolicyStructured(
        title: String,
        blocks: List<BiographyBlock>,
        successMsg: String
    ) {
        if (!uiState.value.preferences.isAdminUnlocked) {
            _toastEvents.tryEmit("Admin authorization required")
            return
        }
        launchAdminAction {
            repository.updatePrivacyPolicyStructured(
                title = title,
                blocks = blocks
            )
            _toastEvents.tryEmit(successMsg)
        }
    }

    fun updateSocialAndSupportSettings(
        youtubeUrl: String,
        instagramUrl: String,
        whatsappUrl: String,
        supportEmail: String
    ) {
        launchAdminAction {
            repository.updateSocialAndSupportSettings(youtubeUrl, instagramUrl, whatsappUrl, supportEmail)
            _toastEvents.tryEmit("Settings updated")
        }
    }

    fun updateSupportEmail(email: String, successMsg: String) {
        launchAdminAction {
            repository.updateSupportEmail(email)
            _toastEvents.tryEmit(successMsg)
        }
    }

    fun addPhotoCategory(name: String, pickedCoverUri: Uri?) {
        if (name.isBlank()) return
        launchAdminAction { repository.addPhotoCategory(name, pickedCoverUri) }
    }

    fun renamePhotoCategory(id: String, name: String) {
        if (name.isBlank()) return
        launchAdminAction { repository.renamePhotoCategory(id, name) }
    }

    fun updatePhotoCategoryCover(id: String, pickedUri: Uri) {
        launchAdminAction { repository.updatePhotoCategoryCover(id, pickedUri) }
    }

    fun deletePhotoCategory(id: String) {
        launchAdminAction { repository.deletePhotoCategory(id) }
    }

    fun uploadAdminPhoto(
        title: String,
        categoryId: String,
        caption: String,
        pickedImageUri: Uri
    ) {
        if (title.isBlank()) return
        launchAdminAction {
            repository.uploadAdminPhoto(title, categoryId, caption, pickedImageUri)
        }
    }

    fun updateSplashTitle(title: String) {
        if (!uiState.value.preferences.isAdminUnlocked) return
        viewModelScope.launch { prefsRepo.updateSplashTitle(title) }
    }

    fun renamePhoto(id: String, title: String) {
        if (title.isBlank()) return
        launchAdminAction { repository.renamePhoto(id, title) }
    }

    fun updatePhotoImage(id: String, pickedUri: Uri) {
        launchAdminAction { repository.updatePhotoImage(id, pickedUri) }
    }

    fun deletePhoto(id: String) {
        launchAdminAction { repository.deletePhoto(id) }
    }

    private data class CoreBundle(
        val prefs: UserPreferences,
        val sections: List<HomeSectionEntity>,
        val categories: List<CategoryEntity>,
        val tracks: List<AudioTrackEntity>,
        val playlists: List<UserPlaylistEntity>
    )

    private data class SecondaryBundle(
        val refs: List<PlaylistTrackCrossRef>,
        val photoCats: List<PhotoCategoryEntity>,
        val photos: List<PhotoItemEntity>,
        val history: List<ListeningHistoryEntity>,
        val cacheBytes: Long
    )

    private data class MetaBundle(
        val userFavorites: List<UserFavoriteEntity>,
        val favoriteCollections: List<UserFavoriteCollectionEntity>,
        val biography: BiographyEntity?,
        val appSettings: AppSettingsEntity?
    )

    private data class CmsBundle(
        val aboutUs: AboutUsEntity?,
        val aboutUsPhotos: List<AboutUsPhotoEntity>,
        val privacyPolicy: PrivacyPolicyEntity?
    )
}
