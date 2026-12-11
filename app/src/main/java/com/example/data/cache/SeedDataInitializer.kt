package com.example.data.cache

import android.net.Uri
import com.example.data.local.AboutUsEntity
import com.example.data.local.AboutUsPhotoEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.BiographyEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryKind
import com.example.data.local.HomeSectionEntity
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.PhotoCategoryEntity
import com.example.data.local.PhotoItemEntity
import com.example.data.local.PrivacyPolicyEntity
import com.example.data.local.RevolutionDao
import com.example.data.local.UserFavoriteEntity
import com.example.data.local.UserPlaylistEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

object SeedDataInitializer {

    suspend fun ensureSeeded(dao: RevolutionDao, audioCache: RevolutionAudioCache) =
        withContext(Dispatchers.IO) {
            val mastheadSection = HomeSectionEntity(
                sectionKey = "masthead",
                title = "Revolution",
                subtitle = "Kirtans & Kathas",
                coverUri = "drawable://app_icon_portrait",
                sortOrder = -1
            )
            dao.insertHomeSectionsIfAbsent(listOf(mastheadSection))

            dao.insertBiographyIfAbsent(
                BiographyEntity(
                    id = BiographyEntity.PRIMARY_ID,
                    title = "Who is Śrīpād Aindra Prabhu?",
                    portraitUri = "drawable://app_icon_portrait",
                    content = DEFAULT_BIOGRAPHY_CONTENT
                )
            )

            dao.insertAppSettingsIfAbsent(
                AppSettingsEntity(
                    id = AppSettingsEntity.PRIMARY_ID,
                    youtubeUrl = "",
                    instagramUrl = "",
                    whatsappUrl = "",
                    supportEmail = AppSettingsEntity.DEFAULT_SUPPORT_EMAIL
                )
            )

            val shouldSeedAboutUsPhotos = dao.countAboutUs() == 0
            dao.insertAboutUsIfAbsent(
                AboutUsEntity(
                    id = AboutUsEntity.PRIMARY_ID,
                    title = "About REVOLUTION",
                    content = DEFAULT_ABOUT_US_CONTENT
                )
            )
            if (shouldSeedAboutUsPhotos) {
                dao.insertAboutUsPhotosIfAbsent(
                    listOf(
                        AboutUsPhotoEntity(
                            id = "about_ph_1",
                            imageUri = "drawable://app_icon_portrait",
                            caption = "Śrīpād Aindra Prabhu leading ecstatic Harināma-Saṅkīrtana in Śrī Vṛndāvana Dhāma",
                            sortOrder = 0
                        ),
                        AboutUsPhotoEntity(
                            id = "about_ph_2",
                            imageUri = "drawable://cover_vrindavan_dusk",
                            caption = "Sacred evening sandhyā atmosphere at Śrī Kṛṣṇa-Balarāma Mandir",
                            sortOrder = 1
                        )
                    )
                )
            }

            dao.insertPrivacyPolicyIfAbsent(
                PrivacyPolicyEntity(
                    id = PrivacyPolicyEntity.PRIMARY_ID,
                    title = "Privacy Policy",
                    content = DEFAULT_PRIVACY_POLICY_CONTENT
                )
            )

            // Ensure existing installs clean up any legacy labels while preserving user edits
            if (dao.countTracks() > 0) {
                migrateLegacySeedCopy(dao)
                return@withContext
            }

            val seedDir = audioCache.seedAudioDir
            val now = System.currentTimeMillis()

            val drone1 = createHarmonicWavIfNeeded(File(seedDir, "kirtan_evening_darshan.wav"), baseHz = 138.59, seconds = 48)
            val drone2 = createHarmonicWavIfNeeded(File(seedDir, "kirtan_mangala_arati.wav"), baseHz = 146.83, seconds = 46)
            val drone3 = createHarmonicWavIfNeeded(File(seedDir, "kirtan_radha_shyam.wav"), baseHz = 164.81, seconds = 52)
            val drone4 = createHarmonicWavIfNeeded(File(seedDir, "kirtan_yamuna_pulse.wav"), baseHz = 130.81, seconds = 45)
            val drone5 = createHarmonicWavIfNeeded(File(seedDir, "katha_holy_name.wav"), baseHz = 174.61, seconds = 50)
            val drone6 = createHarmonicWavIfNeeded(File(seedDir, "katha_srimad_bhagavatam.wav"), baseHz = 196.00, seconds = 48)
            val drone7 = createHarmonicWavIfNeeded(File(seedDir, "katha_bhakti_essence.wav"), baseHz = 155.56, seconds = 47)

            val homeSections = listOf(
                mastheadSection,
                HomeSectionEntity(
                    sectionKey = "featured",
                    title = "Featured",
                    subtitle = "Kirtans & Kathas",
                    coverUri = "drawable://app_icon_portrait",
                    sortOrder = 0
                ),
                HomeSectionEntity(
                    sectionKey = "recently_played",
                    title = "Recently Played",
                    subtitle = "Continue listening",
                    coverUri = "drawable://cover_vrindavan_dusk",
                    sortOrder = 1
                ),
                HomeSectionEntity(
                    sectionKey = "recently_added",
                    title = "Recently Added",
                    subtitle = "Latest kirtans & kathas",
                    coverUri = "drawable://cover_24hour_kirtan",
                    sortOrder = 2
                ),
                HomeSectionEntity(
                    sectionKey = "collections",
                    title = "Collections",
                    subtitle = "Kirtans & Kathas",
                    coverUri = "drawable://cover_radha_shyam",
                    sortOrder = 3
                )
            )
            dao.insertHomeSectionsIfAbsent(homeSections)

            val categories = listOf(
                CategoryEntity(
                    id = "cat_k_24hr",
                    name = "Sacred Kirtans",
                    audioType = AudioType.KIRTAN,
                    kind = CategoryKind.CATEGORY,
                    description = "Hare Krishna Mahamantra kirtans at Krishna-Balaram Mandir",
                    coverUri = "drawable://cover_24hour_kirtan",
                    sortOrder = 0,
                    isFeatured = true
                ),
                CategoryEntity(
                    id = "cat_k_evening",
                    name = "Evening Sandhya Kirtans",
                    audioType = AudioType.KIRTAN,
                    kind = CategoryKind.COLLECTION,
                    description = "Deep meditative dusk ragas at Sri Vrindavan Dham",
                    coverUri = "drawable://cover_vrindavan_dusk",
                    sortOrder = 1,
                    isFeatured = true
                ),
                CategoryEntity(
                    id = "cat_k_radha",
                    name = "Sri Sri Radha-Shyamasundara",
                    audioType = AudioType.KIRTAN,
                    kind = CategoryKind.PLAYLIST,
                    description = "Intimate bhajans and heartfelt temple prayers",
                    coverUri = "drawable://cover_radha_shyam",
                    sortOrder = 2,
                    isFeatured = true
                ),
                CategoryEntity(
                    id = "cat_k_kartik",
                    name = "Kartika Vraja Parikrama",
                    audioType = AudioType.KIRTAN,
                    kind = CategoryKind.COLLECTION,
                    description = "Kartika month ecstasies & kartal rhythms",
                    coverUri = "drawable://cover_kartals_sacred",
                    sortOrder = 3,
                    isFeatured = false
                ),

                // Kathas
                CategoryEntity(
                    id = "cat_l_bhagavatam",
                    name = "Srimad-Bhagavatam Kathas",
                    audioType = AudioType.LECTURE,
                    kind = CategoryKind.CATEGORY,
                    description = "Verse-by-verse nectar on pure devotional service",
                    coverUri = "drawable://cover_lecture_scroll",
                    sortOrder = 0,
                    isFeatured = true
                ),
                CategoryEntity(
                    id = "cat_l_holy_name",
                    name = "Glories of the Holy Name",
                    audioType = AudioType.LECTURE,
                    kind = CategoryKind.COLLECTION,
                    description = "Namaparadha, sraddha, and chanting with attention",
                    coverUri = "drawable://app_icon_portrait",
                    sortOrder = 1,
                    isFeatured = true
                ),
                CategoryEntity(
                    id = "cat_l_raga",
                    name = "Raganuga Bhakti Kathas",
                    audioType = AudioType.LECTURE,
                    kind = CategoryKind.PLAYLIST,
                    description = "Deep insights into Srila Rupa Gosvami's teachings",
                    coverUri = "drawable://cover_radha_shyam",
                    sortOrder = 2,
                    isFeatured = false
                )
            )
            dao.insertCategoriesIfAbsent(categories)

            val tracks = listOf(
                AudioTrackEntity(
                    id = "trk_k_1",
                    title = "Hare Krishna Mahamantra — Sandhya Raga",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.KIRTAN,
                    categoryId = "cat_k_24hr",
                    collectionName = "Sacred Kirtans",
                    audioSourceUri = Uri.fromFile(drone1).toString(),
                    coverUri = "drawable://app_icon_portrait",
                    durationMs = 48_000L,
                    yearLabel = "Vrindavan • 2004",
                    isFeatured = true,
                    isFavorite = true,
                    lastPlayedAt = now - 3_600_000L,
                    addedAt = now - 10_000L,
                    featuredOrder = 0
                ),
                AudioTrackEntity(
                    id = "trk_k_2",
                    title = "Mangala Arati — Yamuna Dawn",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.KIRTAN,
                    categoryId = "cat_k_evening",
                    collectionName = "Evening Sandhya Kirtans",
                    audioSourceUri = Uri.fromFile(drone2).toString(),
                    coverUri = "drawable://cover_vrindavan_dusk",
                    durationMs = 46_000L,
                    yearLabel = "Vrindavan • 2007",
                    isFeatured = true,
                    lastPlayedAt = now - 7_200_000L,
                    addedAt = now - 20_000L,
                    featuredOrder = 1
                ),
                AudioTrackEntity(
                    id = "trk_k_3",
                    title = "Jaya Radha Madhava — Deep Temple Immersion",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.KIRTAN,
                    categoryId = "cat_k_radha",
                    collectionName = "Sri Sri Radha-Shyamasundara",
                    audioSourceUri = Uri.fromFile(drone3).toString(),
                    coverUri = "drawable://cover_radha_shyam",
                    durationMs = 52_000L,
                    yearLabel = "Vrindavan • 2009",
                    isFeatured = true,
                    addedAt = now - 30_000L,
                    featuredOrder = 2
                ),
                AudioTrackEntity(
                    id = "trk_k_4",
                    title = "Kartika Midnight Kirtan — Kartal Ecstasy",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.KIRTAN,
                    categoryId = "cat_k_kartik",
                    collectionName = "Kartika Vraja Parikrama",
                    audioSourceUri = Uri.fromFile(drone4).toString(),
                    coverUri = "drawable://cover_kartals_sacred",
                    durationMs = 45_000L,
                    yearLabel = "Vrindavan • 2008",
                    isFeatured = false,
                    addedAt = now - 40_000L,
                    featuredOrder = 3
                ),
                AudioTrackEntity(
                    id = "trk_k_5",
                    title = "Sri Guru Carana Padma — Temple Mandapa",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.KIRTAN,
                    categoryId = "cat_k_24hr",
                    collectionName = "Sacred Kirtans",
                    audioSourceUri = Uri.fromFile(drone1).toString(),
                    coverUri = "drawable://cover_24hour_kirtan",
                    durationMs = 48_000L,
                    yearLabel = "Vrindavan • 2010",
                    isFeatured = false,
                    addedAt = now - 50_000L,
                    featuredOrder = 4
                ),
                AudioTrackEntity(
                    id = "trk_l_1",
                    title = "The Revolution of Pure Devotional Kirtan",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.LECTURE,
                    categoryId = "cat_l_holy_name",
                    collectionName = "Glories of the Holy Name",
                    audioSourceUri = Uri.fromFile(drone5).toString(),
                    coverUri = "drawable://app_icon_portrait",
                    durationMs = 50_000L,
                    yearLabel = "Vrindavan • 2006",
                    isFeatured = true,
                    isFavorite = true,
                    lastPlayedAt = now - 5_400_000L,
                    addedAt = now - 15_000L,
                    featuredOrder = 3
                ),
                AudioTrackEntity(
                    id = "trk_l_2",
                    title = "Srimad-Bhagavatam 1.2.17 — Cleansing the Heart",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.LECTURE,
                    categoryId = "cat_l_bhagavatam",
                    collectionName = "Srimad-Bhagavatam Kathas",
                    audioSourceUri = Uri.fromFile(drone6).toString(),
                    coverUri = "drawable://cover_lecture_scroll",
                    durationMs = 48_000L,
                    yearLabel = "Krishna-Balaram Mandir • 2005",
                    isFeatured = true,
                    addedAt = now - 25_000L,
                    featuredOrder = 4
                ),
                AudioTrackEntity(
                    id = "trk_l_3",
                    title = "Following in the Footsteps of Vrajavasis",
                    artist = "Śrīpād Aindra Prabhu",
                    audioType = AudioType.LECTURE,
                    categoryId = "cat_l_raga",
                    collectionName = "Raganuga Bhakti Kathas",
                    audioSourceUri = Uri.fromFile(drone7).toString(),
                    coverUri = "drawable://cover_radha_shyam",
                    durationMs = 47_000L,
                    yearLabel = "Vrindavan • 2009",
                    isFeatured = false,
                    addedAt = now - 35_000L,
                    featuredOrder = 5
                )
            )
            dao.insertTracksIfAbsent(tracks)
            dao.insertListeningHistoryIfAbsent(
                tracks.mapNotNull { trk ->
                    trk.lastPlayedAt?.let { played ->
                        ListeningHistoryEntity(trackId = trk.id, playedAt = played)
                    }
                }
            )
            dao.insertUserFavoritesIfAbsent(
                tracks.filter { it.isFavorite }.map { trk ->
                    UserFavoriteEntity(
                        ownerKey = UserPlaylistEntity.DEFAULT_PROFILE_KEY,
                        trackId = trk.id,
                        addedAt = trk.addedAt
                    )
                }
            )

            val photoCategories = listOf(
                PhotoCategoryEntity(
                    id = "pcat_darshan",
                    name = "Śrīpād Aindra Prabhu Portraits",
                    coverUri = "drawable://app_icon_portrait",
                    sortOrder = 0
                ),
                PhotoCategoryEntity(
                    id = "pcat_vrindavan",
                    name = "Vrindavan & Kirtan Mandapa",
                    coverUri = "drawable://cover_vrindavan_dusk",
                    sortOrder = 1
                ),
                PhotoCategoryEntity(
                    id = "pcat_sacred_art",
                    name = "Sacred Mandalas & Manuscripts",
                    coverUri = "drawable://cover_24hour_kirtan",
                    sortOrder = 2
                )
            )
            dao.insertPhotoCategoriesIfAbsent(photoCategories)

            val photos = listOf(
                PhotoItemEntity(
                    id = "ph_1",
                    title = "Śrīpād Aindra Prabhu — Leading Kirtan",
                    categoryId = "pcat_darshan",
                    imageUri = "drawable://app_icon_portrait",
                    caption = "Krishna-Balaram Mandir, Sri Vrindavan Dham",
                    addedAt = now - 1000L
                ),
                PhotoItemEntity(
                    id = "ph_2",
                    title = "Vrindavan Twilight Samadhi Silhouette",
                    categoryId = "pcat_vrindavan",
                    imageUri = "drawable://cover_vrindavan_dusk",
                    caption = "Golden evening light over the sacred dham",
                    addedAt = now - 2000L
                ),
                PhotoItemEntity(
                    id = "ph_3",
                    title = "Kirtan Mandala",
                    categoryId = "pcat_sacred_art",
                    imageUri = "drawable://cover_24hour_kirtan",
                    caption = "Unbroken resonance of the Holy Name",
                    addedAt = now - 3000L
                ),
                PhotoItemEntity(
                    id = "ph_4",
                    title = "Sacred Lotus Offering",
                    categoryId = "pcat_sacred_art",
                    imageUri = "drawable://cover_radha_shyam",
                    caption = "Devotional meditation artwork",
                    addedAt = now - 4000L
                ),
                PhotoItemEntity(
                    id = "ph_5",
                    title = "Kartals of Vraja",
                    categoryId = "pcat_vrindavan",
                    imageUri = "drawable://cover_kartals_sacred",
                    caption = "Rhythm of kirtans",
                    addedAt = now - 5000L
                )
            )
            dao.insertPhotosIfAbsent(photos)
        }

