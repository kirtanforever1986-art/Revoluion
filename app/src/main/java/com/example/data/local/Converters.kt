package com.example.data.local

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromAudioType(value: AudioType): String = value.name

    @TypeConverter
    fun toAudioType(value: String): AudioType = AudioType.valueOf(value)

    @TypeConverter
    fun fromCategoryKind(value: CategoryKind): String = value.name

    @TypeConverter
    fun toCategoryKind(value: String): CategoryKind = CategoryKind.valueOf(value)

    @TypeConverter
    fun fromDownloadState(value: DownloadState): String = value.name

    @TypeConverter
    fun toDownloadState(value: String): DownloadState = DownloadState.valueOf(value)

    @TypeConverter
    fun fromFavoriteCollectionTargetType(value: FavoriteCollectionTargetType): String = value.name

    @TypeConverter
    fun toFavoriteCollectionTargetType(value: String): FavoriteCollectionTargetType =
        FavoriteCollectionTargetType.valueOf(value)
}
