package com.example.data.cache

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class RevolutionAudioCache private constructor(private val context: Context) {

    private val streamCacheDir: File = File(context.cacheDir, STREAM_CACHE_DIR).apply {
        mkdirs()
        ensureNoMedia(this)
    }

    private val offlineAudioDir: File = File(context.filesDir, OFFLINE_AUDIO_DIR).apply {
        mkdirs()
        ensureNoMedia(this)
    }

    private val legacyOfflineAudioDir: File = File(context.cacheDir, OFFLINE_AUDIO_DIR)

    val seedAudioDir: File = File(context.cacheDir, SEED_AUDIO_DIR).apply {
        mkdirs()
        ensureNoMedia(this)
    }

    val internalMediaDir: File = File(context.filesDir, INTERNAL_IMAGES_DIR).apply {
        mkdirs()
        ensureNoMedia(this)
    }

    val internalGalleryPhotosDir: File = File(context.filesDir, INTERNAL_GALLERY_PHOTOS_DIR).apply {
        mkdirs()
        ensureNoMedia(this)
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val databaseProvider by lazy { StandaloneDatabaseProvider(context.applicationContext) }

    val simpleCache: SimpleCache by lazy {
        SimpleCache(
            streamCacheDir,
            LeastRecentlyUsedCacheEvictor(MAX_STREAM_CACHE_BYTES),
            databaseProvider
        )
    }

    fun buildCacheDataSourceFactory(): DataSource.Factory {
        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("REVOLUTION-Audio/1.0")
        val upstreamFactory = DefaultDataSource.Factory(context.applicationContext, httpFactory)

        return CacheDataSource.Factory()
            .setCache(simpleCache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun getOfflineAudioFile(trackId: String): File {
        val sanitized = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(offlineAudioDir, "$sanitized.rev")
    }

    fun getExistingOfflineAudioFile(trackId: String, recordedPath: String? = null): File? {
        if (!recordedPath.isNullOrBlank()) {
            val recorded = File(recordedPath)
            if (recorded.exists() && recorded.length() > 0L) return recorded
        }
        val primary = getOfflineAudioFile(trackId)
        if (primary.exists() && primary.length() > 0L) return primary

        val sanitized = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val legacy = File(legacyOfflineAudioDir, "$sanitized.rev")
        if (legacy.exists() && legacy.length() > 0L) return legacy
        return null
    }

    fun isCachedOffline(trackId: String): Boolean {
        return getExistingOfflineAudioFile(trackId) != null
    }

    suspend fun downloadTrackToInternalCache(
        trackId: String,
        sourceUri: String,
        onProgress: suspend (Int) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val targetFile = getOfflineAudioFile(trackId)
            val tempFile = File(offlineAudioDir, "${targetFile.name}.part")
            if (tempFile.exists()) tempFile.delete()

            val parsed = Uri.parse(sourceUri)
            when (parsed.scheme?.lowercase()) {
                "http", "https" -> {
                    val request = Request.Builder().url(sourceUri).build()
                    okHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            error("HTTP ${response.code}")
                        }
                        val body = response.body ?: error("Empty response body")
                        val totalBytes = body.contentLength()
                        var copied = 0L
                        var lastPct = -1
                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    output.write(buffer, 0, read)
                                    copied += read
                                    if (totalBytes > 0L) {
                                        val pct = ((copied * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                        if (pct != lastPct) {
                                            lastPct = pct
                                            onProgress(pct)
                                        }
                                    }
                                }
                                output.flush()
                            }
                        }
                    }
                }
                "file" -> {
                    val src = File(parsed.path ?: error("Invalid file path"))
                    val total = src.length().coerceAtLeast(1L)
                    copyWithProgress(src.inputStream(), tempFile, total, onProgress)
                }
                "content" -> {
                    val pfd = context.contentResolver.openAssetFileDescriptor(parsed, "r")
                    val total = pfd?.length ?: -1L
                    pfd?.close()
                    val stream = context.contentResolver.openInputStream(parsed)
                        ?: error("Cannot open audio URI")
                    copyWithProgress(stream, tempFile, total, onProgress)
                }
                else -> {
                    val src = File(sourceUri)
                    if (!src.exists()) error("Unsupported audio source: $sourceUri")
                    copyWithProgress(src.inputStream(), tempFile, src.length(), onProgress)
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(100)
            targetFile.absolutePath
        }
    }

    private suspend fun copyWithProgress(
        input: java.io.InputStream,
        dest: File,
        totalBytes: Long,
        onProgress: suspend (Int) -> Unit
    ) {
        var copied = 0L
        var lastPct = -1
        input.use { src ->
            FileOutputStream(dest).use { out ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = src.read(buffer)
                    if (read == -1) break
                    out.write(buffer, 0, read)
                    copied += read
                    val pct = if (totalBytes > 0L) {
                        ((copied * 100L) / totalBytes).toInt().coerceIn(0, 100)
                    } else {
                        50
                    }
                    if (pct != lastPct) {
                        lastPct = pct
                        onProgress(pct)
                    }
                }
                out.flush()
            }
        }
    }

    suspend fun removeOfflineAudio(trackId: String, localPath: String?) = withContext(Dispatchers.IO) {
        getOfflineAudioFile(trackId).let { if (it.exists()) it.delete() }
        val sanitized = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        File(legacyOfflineAudioDir, "$sanitized.rev").let { if (it.exists()) it.delete() }
        if (!localPath.isNullOrBlank()) {
            val file = File(localPath)
            val isInsideAppStorage = file.absolutePath.startsWith(context.filesDir.absolutePath) ||
                file.absolutePath.startsWith(context.cacheDir.absolutePath)
            if (file.exists() && isInsideAppStorage) {
                file.delete()
            }
        }
    }

    suspend fun importAdminAudioToInternal(sourceUri: Uri, id: String): String =
        withContext(Dispatchers.IO) {
            val sanitized = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val dest = File(offlineAudioDir, "admin_$sanitized.rev")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Failed to import selected audio")
            Uri.fromFile(dest).toString()
        }

    suspend fun importAdminImageToInternal(sourceUri: Uri, id: String): String =
        withContext(Dispatchers.IO) {
            val sanitized = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val dest = File(internalMediaDir, "img_$sanitized.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Failed to import selected image")
            Uri.fromFile(dest).toString()
        }

    suspend fun importBiographyPortraitFromUri(sourceUri: Uri): String =
        withContext(Dispatchers.IO) {
            val ext = resolveImageExtension(sourceUri)
            val fileName = "${BIOGRAPHY_PORTRAIT_PREFIX}${System.currentTimeMillis()}.$ext"
            val dest = File(internalMediaDir, fileName)
            val temp = File(internalMediaDir, "$fileName.part")
            if (temp.exists()) temp.delete()

            try {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(temp).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                } ?: error("Failed to read selected portrait photo")

                if (!temp.renameTo(dest)) {
                    temp.copyTo(dest, overwrite = true)
                    temp.delete()
                }
                cleanupOldBiographyPortraits(keepFileName = dest.name)
                Uri.fromFile(dest).toString()
            } catch (t: Throwable) {
                if (temp.exists()) temp.delete()
                throw t
            }
        }

    suspend fun saveProcessedBiographyPortrait(bitmap: Bitmap): String =
        withContext(Dispatchers.IO) {
            val fileName = "${BIOGRAPHY_PORTRAIT_PREFIX}${System.currentTimeMillis()}.png"
            val dest = File(internalMediaDir, fileName)
            val temp = File(internalMediaDir, "$fileName.part")
            if (temp.exists()) temp.delete()

            try {
                FileOutputStream(temp).use { output ->
                    val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                    if (!ok) error("Failed to encode portrait image")
                    output.flush()
                }
                if (!temp.renameTo(dest)) {
                    temp.copyTo(dest, overwrite = true)
                    temp.delete()
                }
                cleanupOldBiographyPortraits(keepFileName = dest.name)
                Uri.fromFile(dest).toString()
            } catch (t: Throwable) {
                if (temp.exists()) temp.delete()
                throw t
            }
        }

    suspend fun deleteBiographyCustomPortraits() = withContext(Dispatchers.IO) {
        cleanupOldBiographyPortraits(keepFileName = null)
    }

    private fun resolveImageExtension(sourceUri: Uri): String {
        val mime = context.contentResolver.getType(sourceUri)?.lowercase().orEmpty()
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase()
        val rawExt = fromMime ?: sourceUri.lastPathSegment
            ?.substringAfterLast('.', "")
            ?.lowercase()
        return when (rawExt) {
            "png", "webp", "jpeg", "jpg" -> if (rawExt == "jpeg") "jpg" else rawExt
            else -> "jpg"
        }
    }

    private fun cleanupOldBiographyPortraits(keepFileName: String?) {
        internalMediaDir.listFiles()?.forEach { file ->
            val matchesBiography = file.name.startsWith(BIOGRAPHY_PORTRAIT_PREFIX) ||
                file.name == LEGACY_BIOGRAPHY_PORTRAIT_FILE
            if (matchesBiography && file.name != keepFileName) {
                file.delete()
            }
        }
    }

    suspend fun calculateTotalInternalCacheBytes(): Long = withContext(Dispatchers.IO) {
        dirSize(streamCacheDir) +
            dirSize(offlineAudioDir) +
            dirSize(legacyOfflineAudioDir) +
            dirSize(internalGalleryPhotosDir)
    }

    suspend fun clearStreamingCacheOnly() = withContext(Dispatchers.IO) {
        streamCacheDir.listFiles()?.forEach { child ->
            if (child.name != ".nomedia" && !child.name.endsWith(".db")) {
                child.deleteRecursively()
            }
        }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile && it.name != ".nomedia" }.sumOf { it.length() }
    }

    private fun ensureNoMedia(dir: File) {
        val noMedia = File(dir, ".nomedia")
        if (!noMedia.exists()) {
            runCatching { noMedia.createNewFile() }
        }
    }

    companion object {
        private const val STREAM_CACHE_DIR = "revolution_stream_cache"
        private const val OFFLINE_AUDIO_DIR = "revolution_offline_audio"
        private const val SEED_AUDIO_DIR = "revolution_seed_audio"
        private const val INTERNAL_IMAGES_DIR = "revolution_covers"
        private const val INTERNAL_GALLERY_PHOTOS_DIR = "revolution_gallery_photos"
        private const val BIOGRAPHY_PORTRAIT_PREFIX = "img_biography_portrait_"
        private const val LEGACY_BIOGRAPHY_PORTRAIT_FILE = "img_biography_portrait.jpg"
        private const val MAX_STREAM_CACHE_BYTES = 512L * 1024L * 1024L

        @Volatile
        private var INSTANCE: RevolutionAudioCache? = null

        fun getInstance(context: Context): RevolutionAudioCache {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: RevolutionAudioCache(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