    private suspend fun migrateLegacySeedCopy(dao: RevolutionDao) {
        dao.getHomeSectionsSnapshot().forEach { sec ->
            if (sec.sectionKey == "masthead" && sec.title == "REVOLUTION") {
                dao.upsertHomeSection(sec.copy(title = "Revolution"))
            } else if (sec.title.contains("24-Hour", ignoreCase = true) ||
                sec.subtitle.contains("24-Hour", ignoreCase = true) ||
                sec.subtitle.contains("Discourses", ignoreCase = true)
            ) {
                dao.upsertHomeSection(
                    sec.copy(
                        title = sec.title.replace("Featured Sanctuary", "Featured"),
                        subtitle = "Kirtans & Kathas"
                    )
                )
            }
        }
        dao.getCategoriesSnapshot().forEach { cat ->
            if (cat.name == "24-Hour Kirtan" || cat.name.contains("Classes")) {
                val updatedName = when (cat.id) {
                    "cat_k_24hr" -> "Sacred Kirtans"
                    "cat_l_bhagavatam" -> "Srimad-Bhagavatam Kathas"
                    else -> cat.name.replace("24-Hour ", "")
                }
                dao.upsertCategory(cat.copy(name = updatedName))
            }
        }
        dao.getTracksSnapshot().forEach { trk ->
            if (trk.title.contains("24-Hour") || trk.collectionName == "24-Hour Kirtan") {
                dao.upsertTrack(
                    trk.copy(
                        title = trk.title.replace("24-Hour Mandapa", "Temple Mandapa"),
                        collectionName = trk.collectionName.replace("24-Hour Kirtan", "Sacred Kirtans"),
                        artist = trk.artist.replace("Sripad Aindra Prabhu", "Śrīpād Aindra Prabhu")
                    )
                )
            }
        }
        dao.getPhotosSnapshot().forEach { ph ->
            if (ph.title.contains("24-Hour") || ph.caption.contains("24-hour", ignoreCase = true)) {
                dao.upsertPhoto(
                    ph.copy(
                        title = ph.title.replace("24-Hour ", ""),
                        caption = ph.caption.replace("of the 24-hour kirtan party", "of kirtans")
                    )
                )
            }
        }
    }

