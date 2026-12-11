package com.example.data.cache

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

sealed class PhotoSaveResult {
    data class Saved(val mediaStoreUri: Uri, val localPath: String) : PhotoSaveResult()
    data class AlreadySaved(val mediaStoreUri: Uri, val localPath: String) : PhotoSaveResult()
}

object PhotoSaver {

    fun deterministicGalleryFilename(photoId: String, title: String): String {
        val safeTitle = title
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "sacred_photo" }
        val safeId = photoId
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(16)
            .ifBlank { "item" }
        return "REVOLUTION_${safeTitle}_${safeId}.jpg"
    }

    suspend fun savePhotoToPhone(
        context: Context,
        photoId: String,
        imageUri: String,
        title: String,
        existingMediaStoreUri: String?,
        existingLocalPath: String?,
        internalGalleryDir: File
    ): Result<PhotoSaveResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val filename = deterministicGalleryFilename(photoId, title)
            val internalFile = ensureInternalPhotoCopy(
                context = context,
                photoId = photoId,
                imageUri = imageUri,
                existingLocalPath = existingLocalPath,
                internalGalleryDir = internalGalleryDir
            )

            // 1. Check if previously saved URI still resolves in MediaStore
            val existingValidUri = existingMediaStoreUri
                ?.takeIf { it.isNotBlank() }
                ?.let { Uri.parse(it) }
                ?.takeIf { uriExists(context, it) }
                ?: findExistingMediaStorePhoto(context, filename)

            if (existingValidUri != null) {
                return@runCatching PhotoSaveResult.AlreadySaved(
                    mediaStoreUri = existingValidUri,
                    localPath = internalFile.absolutePath
                )
            }

            // 2. Save cleanly into Pictures/REVOLUTION via MediaStore
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/REVOLUTION"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val destUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry")

            try {
                resolver.openOutputStream(destUri)?.use { out ->
                    writePhotoBytes(context, internalFile.absolutePath, out)
                    out.flush()
                } ?: error("Unable to open output stream")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(destUri, values, null, null)
                }
                PhotoSaveResult.Saved(
                    mediaStoreUri = destUri,
                    localPath = internalFile.absolutePath
                )
            } catch (t: Throwable) {
                resolver.delete(destUri, null, null)
                throw t
            }
        }
    }

    private fun ensureInternalPhotoCopy(
        context: Context,
        photoId: String,
        imageUri: String,
        existingLocalPath: String?,
        internalGalleryDir: File
    ): File {
        if (!existingLocalPath.isNullOrBlank()) {
            val prev = File(existingLocalPath)
            if (prev.exists() && prev.length() > 0L) return prev
        }
        internalGalleryDir.mkdirs()
        val sanitized = photoId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val dest = File(internalGalleryDir, "photo_${sanitized}.jpg")
        if (dest.exists() && dest.length() > 0L) return dest

        FileOutputStream(dest).use { out ->
            writePhotoBytes(context, imageUri, out)
            out.flush()
        }
        return dest
    }

    private fun writePhotoBytes(
        context: Context,
        sourceUri: String,
        out: OutputStream
    ) {
        val resolver = context.contentResolver
        when {
            sourceUri.startsWith("drawable://") -> {
                val resId = resolveDrawableId(sourceUri)
                val drawable = ContextCompat.getDrawable(context, resId)
                    ?: error("Drawable not found")
                val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                    drawable.bitmap
                } else {
                    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
                    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1080
                    Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                        val canvas = Canvas(bmp)
                        drawable.setBounds(0, 0, canvas.width, canvas.height)
                        drawable.draw(canvas)
                    }
                }
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
            }
            sourceUri.startsWith("file://") -> {
                val path = Uri.parse(sourceUri).path ?: error("Invalid file URI")
                File(path).inputStream().use { it.copyTo(out) }
            }
            sourceUri.startsWith("content://") -> {
                resolver.openInputStream(Uri.parse(sourceUri))?.use { it.copyTo(out) }
                    ?: error("Cannot open content URI")
            }
            else -> {
                val file = File(sourceUri)
                if (file.exists()) {
                    file.inputStream().use { it.copyTo(out) }
                } else {
                    error("Unsupported image source")
                }
            }
        }
    }

    private fun uriExists(context: Context, uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.Images.Media._ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)
    }

    private fun findExistingMediaStorePhoto(context: Context, filename: String): Uri? {
        return runCatching {
            val projection = arrayOf(MediaStore.Images.Media._ID)
            val selection: String
            val selectionArgs: Array<String>
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                selection = "${MediaStore.Images.Media.DISPLAY_NAME} = ? AND ${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
                selectionArgs = arrayOf(filename, "%REVOLUTION%")
            } else {
                selection = "${MediaStore.Images.Media.DISPLAY_NAME} = ?"
                selectionArgs = arrayOf(filename)
            }
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val id = cursor.getLong(idCol)
                    ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                } else null
            }
        }.getOrNull()
    }

    fun resolveDrawableId(uri: String): Int {
        return when (uri.removePrefix("drawable://")) {
            "app_icon_portrait" -> R.drawable.app_icon_portrait
            "cover_vrindavan_dusk" -> R.drawable.cover_vrindavan_dusk
            "cover_24hour_kirtan" -> R.drawable.cover_24hour_kirtan
            "cover_kartals_sacred" -> R.drawable.cover_kartals_sacred
            "cover_radha_shyam" -> R.drawable.cover_radha_shyam
            "cover_lecture_scroll" -> R.drawable.cover_lecture_scroll
            else -> R.drawable.app_icon_portrait
        }
    }
}
