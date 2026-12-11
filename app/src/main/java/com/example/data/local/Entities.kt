package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AudioType {
    KIRTAN,
    LECTURE
}

enum class CategoryKind {
    CATEGORY,
    PLAYLIST,
    COLLECTION
}

enum class DownloadState {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
    FAILED
}

@Immutable
@Entity(tableName = "home_sections")
data class HomeSectionEntity(
    @PrimaryKey val sectionKey: String,
    val title: String,
    val subtitle: String = "",
    val coverUri: String,
    val sortOrder: Int
)

@Immutable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val audioType: AudioType,
    val kind: CategoryKind,
    val description: String = "",
    val coverUri: String,
    val sortOrder: Int = 0,
    val isFeatured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "audio_tracks")
data class AudioTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String = "Śrīpād Aindra Prabhu",
    val audioType: AudioType,
    val categoryId: String,
    val collectionName: String = "",
    val audioSourceUri: String,
    val coverUri: String,
    val durationMs: Long = 0L,
    val yearLabel: String = "",
    val isFeatured: Boolean = false,
    val isFavorite: Boolean = false,
    val downloadState: DownloadState = DownloadState.NOT_DOWNLOADED,
    val downloadProgress: Int = 0,
    val localCachePath: String? = null,
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val featuredOrder: Int = 0
)

@Immutable
@Entity(tableName = "listening_history")
data class ListeningHistoryEntity(
    @PrimaryKey val trackId: String,
    val playedAt: Long
)

@Immutable
@Entity(tableName = "offline_downloads")
data class OfflineDownloadEntity(
    @PrimaryKey val trackId: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAt: Long
)

@Immutable
@Entity(tableName = "user_playlists")
data class UserPlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val coverUri: String,
    val createdAt: Long = System.currentTimeMillis(),
    val audioType: AudioType = AudioType.KIRTAN,
    val ownerKey: String = DEFAULT_PROFILE_KEY,
    val sourceCategoryId: String? = null
) {
    companion object {
        const val DEFAULT_PROFILE_KEY = "local_user"
    }
}

@Immutable
@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "user_favorites",
    primaryKeys = ["ownerKey", "trackId"]
)
data class UserFavoriteEntity(
    val ownerKey: String,
    val trackId: String,
    val addedAt: Long = System.currentTimeMillis()
)

enum class FavoriteCollectionTargetType {
    CATEGORY,
    PLAYLIST
}

@Immutable
@Entity(
    tableName = "user_favorite_collections",
    primaryKeys = ["ownerKey", "targetId", "targetType"]
)
data class UserFavoriteCollectionEntity(
    val ownerKey: String,
    val targetId: String,
    val targetType: FavoriteCollectionTargetType,
    val addedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "photo_categories")
data class PhotoCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val coverUri: String,
    val sortOrder: Int = 0
)

@Immutable
@Entity(tableName = "photo_items")
data class PhotoItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val categoryId: String,
    val imageUri: String,
    val caption: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    val isDownloadedToPhone: Boolean = false,
    val savedMediaStoreUri: String? = null,
    val localGalleryPath: String? = null
)

@Immutable
@Entity(tableName = "biography_content")
data class BiographyEntity(
    @PrimaryKey val id: String = PRIMARY_ID,
    val title: String,
    val portraitUri: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val PRIMARY_ID = "primary"
    }
}

@Immutable
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: String = PRIMARY_ID,
    val youtubeUrl: String = "",
    val instagramUrl: String = "",
    val whatsappUrl: String = "",
    val supportEmail: String = DEFAULT_SUPPORT_EMAIL,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val PRIMARY_ID = "default"
        const val DEFAULT_SUPPORT_EMAIL = "kirtanforever1986@gmail.com"
    }
}

@Immutable
@Entity(tableName = "about_us_content")
data class AboutUsEntity(
    @PrimaryKey val id: String = PRIMARY_ID,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val PRIMARY_ID = "primary"
    }
}

@Immutable
@Entity(tableName = "about_us_photos")
data class AboutUsPhotoEntity(
    @PrimaryKey val id: String,
    val imageUri: String,
    val caption: String = "",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "privacy_policy_content")
data class PrivacyPolicyEntity(
    @PrimaryKey val id: String = PRIMARY_ID,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val PRIMARY_ID = "primary"
    }
}

