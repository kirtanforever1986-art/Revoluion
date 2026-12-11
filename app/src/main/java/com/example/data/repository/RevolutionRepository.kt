package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.cache.PhotoSaveResult
import com.example.data.cache.PhotoSaver
import com.example.data.cache.RevolutionAudioCache
import com.example.data.cache.SeedDataInitializer
import com.example.data.local.AboutUsEntity
import com.example.data.local.AboutUsPhotoEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.BiographyBlock
import com.example.data.local.BiographyContentCodec
import com.example.data.local.BiographyEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.data.local.DownloadState
import com.example.data.local.FavoriteCollectionTargetType
import com.example.data.local.HomeSectionEntity
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.OfflineDownloadEntity
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.PrivacyPolicyEntity
import com.example.data.local.RevolutionDao
import com.example.data.local.UserFavoriteCollectionEntity
import com.example.data.local.UserFavoriteEntity
import com.example.data.local.UserPlaylistEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class SavePlaylistOutcome {
    SAVED,
    ALREADY_SAVED
}

enum class PlaylistDownloadTriggerResult {
    EMPTY,
    ALL_ALREADY_DOWNLOADED,
    STARTED
}

data class PlaylistDownloadSummary(
    val totalCount: Int,
    val downloadedCount: Int,
    val downloadingCount: Int,
    val failedCount: Int,
    val averageProgressPercent: Int
) {
    val isAnyDownloading: Boolean get() = downloadingCount > 0
    val isAllDownloaded: Boolean get() = totalCount > 0 && downloadedCount == totalCount
}

data class AboutUsPhotoDraft(
    val id: String,
    val existingUri: String,
    val pendingPickedUri: Uri? = null,
    val caption: String = ""
)

