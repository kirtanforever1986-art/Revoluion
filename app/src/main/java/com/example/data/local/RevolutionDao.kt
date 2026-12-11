package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RevolutionDao {

    // --- Home Sections (all editable) ---
    @Query("SELECT * FROM home_sections ORDER BY sortOrder ASC")
    fun observeHomeSections(): Flow<List<HomeSectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeSection(section: HomeSectionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHomeSectionsIfAbsent(sections: List<HomeSectionEntity>)

    // --- Categories / Playlists / Collections ---
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, createdAt DESC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE audioType = :type ORDER BY sortOrder ASC, createdAt DESC")
    fun observeCategoriesByType(type: AudioType): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIfAbsent(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun renameCategory(id: String, name: String)

    @Query("UPDATE categories SET name = :name, description = :description WHERE id = :id")
    suspend fun updateCategoryDetails(id: String, name: String, description: String)

    @Query("UPDATE categories SET coverUri = :coverUri WHERE id = :id")
    suspend fun updateCategoryCover(id: String, coverUri: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    // --- Audio Tracks ---
    @Query("SELECT * FROM audio_tracks ORDER BY addedAt DESC")
    fun observeAllTracks(): Flow<List<AudioTrackEntity>>

    @Query("SELECT * FROM audio_tracks WHERE isFeatured = 1 ORDER BY featuredOrder ASC, addedAt DESC")
    fun observeFeaturedTracks(): Flow<List<AudioTrackEntity>>

    @Query("SELECT * FROM audio_tracks WHERE lastPlayedAt IS NOT NULL ORDER BY lastPlayedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<AudioTrackEntity>>

    @Query("SELECT * FROM audio_tracks ORDER BY addedAt DESC LIMIT 15")
    fun observeRecentlyAdded(): Flow<List<AudioTrackEntity>>

    @Query("SELECT * FROM audio_tracks WHERE isFavorite = 1 ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<AudioTrackEntity>>

    @Query("SELECT * FROM audio_tracks WHERE downloadState = 'DOWNLOADED' ORDER BY addedAt DESC")
    fun observeDownloadedTracks(): Flow<List<AudioTrackEntity>>

    @Query("SELECT * FROM audio_tracks WHERE title LIKE '%' || :query || '%' OR collectionName LIKE '%' || :query || '%' ORDER BY addedAt DESC")
    fun searchTracks(query: String): Flow<List<AudioTrackEntity>>

    @Query("SELECT * FROM audio_tracks WHERE id = :id LIMIT 1")
    suspend fun getTrackById(id: String): AudioTrackEntity?

    @Query("SELECT COUNT(*) FROM audio_tracks")
    suspend fun countTracks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: AudioTrackEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracksIfAbsent(tracks: List<AudioTrackEntity>)

    @Update
    suspend fun updateTrack(track: AudioTrackEntity)

    @Query("UPDATE audio_tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE audio_tracks SET lastPlayedAt = :timestamp, playCount = playCount + 1 WHERE id = :id")
    suspend fun recordPlay(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE audio_tracks SET downloadState = :state, downloadProgress = :progress, localCachePath = :cachePath WHERE id = :id")
    suspend fun updateDownloadState(
        id: String,
        state: DownloadState,
        progress: Int,
        cachePath: String?
    )

    @Query("UPDATE audio_tracks SET title = :title, collectionName = :collectionName, isFeatured = :featured WHERE id = :id")
    suspend fun renameTrack(id: String, title: String, collectionName: String, featured: Boolean)

    @Query("UPDATE audio_tracks SET isFeatured = :featured, featuredOrder = :featuredOrder WHERE id = :id")
    suspend fun updateTrackFeatured(id: String, featured: Boolean, featuredOrder: Int)

    @Query("UPDATE audio_tracks SET coverUri = :coverUri WHERE id = :id")
    suspend fun updateTrackCover(id: String, coverUri: String)

    @Query("DELETE FROM audio_tracks WHERE id = :id")
    suspend fun deleteTrackById(id: String)

    @Transaction
    suspend fun reorderFeaturedTracks(orderedIds: List<String>) {
        orderedIds.forEachIndexed { index, id ->
            updateTrackFeatured(id = id, featured = true, featuredOrder = index)
        }
    }

    // --- Listening History (72-hour retention) ---
    @Query("SELECT * FROM listening_history ORDER BY playedAt DESC")
    fun observeListeningHistory(): Flow<List<ListeningHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertListeningHistory(entry: ListeningHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertListeningHistoryIfAbsent(entries: List<ListeningHistoryEntity>)

    @Query("DELETE FROM listening_history WHERE trackId IN (:trackIds)")
    suspend fun deleteHistoryByTrackIds(trackIds: List<String>)

    @Query("DELETE FROM listening_history WHERE playedAt < :cutoffMs")
    suspend fun deleteHistoryOlderThan(cutoffMs: Long): Int

    @Query("UPDATE audio_tracks SET lastPlayedAt = NULL WHERE id IN (:trackIds)")
    suspend fun clearLastPlayedAtByIds(trackIds: List<String>)

    @Query("UPDATE audio_tracks SET lastPlayedAt = NULL WHERE lastPlayedAt IS NOT NULL AND lastPlayedAt < :cutoffMs")
    suspend fun clearLastPlayedAtOlderThan(cutoffMs: Long): Int

    @Transaction
    suspend fun recordListeningEvent(trackId: String, timestamp: Long = System.currentTimeMillis()) {
        recordPlay(trackId, timestamp)
        upsertListeningHistory(ListeningHistoryEntity(trackId = trackId, playedAt = timestamp))
    }

    @Transaction
    suspend fun purgeExpiredHistory(cutoffMs: Long): Int {
        val deleted = deleteHistoryOlderThan(cutoffMs)
        val cleared = clearLastPlayedAtOlderThan(cutoffMs)
        return maxOf(deleted, cleared)
    }

    @Transaction
    suspend fun deleteSelectedHistory(trackIds: List<String>) {
        if (trackIds.isEmpty()) return
        deleteHistoryByTrackIds(trackIds)
        clearLastPlayedAtByIds(trackIds)
    }

    // --- Offline Downloads (private internal storage) ---
    @Query("SELECT * FROM offline_downloads ORDER BY downloadedAt DESC")
    fun observeOfflineDownloads(): Flow<List<OfflineDownloadEntity>>

    @Query("SELECT * FROM offline_downloads")
    suspend fun getOfflineDownloadsSnapshot(): List<OfflineDownloadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfflineDownload(entry: OfflineDownloadEntity)

    @Query("DELETE FROM offline_downloads WHERE trackId IN (:trackIds)")
    suspend fun deleteOfflineDownloadsByIds(trackIds: List<String>)

    @Query(
        "UPDATE audio_tracks SET downloadState = 'NOT_DOWNLOADED', downloadProgress = 0, localCachePath = NULL WHERE id IN (:trackIds)"
    )
    suspend fun clearTrackDownloadMetadataByIds(trackIds: List<String>)

    @Transaction
    suspend fun removeSelectedDownloads(trackIds: List<String>) {
        if (trackIds.isEmpty()) return
        deleteOfflineDownloadsByIds(trackIds)
        clearTrackDownloadMetadataByIds(trackIds)
    }

    // --- Per-User Favourites (More -> Library -> Your Favourites) ---
    @Query("SELECT * FROM user_favorites WHERE ownerKey = :ownerKey ORDER BY addedAt DESC")
    fun observeUserFavorites(ownerKey: String): Flow<List<UserFavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM user_favorites WHERE ownerKey = :ownerKey AND trackId = :trackId)")
    suspend fun isUserFavorite(ownerKey: String, trackId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserFavorite(favorite: UserFavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserFavoritesIfAbsent(favorites: List<UserFavoriteEntity>)

    @Query("DELETE FROM user_favorites WHERE ownerKey = :ownerKey AND trackId = :trackId")
    suspend fun deleteUserFavorite(ownerKey: String, trackId: String)

    // --- Per-User Favourite Playlists & Categories ---
    @Query("SELECT * FROM user_favorite_collections WHERE ownerKey = :ownerKey ORDER BY addedAt DESC")
    fun observeFavoriteCollections(ownerKey: String): Flow<List<UserFavoriteCollectionEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM user_favorite_collections WHERE ownerKey = :ownerKey AND targetId = :targetId AND targetType = :targetType)"
    )
    suspend fun isFavoriteCollection(
        ownerKey: String,
        targetId: String,
        targetType: FavoriteCollectionTargetType
    ): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteCollection(item: UserFavoriteCollectionEntity)

    @Query(
        "DELETE FROM user_favorite_collections WHERE ownerKey = :ownerKey AND targetId = :targetId AND targetType = :targetType"
    )
    suspend fun deleteFavoriteCollection(
        ownerKey: String,
        targetId: String,
        targetType: FavoriteCollectionTargetType
    )

    // --- Per-User Playlists (strictly inside More -> Library -> Your Playlists) ---
    @Query("SELECT * FROM user_playlists WHERE ownerKey = :ownerKey ORDER BY createdAt DESC")
    fun observeUserPlaylists(ownerKey: String): Flow<List<UserPlaylistEntity>>

    @Query("SELECT * FROM user_playlists WHERE ownerKey = :ownerKey AND sourceCategoryId = :categoryId LIMIT 1")
    suspend fun findUserPlaylistBySourceCategory(ownerKey: String, categoryId: String): UserPlaylistEntity?

    @Query("SELECT * FROM playlist_tracks")
    fun observePlaylistCrossRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserPlaylist(playlist: UserPlaylistEntity)

    @Query("UPDATE user_playlists SET name = :name WHERE id = :playlistId AND ownerKey = :ownerKey")
    suspend fun renameUserPlaylist(playlistId: String, ownerKey: String, name: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTracksToPlaylist(refs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun removeAllTracksFromPlaylist(playlistId: String)

    @Query("DELETE FROM user_playlists WHERE id = :playlistId AND ownerKey = :ownerKey")
    suspend fun deleteUserPlaylist(playlistId: String, ownerKey: String)

    @Transaction
    suspend fun deleteUserPlaylistAndRefs(playlistId: String, ownerKey: String) {
        removeAllTracksFromPlaylist(playlistId)
        deleteUserPlaylist(playlistId, ownerKey)
        deleteFavoriteCollection(
            ownerKey = ownerKey,
            targetId = playlistId,
            targetType = FavoriteCollectionTargetType.PLAYLIST
        )
    }

    // --- Biography (Who is Śrīpād Aindra Prabhu?) ---
    @Query("SELECT * FROM biography_content WHERE id = :id LIMIT 1")
    fun observeBiography(id: String = BiographyEntity.PRIMARY_ID): Flow<BiographyEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBiography(bio: BiographyEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBiographyIfAbsent(bio: BiographyEntity)

    // --- About Us (Admin-editable content & photos) ---
    @Query("SELECT COUNT(*) FROM about_us_content")
    suspend fun countAboutUs(): Int

    @Query("SELECT * FROM about_us_content WHERE id = :id LIMIT 1")
    fun observeAboutUs(id: String = AboutUsEntity.PRIMARY_ID): Flow<AboutUsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAboutUs(aboutUs: AboutUsEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAboutUsIfAbsent(aboutUs: AboutUsEntity)

    @Query("SELECT * FROM about_us_photos ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAboutUsPhotos(): Flow<List<AboutUsPhotoEntity>>

    @Query("SELECT * FROM about_us_photos ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAboutUsPhotosSnapshot(): List<AboutUsPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAboutUsPhoto(photo: AboutUsPhotoEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAboutUsPhotosIfAbsent(photos: List<AboutUsPhotoEntity>)

    @Query("DELETE FROM about_us_photos")
    suspend fun clearAboutUsPhotos()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAboutUsPhotos(photos: List<AboutUsPhotoEntity>)

    @Transaction
    suspend fun replaceAllAboutUsPhotos(photos: List<AboutUsPhotoEntity>) {
        clearAboutUsPhotos()
        if (photos.isNotEmpty()) {
            upsertAboutUsPhotos(photos)
        }
    }

    // --- Privacy Policy (Admin-editable content) ---
    @Query("SELECT * FROM privacy_policy_content WHERE id = :id LIMIT 1")
    fun observePrivacyPolicy(id: String = PrivacyPolicyEntity.PRIMARY_ID): Flow<PrivacyPolicyEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrivacyPolicy(policy: PrivacyPolicyEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPrivacyPolicyIfAbsent(policy: PrivacyPolicyEntity)

    // --- App Settings (Connect With Us & Support Email) ---
    @Query("SELECT * FROM app_settings WHERE id = :id LIMIT 1")
    fun observeAppSettings(id: String = AppSettingsEntity.PRIMARY_ID): Flow<AppSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppSettings(settings: AppSettingsEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAppSettingsIfAbsent(settings: AppSettingsEntity)

    @Query("UPDATE app_settings SET supportEmail = :supportEmail, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSupportEmail(
        supportEmail: String,
        updatedAt: Long = System.currentTimeMillis(),
        id: String = AppSettingsEntity.PRIMARY_ID
    ): Int

    // --- Photo Gallery ---
    @Query("SELECT * FROM photo_categories ORDER BY sortOrder ASC")
    fun observePhotoCategories(): Flow<List<PhotoCategoryEntity>>

    @Query("SELECT * FROM photo_items ORDER BY addedAt DESC")
    fun observeAllPhotos(): Flow<List<PhotoItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhotoCategory(category: PhotoCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPhotoCategoriesIfAbsent(categories: List<PhotoCategoryEntity>)

    @Query("UPDATE photo_categories SET name = :name WHERE id = :id")
    suspend fun renamePhotoCategory(id: String, name: String)

    @Query("UPDATE photo_categories SET coverUri = :coverUri WHERE id = :id")
    suspend fun updatePhotoCategoryCover(id: String, coverUri: String)

    @Query("DELETE FROM photo_categories WHERE id = :id")
    suspend fun deletePhotoCategoryById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhoto(photo: PhotoItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPhotosIfAbsent(photos: List<PhotoItemEntity>)

    @Query("UPDATE photo_items SET title = :title WHERE id = :id")
    suspend fun renamePhoto(id: String, title: String)

    @Query("UPDATE photo_items SET imageUri = :imageUri WHERE id = :id")
    suspend fun updatePhotoImage(id: String, imageUri: String)

    @Query(
        "UPDATE photo_items SET isDownloadedToPhone = :isDownloaded, savedMediaStoreUri = :mediaStoreUri, localGalleryPath = :localGalleryPath WHERE id = :id"
    )
    suspend fun updatePhotoDownloadStatus(
        id: String,
        isDownloaded: Boolean,
        mediaStoreUri: String?,
        localGalleryPath: String?
    )

    @Query("DELETE FROM photo_items WHERE id = :id")
    suspend fun deletePhotoById(id: String)

    @Query("SELECT * FROM home_sections")
    suspend fun getHomeSectionsSnapshot(): List<HomeSectionEntity>

    @Query("SELECT * FROM categories")
    suspend fun getCategoriesSnapshot(): List<CategoryEntity>

    @Query("SELECT * FROM audio_tracks")
    suspend fun getTracksSnapshot(): List<AudioTrackEntity>

    @Query("SELECT * FROM photo_items")
    suspend fun getPhotosSnapshot(): List<PhotoItemEntity>
}