    private fun createHarmonicWavIfNeeded(file: File, baseHz: Double, seconds: Int): File {
        if (file.exists() && file.length() > 1024L) return file

        val sampleRate = 16000
        val numSamples = sampleRate * seconds
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize

        FileOutputStream(file).use { out ->
            val header = ByteArray(44)
            header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
            writeIntLE(header, 4, totalSize)
            header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
            header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
            writeIntLE(header, 16, 16)
            writeShortLE(header, 20, 1)
            writeShortLE(header, 22, 1)
            writeIntLE(header, 24, sampleRate)
            writeIntLE(header, 28, sampleRate * 2)
            writeShortLE(header, 32, 2)
            writeShortLE(header, 34, 16)
            header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
            writeIntLE(header, 40, dataSize)
            out.write(header)

            val buffer = ByteArray(4096)
            var bufIdx = 0
            val twoPi = 2.0 * PI
            val fifthHz = baseHz * 1.4983
            val octaveHz = baseHz * 2.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val fadeIn = (t / 1.5).coerceIn(0.0, 1.0)
                val fadeOut = ((seconds - t) / 1.5).coerceIn(0.0, 1.0)
                val breath = 0.78 + 0.22 * sin(twoPi * 0.25 * t)
                val wave = (
                    0.50 * sin(twoPi * baseHz * t) +
                        0.28 * sin(twoPi * fifthHz * t) +
                        0.15 * sin(twoPi * octaveHz * t) +
                        0.07 * sin(twoPi * (baseHz * 3.0) * t)
                    ) * fadeIn * fadeOut * breath

                val pcm = (wave * 7500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[bufIdx++] = (pcm and 0xFF).toByte()
                buffer[bufIdx++] = ((pcm shr 8) and 0xFF).toByte()
                if (bufIdx == buffer.size) {
                    out.write(buffer)
                    bufIdx = 0
                }
            }
            if (bufIdx > 0) out.write(buffer, 0, bufIdx)
            out.flush()
        }
        return file
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
    }

