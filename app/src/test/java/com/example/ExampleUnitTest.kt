package com.example

import com.example.data.cache.PhotoSaver
import com.example.data.local.AboutUsEntity
import com.example.data.local.AboutUsPhotoEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.AudioTrackEntity
import com.example.data.local.AudioType
import com.example.data.local.BiographyBlock
import com.example.data.local.BiographyBlockType
import com.example.data.local.BiographyContentCodec
import com.example.data.local.BiographyEntity
import com.example.data.local.DownloadState
import com.example.data.local.PrivacyPolicyEntity
import com.example.data.preferences.UserPreferences
import com.example.data.repository.RevolutionRepository
import com.example.ui.components.formatDuration
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun adminPinVerification_usesSha256Hash() {
        val defaultPrefs = UserPreferences()
        assertFalse(defaultPrefs.verifyAdminPin(""))
        assertFalse(defaultPrefs.verifyAdminPin("1986"))
        assertFalse(defaultPrefs.verifyAdminPin("0000"))
        assertEquals("Śrīpād Aindra Prabhu", defaultPrefs.splashTitle)

        val customPrefs = UserPreferences(adminPinHash = UserPreferences.sha256("testpin99"))
        assertTrue(customPrefs.verifyAdminPin("testpin99"))
        assertTrue(customPrefs.verifyAdminPin("  testpin99  "))
        assertFalse(customPrefs.verifyAdminPin("wrong"))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:48", formatDuration(48_000L))
        assertEquals("1:05:09", formatDuration(3_909_000L))
    }

    @Test
    fun historyRetention_keepsRecentWithin72HoursAndExpiresOlder() {
        val now = 1_700_000_000_000L
        val seventyOneHoursAgo = now - (71L * 60L * 60L * 1000L)
        val seventyTwoHoursExact = now - RevolutionRepository.HISTORY_RETENTION_MS
        val seventyThreeHoursAgo = now - (73L * 60L * 60L * 1000L)

        assertTrue(RevolutionRepository.isWithinHistoryWindow(seventyOneHoursAgo, now))
        assertTrue(RevolutionRepository.isWithinHistoryWindow(seventyTwoHoursExact, now))
        assertFalse(RevolutionRepository.isWithinHistoryWindow(seventyThreeHoursAgo, now))
    }

    @Test
    fun photoSaver_generatesDeterministicUniqueFilenames() {
        val first = PhotoSaver.deterministicGalleryFilename("ph_1", "Śrīpād Aindra Prabhu")
        val second = PhotoSaver.deterministicGalleryFilename("ph_1", "Śrīpād Aindra Prabhu")
        val other = PhotoSaver.deterministicGalleryFilename("ph_2", "Vrindavan Dusk")
        assertEquals(first, second)
        assertNotEquals(first, other)
        assertTrue(first.startsWith("REVOLUTION_"))
        assertTrue(first.endsWith(".jpg"))
    }

    @Test
    fun localization_supportsEnglishAndRussianAndRequiredCopy() {
        val en = stringsFor(AppLanguage.EN)
        val ru = stringsFor(AppLanguage.RU)
        assertEquals("Śrīpād Aindra Prabhu", en.splashName)
        assertEquals("Śrīpād Aindra Prabhu", ru.splashName)
        assertEquals("Revolution", en.appTitle)
        assertEquals("Revolution", ru.appTitle)
        assertEquals("Are you sure you want to leave Revolution?", en.exitDialogTitle)
        assertEquals("Stay in App", en.exitDialogStay)
        assertEquals("Exit App", en.exitDialogExit)
        assertEquals(
            "Only the last 3 days of listening history will be available. Older history will be automatically deleted.",
            en.historyRetentionNotice
        )
        assertEquals("30 min", en.sleepTimerMinutes(30))
        assertEquals("30 мин", ru.sleepTimerMinutes(30))
        assertTrue(ru.exitDialogTitle.isNotBlank())
        assertTrue(ru.historyRetentionNotice.isNotBlank())
    }

    @Test
    fun defaults_matchExpectedSupportEmailAndPrimaryIds() {
        val settings = AppSettingsEntity()
        assertEquals("kirtanforever1986@gmail.com", settings.supportEmail)
        assertEquals(AppSettingsEntity.PRIMARY_ID, settings.id)
        assertEquals("primary", BiographyEntity.PRIMARY_ID)
    }

    @Test
    fun supportEmailValidation_acceptsValidAndRejectsInvalidEmails() {
        assertTrue(RevolutionRepository.isValidEmailAddress("kirtanforever1986@gmail.com"))
        assertTrue(RevolutionRepository.isValidEmailAddress("  seva.team+support@revolution.org  "))
        assertFalse(RevolutionRepository.isValidEmailAddress(""))
        assertFalse(RevolutionRepository.isValidEmailAddress("not-an-email"))
        assertFalse(RevolutionRepository.isValidEmailAddress("missing@domain"))
        val en = stringsFor(AppLanguage.EN)
        val ru = stringsFor(AppLanguage.RU)
        assertTrue(en.editSupportEmailTitle.isNotBlank())
        assertTrue(ru.editSupportEmailTitle.isNotBlank())
    }

    @Test
    fun biographyContentCodec_parsesReordersAndSerializesSections() {
        val raw = """
            Introductory paragraph about Śrīpād Aindra Prabhu.

            # The 24-Hour Kīrtana Revolution

            First biographical description.

            # Teachings & Legacy

            Second biographical description.
        """.trimIndent()

        val parsed = BiographyContentCodec.parse(raw)
        assertEquals(5, parsed.size)
        assertEquals(BiographyBlockType.PARAGRAPH, parsed[0].type)
        assertEquals(BiographyBlockType.SUBHEADING, parsed[1].type)
        assertEquals("The 24-Hour Kīrtana Revolution", parsed[1].text)
        assertEquals(BiographyBlockType.PARAGRAPH, parsed[2].type)
        assertEquals(BiographyBlockType.SUBHEADING, parsed[3].type)
        assertEquals(BiographyBlockType.PARAGRAPH, parsed[4].type)

        val reordered = BiographyContentCodec.moveBlock(parsed, index = 2, direction = 2)
        assertEquals("First biographical description.", reordered[4].text)

        val withAddedAndDeleted = reordered
            .toMutableList()
            .apply {
                removeAt(0)
                add(BiographyBlock(id = "extra", type = BiographyBlockType.PARAGRAPH, text = "Added closing paragraph."))
            }

        val serialized = BiographyContentCodec.serialize(withAddedAndDeleted)
        val roundTripped = BiographyContentCodec.parse(serialized)
        assertEquals(5, roundTripped.size)
        assertEquals(BiographyBlockType.SUBHEADING, roundTripped[0].type)
        assertEquals("Added closing paragraph.", roundTripped.last().text)
    }

    @Test
    fun typographyScale_definesAllMaterialRolesWithGenerousLineHeights() {
        val styles = listOf(
            com.example.ui.theme.RevolutionTypography.displayLarge,
            com.example.ui.theme.RevolutionTypography.displayMedium,
            com.example.ui.theme.RevolutionTypography.headlineLarge,
            com.example.ui.theme.RevolutionTypography.headlineMedium,
            com.example.ui.theme.RevolutionTypography.headlineSmall,
            com.example.ui.theme.RevolutionTypography.titleLarge,
            com.example.ui.theme.RevolutionTypography.titleMedium,
            com.example.ui.theme.RevolutionTypography.titleSmall,
            com.example.ui.theme.RevolutionTypography.bodyLarge,
            com.example.ui.theme.RevolutionTypography.bodyMedium,
            com.example.ui.theme.RevolutionTypography.bodySmall,
            com.example.ui.theme.RevolutionTypography.labelLarge,
            com.example.ui.theme.RevolutionTypography.labelMedium,
            com.example.ui.theme.RevolutionTypography.labelSmall
        )
        styles.forEach { style ->
            assertTrue(style.lineHeight.value > style.fontSize.value)
        }
    }

    @Test
    fun playlistDownloadSummary_computesProgressCountsAndDeduplicates() {
        val t1 = AudioTrackEntity(
            id = "t1",
            title = "Kirtan 1",
            audioType = AudioType.KIRTAN,
            categoryId = "c1",
            audioSourceUri = "https://example.com/1.mp3",
            coverUri = "drawable://cover_24hour_kirtan",
            downloadState = DownloadState.DOWNLOADED,
            downloadProgress = 100
        )
        val t2 = AudioTrackEntity(
            id = "t2",
            title = "Kirtan 2",
            audioType = AudioType.KIRTAN,
            categoryId = "c1",
            audioSourceUri = "https://example.com/2.mp3",
            coverUri = "drawable://cover_24hour_kirtan",
            downloadState = DownloadState.DOWNLOADING,
            downloadProgress = 50
        )
        val t3 = AudioTrackEntity(
            id = "t3",
            title = "Kirtan 3",
            audioType = AudioType.KIRTAN,
            categoryId = "c1",
            audioSourceUri = "https://example.com/3.mp3",
            coverUri = "drawable://cover_24hour_kirtan",
            downloadState = DownloadState.FAILED,
            downloadProgress = 0
        )

        val empty = RevolutionRepository.summarizePlaylistDownloads(emptyList())
        assertEquals(0, empty.totalCount)
        assertFalse(empty.isAllDownloaded)

        val mixed = RevolutionRepository.summarizePlaylistDownloads(listOf(t1, t1, t2, t3))
        assertEquals(3, mixed.totalCount)
        assertEquals(1, mixed.downloadedCount)
        assertEquals(1, mixed.downloadingCount)
        assertEquals(1, mixed.failedCount)
        assertEquals(50, mixed.averageProgressPercent)
        assertTrue(mixed.isAnyDownloading)
        assertFalse(mixed.isAllDownloaded)

        val completed = RevolutionRepository.summarizePlaylistDownloads(listOf(t1))
        assertTrue(completed.isAllDownloaded)
        assertFalse(completed.isAnyDownloading)
    }

    @Test
    fun playlistAndCategoryActionStrings_arePopulatedInEnglishAndRussian() {
        val en = stringsFor(AppLanguage.EN)
        val ru = stringsFor(AppLanguage.RU)
        assertTrue(en.savePlaylist.isNotBlank())
        assertTrue(en.downloadPlaylist.isNotBlank())
        assertTrue(en.favouritePlaylistsAndCategories.isNotBlank())
        assertTrue(en.playlistDownloadingProgress(2, 5).contains("2/5"))
        assertTrue(ru.savePlaylist.isNotBlank())
        assertTrue(ru.downloadPlaylist.isNotBlank())
        assertTrue(ru.favouritePlaylistsAndCategories.isNotBlank())
        assertTrue(ru.playlistDownloadingProgress(2, 5).contains("2/5"))
    }

    @Test
    fun aboutUsAndPrivacyPolicy_modelsAndStringsAreConfiguredProperly() {
        assertEquals("primary", AboutUsEntity.PRIMARY_ID)
        assertEquals("primary", PrivacyPolicyEntity.PRIMARY_ID)

        val photo = AboutUsPhotoEntity(
            id = "about_ph_test",
            imageUri = "drawable://app_icon_portrait",
            caption = "Sri Vrindavan Dham",
            sortOrder = 0
        )
        assertEquals(0, photo.sortOrder)

        val en = stringsFor(AppLanguage.EN)
        val ru = stringsFor(AppLanguage.RU)
        assertEquals("About Us", en.aboutUs)
        assertEquals("Privacy Policy", en.privacyPolicy)
        assertEquals("Play", en.playLabel)
        assertEquals("Download", en.downloadLabel)
        assertEquals("Share", en.shareLabel)
        assertTrue(en.editAboutUs.isNotBlank())
        assertTrue(en.editPrivacyPolicy.isNotBlank())
        assertTrue(en.lastUpdatedLabel("Dec 11, 2026").contains("Dec 11, 2026"))
        assertTrue(ru.aboutUs.isNotBlank())
        assertTrue(ru.privacyPolicy.isNotBlank())
        assertTrue(ru.editAboutUs.isNotBlank())
        assertTrue(ru.editPrivacyPolicy.isNotBlank())
    }
}
