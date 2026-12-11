package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.cache.RevolutionAudioCache
import com.example.data.local.RevolutionDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RevolutionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class RevolutionApp : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val audioCache: RevolutionAudioCache by lazy { RevolutionAudioCache.getInstance(this) }
    val database: RevolutionDatabase by lazy { RevolutionDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: RevolutionRepository by lazy {
        RevolutionRepository(
            context = this,
            dao = database.revolutionDao(),
            audioCache = audioCache,
            isAdminUnlockedProvider = { preferencesRepository.isAdminUnlockedNow() }
        )
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.initializeSeedData()
            repository.purgeExpiredListeningHistory()
            repository.reconcileOfflineDownloads()
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "revolution_image_cache"))
                    .maxSizeBytes(80L * 1024L * 1024L)
                    .build()
            }
            .crossfade(150)
            .respectCacheHeaders(false)
            .build()
    }
}