    private val DEFAULT_BIOGRAPHY_CONTENT = """
        # Inspirer of Harināma-Saṅkīrtana

        Śrīpād Aindra Prabhu dedicated his life to preaching and inspiring pure harināma-saṅkīrtana around the world. Through ecstatic, unbroken chanting of the Hare Kṛṣṇa Mahāmantra, he awakened countless hearts to the sweetness of Śrī Vṛndāvana Dhāma.

        # The 24-Hour Kīrtana Revolution

        Initiated by His Divine Grace A. C. Bhaktivedanta Swami Prabhupāda, Śrīpād Aindra Prabhu pioneered and sustained the famous 24-hour kīrtana at Kṛṣṇa-Balarāma Mandir in Vṛndāvana from 1986 until 2010, transforming the atmosphere of the temple mandapa into a vibrant center of continuous devotional absorption.

        # Teachings & Legacy

        He authored The Heart of Transcendental Book Distribution and left behind hundreds of deeply contemplative kīrtanas and kathās emphasizing attentive chanting, unalloyed devotion to Śrī Śrī Rādhā-Śyāmasundara, and spreading the yuga-dharma throughout the entire world.
    """.trimIndent()

    private val DEFAULT_ABOUT_US_CONTENT = """
        REVOLUTION is a 100% free, ad-free spiritual audio and darśana sanctuary created for devotees worldwide to listen deeply to the kīrtanas, bhajanas, and kathās of Śrīpād Aindra Prabhu.

        # Mission & Purpose

        Our mission is to preserve and share these sacred recordings in the highest available original audio and visual clarity—completely free of advertisements, subscriptions, or distractions. Every recording, playlist, and high-resolution photograph is curated to support uninterrupted meditation on the Holy Name.

        # Śrīpād Aindra Prabhu

        An empowered servant of His Divine Grace A. C. Bhaktivedanta Swami Prabhupāda, Śrīpād Aindra Prabhu revitalized continuous 24-hour Harināma-Saṅkīrtana in Śrī Vṛndāvana Dhāma beginning in 1986. His heartfelt rāgas, deep Śrīmad-Bhāgavatam realizations, and unwavering devotion continue to inspire a global spiritual revolution of pure chanting.

        # Pure Devotional Experience

        Whether streaming online or saving kīrtanas and kathās for offline listening during sādhana and travel, REVOLUTION is built to remain accessible, dignified, and serene across every device.
    """.trimIndent()

