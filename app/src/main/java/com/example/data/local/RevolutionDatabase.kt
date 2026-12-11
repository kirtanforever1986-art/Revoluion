package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HomeSectionEntity::class,
        CategoryEntity::class,
        AudioTrackEntity::class,
        ListeningHistoryEntity::class,
        OfflineDownloadEntity::class,
        UserPlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        UserFavoriteEntity::class,
        UserFavoriteCollectionEntity::class,
        PhotoCategoryEntity::class,
        PhotoItemEntity::class,
        BiographyEntity::class,
        AppSettingsEntity::class,
        AboutUsEntity::class,
        AboutUsPhotoEntity::class,
        PrivacyPolicyEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class RevolutionDatabase : RoomDatabase() {
    abstract fun revolutionDao(): RevolutionDao

    companion object {
        @Volatile
        private var INSTANCE: RevolutionDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `listening_history` (
                        `trackId` TEXT NOT NULL,
                        `playedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `offline_downloads` (
                        `trackId` TEXT NOT NULL,
                        `localFilePath` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `downloadedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE `photo_items` ADD COLUMN `isDownloadedToPhone` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `photo_items` ADD COLUMN `savedMediaStoreUri` TEXT"
                )
                db.execSQL(
                    "ALTER TABLE `photo_items` ADD COLUMN `localGalleryPath` TEXT"
                )

                // Backfill existing listening history and downloaded tracks non-destructively
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `listening_history` (`trackId`, `playedAt`)
                    SELECT `id`, `lastPlayedAt` FROM `audio_tracks`
                    WHERE `lastPlayedAt` IS NOT NULL
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `offline_downloads` (`trackId`, `localFilePath`, `fileSizeBytes`, `downloadedAt`)
                    SELECT `id`, `localCachePath`, 0, `addedAt` FROM `audio_tracks`
                    WHERE `downloadState` = 'DOWNLOADED' AND `localCachePath` IS NOT NULL
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `audio_tracks` ADD COLUMN `featuredOrder` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE `user_playlists` ADD COLUMN `audioType` TEXT NOT NULL DEFAULT 'KIRTAN'"
                )
                db.execSQL(
                    "ALTER TABLE `user_playlists` ADD COLUMN `ownerKey` TEXT NOT NULL DEFAULT 'local_user'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_favorites` (
                        `ownerKey` TEXT NOT NULL,
                        `trackId` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`ownerKey`, `trackId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `user_favorites` (`ownerKey`, `trackId`, `addedAt`)
                    SELECT 'local_user', `id`, `addedAt` FROM `audio_tracks`
                    WHERE `isFavorite` = 1
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biography_content` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `portraitUri` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_settings` (
                        `id` TEXT NOT NULL,
                        `youtubeUrl` TEXT NOT NULL,
                        `instagramUrl` TEXT NOT NULL,
                        `whatsappUrl` TEXT NOT NULL,
                        `supportEmail` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `user_playlists` ADD COLUMN `sourceCategoryId` TEXT"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_favorite_collections` (
                        `ownerKey` TEXT NOT NULL,
                        `targetId` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`ownerKey`, `targetId`, `targetType`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `about_us_content` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `about_us_photos` (
                        `id` TEXT NOT NULL,
                        `imageUri` TEXT NOT NULL,
                        `caption` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `privacy_policy_content` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): RevolutionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RevolutionDatabase::class.java,
                    "revolution_sanctuary.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