class RevolutionRepository(
    private val context: Context,
    private val dao: RevolutionDao,
    private val audioCache: RevolutionAudioCache,
    private val isAdminUnlockedProvider: suspend () -> Boolean = { true }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val homeSections: Flow<List<HomeSectionEntity>> = dao.observeHomeSections()
    val allCategories: Flow<List<CategoryEntity>> = dao.observeAllCategories()
    val allTracks: Flow<List<AudioTrackEntity>> = dao.observeAllTracks()
    val featuredTracks: Flow<List<AudioTrackEntity>> = dao.observeFeaturedTracks()
    val recentlyPlayed: Flow<List<AudioTrackEntity>> = dao.observeRecentlyPlayed()
    val listeningHistory: Flow<List<ListeningHistoryEntity>> = dao.observeListeningHistory()
    val offlineDownloads: Flow<List<OfflineDownloadEntity>> = dao.observeOfflineDownloads()
    val recentlyAdded: Flow<List<AudioTrackEntity>> = dao.observeRecentlyAdded()
    val favorites: Flow<List<AudioTrackEntity>> = dao.observeFavorites()
    val downloads: Flow<List<AudioTrackEntity>> = dao.observeDownloadedTracks()
    val playlistCrossRefs: Flow<List<PlaylistTrackCrossRef>> = dao.observePlaylistCrossRefs()
    val photoCategories: Flow<List<PhotoCategoryEntity>> = dao.observePhotoCategories()
    val allPhotos: Flow<List<PhotoItemEntity>> = dao.observeAllPhotos()
    val biography: Flow<BiographyEntity?> = dao.observeBiography()
    val aboutUs: Flow<AboutUsEntity?> = dao.observeAboutUs()
    val aboutUsPhotos: Flow<List<AboutUsPhotoEntity>> = dao.observeAboutUsPhotos()
    val privacyPolicy: Flow<PrivacyPolicyEntity?> = dao.observePrivacyPolicy()
    val appSettings: Flow<AppSettingsEntity?> = dao.observeAppSettings()

    fun observeUserFavorites(ownerKey: String): Flow<List<UserFavoriteEntity>> =
        dao.observeUserFavorites(ownerKey)

    fun observeFavoriteCollections(ownerKey: String): Flow<List<UserFavoriteCollectionEntity>> =
        dao.observeFavoriteCollections(ownerKey)

    fun observeUserPlaylists(ownerKey: String): Flow<List<UserPlaylistEntity>> =
        dao.observeUserPlaylists(ownerKey)

    suspend fun initializeSeedData() {
        SeedDataInitializer.ensureSeeded(dao, audioCache)
    }

    suspend fun refreshHomeCatalog() = withContext(Dispatchers.IO) {
        initializeSeedData()
        purgeExpiredListeningHistory()
        reconcileOfflineDownloads()
    }

    fun resolvePlayableUri(track: AudioTrackEntity): Uri {
        if (track.downloadState == DownloadState.DOWNLOADED) {
            val file = audioCache.getExistingOfflineAudioFile(track.id, track.localCachePath)
            if (file != null) {
                return Uri.fromFile(file)
            }
        }
        return Uri.parse(track.audioSourceUri)
    }

    suspend fun recordTrackPlayed(trackId: String) {
        dao.recordListeningEvent(trackId, System.currentTimeMillis())
    }

    suspend fun purgeExpiredListeningHistory(nowMs: Long = System.currentTimeMillis()): Int {
        val cutoff = historyCutoffTimestamp(nowMs)
        return dao.purgeExpiredHistory(cutoff)
    }

    suspend fun deleteListeningHistory(trackIds: List<String>) {
        if (trackIds.isNotEmpty()) {
            dao.deleteSelectedHistory(trackIds)
        }
    }

    suspend fun toggleFavorite(track: AudioTrackEntity, ownerKey: String) {
        val currentlyFav = dao.isUserFavorite(ownerKey, track.id)
        if (currentlyFav) {
            dao.deleteUserFavorite(ownerKey, track.id)
            dao.setFavorite(track.id, false)
        } else {
            dao.upsertUserFavorite(UserFavoriteEntity(ownerKey = ownerKey, trackId = track.id))
            dao.setFavorite(track.id, true)
        }
    }

    suspend fun toggleFavoriteCollection(
        targetId: String,
        targetType: FavoriteCollectionTargetType,
        ownerKey: String
    ): Boolean {
        val currentlyFav = dao.isFavoriteCollection(ownerKey, targetId, targetType)
        return if (currentlyFav) {
            dao.deleteFavoriteCollection(ownerKey, targetId, targetType)
            false
        } else {
            dao.upsertFavoriteCollection(
                UserFavoriteCollectionEntity(
                    ownerKey = ownerKey,
                    targetId = targetId,
                    targetType = targetType
                )
            )
            true
        }
    }

    fun downloadTrackInApp(track: AudioTrackEntity) {
        if (track.downloadState == DownloadState.DOWNLOADING ||
            track.downloadState == DownloadState.DOWNLOADED
        ) {
            return
        }
        scope.launch {
            executeSingleDownload(track)
        }
    }

    fun downloadPlaylistTracks(
        tracks: List<AudioTrackEntity>,
        onBatchFinished: (() -> Unit)? = null
    ): Pair<PlaylistDownloadTriggerResult, Int> {
        if (tracks.isEmpty()) {
            return PlaylistDownloadTriggerResult.EMPTY to 0
        }
        val toDownload = tracks
            .distinctBy { it.id }
            .filter {
                it.downloadState != DownloadState.DOWNLOADED &&
                    it.downloadState != DownloadState.DOWNLOADING
            }
        if (toDownload.isEmpty()) {
            return PlaylistDownloadTriggerResult.ALL_ALREADY_DOWNLOADED to 0
        }
        val count = toDownload.size
        scope.launch {
            toDownload.forEach { trk ->
                dao.updateDownloadState(trk.id, DownloadState.DOWNLOADING, 0, null)
            }
            val gate = Semaphore(permits = 3)
            toDownload.map { trk ->
                async {
                    gate.withPermit {
                        executeSingleDownload(trk)
                    }
                }
            }.awaitAll()
            onBatchFinished?.invoke()
        }
        return PlaylistDownloadTriggerResult.STARTED to count
    }

    private suspend fun executeSingleDownload(track: AudioTrackEntity) {
        val existingCached = audioCache.getExistingOfflineAudioFile(track.id, track.localCachePath)
        if (existingCached != null) {
            val sizeBytes = runCatching { existingCached.length() }.getOrDefault(0L)
            dao.updateDownloadState(track.id, DownloadState.DOWNLOADED, 100, existingCached.absolutePath)
            dao.upsertOfflineDownload(
                OfflineDownloadEntity(
                    trackId = track.id,
                    localFilePath = existingCached.absolutePath,
                    fileSizeBytes = sizeBytes,
                    downloadedAt = System.currentTimeMillis()
                )
            )
            return
        }
        dao.updateDownloadState(track.id, DownloadState.DOWNLOADING, 0, null)
        val result = audioCache.downloadTrackToInternalCache(
            trackId = track.id,
            sourceUri = track.audioSourceUri,
            onProgress = { pct ->
                dao.updateDownloadState(track.id, DownloadState.DOWNLOADING, pct, null)
            }
        )
        result.onSuccess { cachedPath ->
            val sizeBytes = runCatching { File(cachedPath).length() }.getOrDefault(0L)
            dao.updateDownloadState(track.id, DownloadState.DOWNLOADED, 100, cachedPath)
            dao.upsertOfflineDownload(
                OfflineDownloadEntity(
                    trackId = track.id,
                    localFilePath = cachedPath,
                    fileSizeBytes = sizeBytes,
                    downloadedAt = System.currentTimeMillis()
                )
            )
        }.onFailure {
            dao.updateDownloadState(track.id, DownloadState.FAILED, 0, null)
        }
    }

    suspend fun deleteDownloadsByIds(trackIds: List<String>) = withContext(Dispatchers.IO) {
        if (trackIds.isEmpty()) return@withContext
        val snapshots = dao.getTracksSnapshot().associateBy { it.id }
        val downloadEntries = dao.getOfflineDownloadsSnapshot().associateBy { it.trackId }

        trackIds.forEach { id ->
            val recordedPath = downloadEntries[id]?.localFilePath ?: snapshots[id]?.localCachePath
            audioCache.removeOfflineAudio(id, recordedPath)
        }
        // Only remove offline local file & download DB records — never delete original track entry
        dao.removeSelectedDownloads(trackIds)
    }

    suspend fun reconcileOfflineDownloads() = withContext(Dispatchers.IO) {
        val tracks = dao.getTracksSnapshot()
        val recordedDownloads = dao.getOfflineDownloadsSnapshot().associateBy { it.trackId }

        tracks.forEach { track ->
            val existingFile = audioCache.getExistingOfflineAudioFile(track.id, track.localCachePath)
            if (track.downloadState == DownloadState.DOWNLOADED) {
                if (existingFile != null) {
                    if (track.localCachePath != existingFile.absolutePath || track.id !in recordedDownloads) {
                        dao.updateDownloadState(track.id, DownloadState.DOWNLOADED, 100, existingFile.absolutePath)
                        dao.upsertOfflineDownload(
                            OfflineDownloadEntity(
                                trackId = track.id,
                                localFilePath = existingFile.absolutePath,
                                fileSizeBytes = existingFile.length(),
                                downloadedAt = recordedDownloads[track.id]?.downloadedAt
                                    ?: System.currentTimeMillis()
                            )
                        )
                    }
                } else {
                    dao.removeSelectedDownloads(listOf(track.id))
                }
            } else if (track.downloadState == DownloadState.DOWNLOADING) {
                // Reset any interrupted download from prior process kill
                dao.updateDownloadState(track.id, DownloadState.NOT_DOWNLOADED, 0, null)
            }
        }
    }

    // --- Per-User Personal Playlists (More -> Library -> Your Playlists) ---
    suspend fun createPlaylist(
        name: String,
        audioType: AudioType,
        ownerKey: String,
        coverUri: String? = null
    ) {
        val defaultCover = coverUri ?: if (audioType == AudioType.KIRTAN) {
            "drawable://cover_24hour_kirtan"
        } else {
            "drawable://cover_lecture_scroll"
        }
        val playlist = UserPlaylistEntity(
            id = "pl_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            coverUri = defaultCover,
            audioType = audioType,
            ownerKey = ownerKey
        )
        dao.upsertUserPlaylist(playlist)
    }

    suspend fun renamePlaylist(playlistId: String, ownerKey: String, newName: String) {
        if (newName.isBlank()) return
        dao.renameUserPlaylist(playlistId, ownerKey, newName.trim())
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String) {
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun saveCategoryAsPlaylist(
        category: CategoryEntity,
        tracks: List<AudioTrackEntity>,
        ownerKey: String
    ): SavePlaylistOutcome {
        val existing = dao.findUserPlaylistBySourceCategory(ownerKey, category.id)
        if (existing != null) {
            if (tracks.isNotEmpty()) {
                dao.addTracksToPlaylist(
                    tracks.map { trk ->
                        PlaylistTrackCrossRef(playlistId = existing.id, trackId = trk.id)
                    }
                )
            }
            return SavePlaylistOutcome.ALREADY_SAVED
        }
        val playlistId = "pl_${UUID.randomUUID().toString().take(8)}"
        val playlist = UserPlaylistEntity(
            id = playlistId,
            name = category.name.trim(),
            coverUri = category.coverUri,
            audioType = category.audioType,
            ownerKey = ownerKey,
            sourceCategoryId = category.id
        )
        dao.upsertUserPlaylist(playlist)
        if (tracks.isNotEmpty()) {
            dao.addTracksToPlaylist(
                tracks.map { trk ->
                    PlaylistTrackCrossRef(playlistId = playlistId, trackId = trk.id)
                }
            )
        }
        return SavePlaylistOutcome.SAVED
    }

    suspend fun deletePlaylist(playlistId: String, ownerKey: String) {
        dao.deleteUserPlaylistAndRefs(playlistId, ownerKey)
    }

    // --- Photos ---
    suspend fun savePhotoToPhone(photo: PhotoItemEntity): Result<PhotoSaveResult> {
        val result = PhotoSaver.savePhotoToPhone(
            context = context,
            photoId = photo.id,
            imageUri = photo.imageUri,
            title = photo.title,
            existingMediaStoreUri = photo.savedMediaStoreUri,
            existingLocalPath = photo.localGalleryPath,
            internalGalleryDir = audioCache.internalGalleryPhotosDir
        )
        result.onSuccess { saveOutcome ->
            val (uri, localPath) = when (saveOutcome) {
                is PhotoSaveResult.Saved -> saveOutcome.mediaStoreUri to saveOutcome.localPath
                is PhotoSaveResult.AlreadySaved -> saveOutcome.mediaStoreUri to saveOutcome.localPath
            }
            dao.updatePhotoDownloadStatus(
                id = photo.id,
                isDownloaded = true,
                mediaStoreUri = uri.toString(),
                localGalleryPath = localPath
            )
        }
        return result
    }

    // --- Cache Management ---
    suspend fun getCacheSizeBytes(): Long = audioCache.calculateTotalInternalCacheBytes()

    suspend fun clearStreamCache() = audioCache.clearStreamingCacheOnly()

    // --- Admin Studio Operations (guarded at repository boundary) ---
    private suspend fun requireAdminUnlocked() {
        if (!isAdminUnlockedProvider()) {
            throw SecurityException("Admin authorization required for content management")
        }
    }

    suspend fun updateHomeSection(section: HomeSectionEntity) {
        requireAdminUnlocked()
        dao.upsertHomeSection(section)
    }

    suspend fun updateHomeSectionCoverFromPicker(section: HomeSectionEntity, pickedUri: Uri) {
        requireAdminUnlocked()
        val internalUri = audioCache.importAdminImageToInternal(pickedUri, "sec_${section.sectionKey}")
        dao.upsertHomeSection(section.copy(coverUri = internalUri))
    }

    suspend fun addCategory(
        name: String,
        audioType: AudioType,
        kind: CategoryKind,
        description: String,
        pickedCoverUri: Uri?
    ) {
        requireAdminUnlocked()
        val id = "cat_${UUID.randomUUID().toString().take(8)}"
        val coverUri = if (pickedCoverUri != null) {
            audioCache.importAdminImageToInternal(pickedCoverUri, id)
        } else {
            if (audioType == AudioType.KIRTAN) "drawable://cover_24hour_kirtan"
            else "drawable://cover_lecture_scroll"
        }
        dao.upsertCategory(
            CategoryEntity(
                id = id,
                name = name.trim(),
                audioType = audioType,
                kind = kind,
                description = description.trim(),
                coverUri = coverUri
            )
        )
    }

    suspend fun renameCategory(id: String, name: String) {
        requireAdminUnlocked()
        dao.renameCategory(id, name.trim())
    }

    suspend fun updateCategoryCover(id: String, pickedUri: Uri) {
        requireAdminUnlocked()
        val internalUri = audioCache.importAdminImageToInternal(pickedUri, id)
        dao.updateCategoryCover(id, internalUri)
    }

    suspend fun deleteCategory(id: String) {
        requireAdminUnlocked()
        dao.deleteCategoryById(id)
    }

    suspend fun uploadAdminAudio(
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
        requireAdminUnlocked()
        val id = "trk_${UUID.randomUUID().toString().take(8)}"
        val finalSource = when {
            pickedAudioUri != null -> audioCache.importAdminAudioToInternal(pickedAudioUri, id)
            audioUrl.isNotBlank() -> audioUrl.trim()
            else -> error("Audio URL or audio file is required")
        }
        val finalCover = if (pickedCoverUri != null) {
            audioCache.importAdminImageToInternal(pickedCoverUri, id)
        } else {
            if (audioType == AudioType.KIRTAN) "drawable://app_icon_portrait"
            else "drawable://cover_lecture_scroll"
        }
        val isLocalImported = pickedAudioUri != null
        val localPath = if (isLocalImported) Uri.parse(finalSource).path else null
        val nextFeaturedOrder = if (isFeatured) {
            dao.getTracksSnapshot().count { it.isFeatured }
        } else 0
        dao.upsertTrack(
            AudioTrackEntity(
                id = id,
                title = title.trim(),
                audioType = audioType,
                categoryId = categoryId,
                collectionName = collectionName.trim(),
                audioSourceUri = finalSource,
                coverUri = finalCover,
                durationMs = if (isLocalImported) 0L else 180_000L,
                yearLabel = yearLabel.trim().ifBlank { "Vrindavan Archive" },
                isFeatured = isFeatured,
                downloadState = if (isLocalImported) DownloadState.DOWNLOADED else DownloadState.NOT_DOWNLOADED,
                downloadProgress = if (isLocalImported) 100 else 0,
                localCachePath = localPath,
                featuredOrder = nextFeaturedOrder
            )
        )
        if (isLocalImported && !localPath.isNullOrBlank()) {
            val sizeBytes = runCatching { File(localPath).length() }.getOrDefault(0L)
            dao.upsertOfflineDownload(
                OfflineDownloadEntity(
                    trackId = id,
                    localFilePath = localPath,
                    fileSizeBytes = sizeBytes,
                    downloadedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun renameTrack(id: String, title: String, collectionName: String, featured: Boolean) {
        requireAdminUnlocked()
        dao.renameTrack(id, title.trim(), collectionName.trim(), featured)
    }

    suspend fun setTrackFeatured(id: String, featured: Boolean, featuredOrder: Int) {
        requireAdminUnlocked()
        dao.updateTrackFeatured(id, featured, featuredOrder)
    }

    suspend fun reorderFeaturedTracks(orderedIds: List<String>) {
        requireAdminUnlocked()
        dao.reorderFeaturedTracks(orderedIds)
    }

    suspend fun updateTrackCover(id: String, pickedUri: Uri) {
        requireAdminUnlocked()
        val internalUri = audioCache.importAdminImageToInternal(pickedUri, id)
        dao.updateTrackCover(id, internalUri)
    }

    suspend fun deleteTrack(track: AudioTrackEntity) {
        requireAdminUnlocked()
        audioCache.removeOfflineAudio(track.id, track.localCachePath)
        dao.deleteOfflineDownloadsByIds(listOf(track.id))
        dao.deleteHistoryByTrackIds(listOf(track.id))
        dao.deleteTrackById(track.id)
    }

    suspend fun updateBiography(
        title: String,
        pickedPortraitUri: Uri?,
        existingPortraitUri: String,
        content: String,
        processedPortraitBitmap: Bitmap? = null,
        resetToDefaultPortrait: Boolean = false
    ) {
        requireAdminUnlocked()
        val finalPortrait = when {
            resetToDefaultPortrait -> {
                audioCache.deleteBiographyCustomPortraits()
                "drawable://app_icon_portrait"
            }
            processedPortraitBitmap != null -> {
                audioCache.saveProcessedBiographyPortrait(processedPortraitBitmap)
            }
            pickedPortraitUri != null -> {
                audioCache.importBiographyPortraitFromUri(pickedPortraitUri)
            }
            else -> existingPortraitUri.ifBlank { "drawable://app_icon_portrait" }
        }
        dao.upsertBiography(
            BiographyEntity(
                id = BiographyEntity.PRIMARY_ID,
                title = title.trim().ifBlank { "Who is Śrīpād Aindra Prabhu?" },
                portraitUri = finalPortrait,
                content = content.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateBiographyStructured(
        title: String,
        blocks: List<BiographyBlock>,
        pickedPortraitUri: Uri?,
        processedPortraitBitmap: Bitmap?,
        existingPortraitUri: String,
        resetToDefaultPortrait: Boolean = false
    ) {
        val serialized = BiographyContentCodec.serialize(blocks)
        updateBiography(
            title = title,
            pickedPortraitUri = pickedPortraitUri,
            existingPortraitUri = existingPortraitUri,
            content = serialized,
            processedPortraitBitmap = processedPortraitBitmap,
            resetToDefaultPortrait = resetToDefaultPortrait
        )
    }

    suspend fun updateAboutUsWithPhotos(
        title: String,
        blocks: List<BiographyBlock>,
        photoDrafts: List<AboutUsPhotoDraft>
    ) {
        requireAdminUnlocked()
        val serializedContent = BiographyContentCodec.serialize(blocks)
        dao.upsertAboutUs(
            AboutUsEntity(
                id = AboutUsEntity.PRIMARY_ID,
                title = title.trim().ifBlank { "About Us" },
                content = serializedContent,
                updatedAt = System.currentTimeMillis()
            )
        )
        val resolvedPhotos = photoDrafts.mapIndexed { index, draft ->
            val resolvedUri = if (draft.pendingPickedUri != null) {
                audioCache.importAdminImageToInternal(
                    draft.pendingPickedUri,
                    "about_${draft.id}_${System.currentTimeMillis()}"
                )
            } else {
                draft.existingUri
            }
            AboutUsPhotoEntity(
                id = draft.id,
                imageUri = resolvedUri,
                caption = draft.caption.trim(),
                sortOrder = index
            )
        }
        dao.replaceAllAboutUsPhotos(resolvedPhotos)
    }

    suspend fun updatePrivacyPolicyStructured(
        title: String,
        blocks: List<BiographyBlock>
    ) {
        requireAdminUnlocked()
        val serializedContent = BiographyContentCodec.serialize(blocks)
        dao.upsertPrivacyPolicy(
            PrivacyPolicyEntity(
                id = PrivacyPolicyEntity.PRIMARY_ID,
                title = title.trim().ifBlank { "Privacy Policy" },
                content = serializedContent,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateSocialAndSupportSettings(
        youtubeUrl: String,
        instagramUrl: String,
        whatsappUrl: String,
        supportEmail: String
    ) {
        requireAdminUnlocked()
        val trimmedEmail = supportEmail.trim()
        val finalEmail = if (trimmedEmail.isNotEmpty()) {
            require(isValidEmailAddress(trimmedEmail)) { "Invalid email address" }
            trimmedEmail
        } else {
            AppSettingsEntity.DEFAULT_SUPPORT_EMAIL
        }
        dao.upsertAppSettings(
            AppSettingsEntity(
                id = AppSettingsEntity.PRIMARY_ID,
                youtubeUrl = youtubeUrl.trim(),
                instagramUrl = instagramUrl.trim(),
                whatsappUrl = whatsappUrl.trim(),
                supportEmail = finalEmail,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateSupportEmail(email: String) {
        requireAdminUnlocked()
        val trimmed = email.trim()
        require(isValidEmailAddress(trimmed)) { "Invalid email address" }
        val updatedRows = dao.updateSupportEmail(supportEmail = trimmed)
        if (updatedRows == 0) {
            dao.upsertAppSettings(
                AppSettingsEntity(
                    id = AppSettingsEntity.PRIMARY_ID,
                    supportEmail = trimmed,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun addPhotoCategory(name: String, pickedCoverUri: Uri?) {
        requireAdminUnlocked()
        val id = "pcat_${UUID.randomUUID().toString().take(8)}"
        val cover = if (pickedCoverUri != null) {
            audioCache.importAdminImageToInternal(pickedCoverUri, id)
        } else {
            "drawable://cover_vrindavan_dusk"
        }
        dao.upsertPhotoCategory(PhotoCategoryEntity(id = id, name = name.trim(), coverUri = cover))
    }

    suspend fun renamePhotoCategory(id: String, name: String) {
        requireAdminUnlocked()
        dao.renamePhotoCategory(id, name.trim())
    }

    suspend fun updatePhotoCategoryCover(id: String, pickedUri: Uri) {
        requireAdminUnlocked()
        val internalUri = audioCache.importAdminImageToInternal(pickedUri, id)
        dao.updatePhotoCategoryCover(id, internalUri)
    }

    suspend fun deletePhotoCategory(id: String) {
        requireAdminUnlocked()
        dao.deletePhotoCategoryById(id)
    }

    suspend fun uploadAdminPhoto(
        title: String,
        categoryId: String,
        caption: String,
        pickedImageUri: Uri
    ) {
        requireAdminUnlocked()
        val id = "ph_${UUID.randomUUID().toString().take(8)}"
        val internalUri = audioCache.importAdminImageToInternal(pickedImageUri, id)
        dao.upsertPhoto(
            PhotoItemEntity(
                id = id,
                title = title.trim(),
                categoryId = categoryId,
                imageUri = internalUri,
                caption = caption.trim()
            )
        )
    }

    suspend fun renamePhoto(id: String, title: String) {
        requireAdminUnlocked()
        dao.renamePhoto(id, title.trim())
    }

    suspend fun updatePhotoImage(id: String, pickedUri: Uri) {
        requireAdminUnlocked()
        val internalUri = audioCache.importAdminImageToInternal(pickedUri, "ph_$id")
        dao.updatePhotoImage(id, internalUri)
    }

    suspend fun deletePhoto(id: String) {
        requireAdminUnlocked()
        dao.deletePhotoById(id)
    }

    companion object {
        const val HISTORY_RETENTION_MS: Long = 72L * 60L * 60L * 1000L
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        fun isValidEmailAddress(email: String): Boolean {
            return EMAIL_REGEX.matches(email.trim())
        }

        fun historyCutoffTimestamp(nowMs: Long = System.currentTimeMillis()): Long {
            return (nowMs - HISTORY_RETENTION_MS).coerceAtLeast(0L)
        }

        fun isWithinHistoryWindow(playedAt: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
            return playedAt >= historyCutoffTimestamp(nowMs)
        }

        fun summarizePlaylistDownloads(tracks: List<AudioTrackEntity>): PlaylistDownloadSummary {
            if (tracks.isEmpty()) {
                return PlaylistDownloadSummary(
                    totalCount = 0,
                    downloadedCount = 0,
                    downloadingCount = 0,
                    failedCount = 0,
                    averageProgressPercent = 0
                )
            }
            val distinct = tracks.distinctBy { it.id }
            var downloaded = 0
            var downloading = 0
            var failed = 0
            var progressSum = 0
            distinct.forEach { trk ->
                when (trk.downloadState) {
                    DownloadState.DOWNLOADED -> {
                        downloaded++
                        progressSum += 100
                    }
                    DownloadState.DOWNLOADING -> {
                        downloading++
                        progressSum += trk.downloadProgress.coerceIn(0, 100)
                    }
                    DownloadState.FAILED -> {
                        failed++
                    }
                    DownloadState.NOT_DOWNLOADED -> Unit
                }
            }
            return PlaylistDownloadSummary(
                totalCount = distinct.size,
                downloadedCount = downloaded,
                downloadingCount = downloading,
                failedCount = failed,
                averageProgressPercent = (progressSum / distinct.size).coerceIn(0, 100)
            )
        }
    }
}