    private val DEFAULT_PRIVACY_POLICY_CONTENT = """
        Your privacy and peace of mind are sacred to us. REVOLUTION is designed as a 100% free, ad-free spiritual platform with zero account requirements and zero behavioral tracking.

        # Data Collection & User Privacy

        REVOLUTION does not require sign-in, user accounts, passwords, or personal registration to listen to kīrtanas, kathās, or view photographs. We collect zero personal analytics, zero behavioral profiles, and include zero third-party advertising SDKs.

        # Local Data Storage

        Your app preferences (theme mode, language selection), favourite tracks, saved playlists, and personal queues are stored locally on your device using Android Room database and Jetpack DataStore. Deleting the app clears this local data cleanly.

        # Listening History (72-Hour Retention)

        To help you resume recent kīrtanas and kathās, playback events are stored solely on your device. Listening history is automatically retained for 72 hours (3 days), after which older entries are automatically removed. You can also select and delete listening history entries manually at any time in More → Listening History.

        # Offline Downloads & Saved Photos

        Offline audio downloads are stored exclusively inside REVOLUTION’s private internal app storage (protected with .nomedia) so downloaded recordings play smoothly offline without cluttering other media apps, and can be deleted anytime in More → Downloads. When you explicitly tap "Save to Phone" on a photograph, only that chosen high-resolution image is exported to Pictures/REVOLUTION on your device.

        # Security

        Application code is protected with R8 optimization and strict sandbox isolation. Administrative publishing features inside Admin Studio are protected by SHA-256 PIN verification and backend/repository authorization checks.

        # Third-Party Services & Links

        Audio playback uses AndroidX Media3 (ExoPlayer) and high-resolution artwork rendering uses Coil with local caching. Media selection relies on the privacy-preserving system Android Photo Picker without broad storage permissions. External links (YouTube, Instagram, WhatsApp) and email support open in your device’s chosen apps only when you tap them.
    """.trimIndent()
}
