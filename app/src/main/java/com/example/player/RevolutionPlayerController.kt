package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.AudioTrackEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RevolutionRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Immutable
data class PlaybackUiState(
    val currentTrackId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleEnabled: Boolean = false,
    val queueTrackIds: List<String> = emptyList(),
    val currentQueueIndex: Int = -1,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerEndOfTrack: Boolean = false
)

class RevolutionPlayerController(
    private val context: Context,
    private val repository: RevolutionRepository,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var pendingSeekTargetMs: Long? = null
    private var pendingSeekElapsedMs: Long = 0L
    private var lastPositionPersistAtMs: Long = 0L

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_POSITION_DISCONTINUITY) ||
                events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)
            ) {
                pendingSeekTargetMs = null
            }
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && !player.isPlaying) {
                persistCurrentPosition(player)
            }
            syncFromPlayer(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            pendingSeekTargetMs = null
            if (_state.value.sleepTimerEndOfTrack &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            ) {
                mediaController?.pause()
                cancelSleepTimer()
            }
            mediaItem?.mediaId?.let { id ->
                scope.launch(Dispatchers.IO) {
                    repository.recordTrackPlayed(id)
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && _state.value.sleepTimerEndOfTrack) {
                cancelSleepTimer()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            android.util.Log.w("RevolutionPlayer", "Playback error: ${error.errorCodeName}", error)
            mediaController?.let { syncFromPlayer(it) }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(
            context,
            ComponentName(context, RevolutionPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromPlayer(controller)
                    startProgressPolling()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun disconnect() {
        mediaController?.let { persistCurrentPosition(it) }
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        progressJob?.cancel()
        progressJob = null
        mediaController?.removeListener(playerListener)
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    fun playTrack(track: AudioTrackEntity, queueTracks: List<AudioTrackEntity>) {
        val controller = mediaController ?: return
        persistCurrentPosition(controller)

        val orderedQueue = if (queueTracks.any { it.id == track.id }) {
            queueTracks
        } else {
            listOf(track) + queueTracks
        }
        val startIndex = orderedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val mediaItems = orderedQueue.map { toMediaItem(it) }

        scope.launch {
            val savedPos = runCatching {
                preferencesRepository.getSavedTrackPosition(track.id)
            }.getOrDefault(0L)
            val resumeStartMs = if (savedPos > 5_000L &&
                (track.durationMs <= 0L || savedPos < track.durationMs - 5_000L)
            ) {
                savedPos
            } else {
                0L
            }

            controller.setMediaItems(mediaItems, startIndex, resumeStartMs)
            controller.prepare()
            controller.play()

            launch(Dispatchers.IO) {
                repository.recordTrackPlayed(track.id)
            }
            syncFromPlayer(controller)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val totalMs = minutes * 60_000L
        _state.update {
            it.copy(
                sleepTimerRemainingMs = totalMs,
                sleepTimerEndOfTrack = false
            )
        }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (isActive && remaining > 0L) {
                delay(1_000L)
                remaining = (remaining - 1_000L).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            if (isActive) {
                mediaController?.let {
                    persistCurrentPosition(it)
                    it.pause()
                }
                cancelSleepTimer()
            }
        }
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _state.update {
            it.copy(
                sleepTimerRemainingMs = null,
                sleepTimerEndOfTrack = true
            )
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _state.update {
            it.copy(
                sleepTimerRemainingMs = null,
                sleepTimerEndOfTrack = false
            )
        }
    }

    /**
     * Appends [track] to the playback queue without interrupting current playback.
     * Returns true if added, false if already in queue and [allowDuplicate] is false.
     */
    fun addToQueue(track: AudioTrackEntity, allowDuplicate: Boolean = false): Boolean {
        val controller = mediaController ?: return false
        if (controller.mediaItemCount == 0) {
            playTrack(track, listOf(track))
            return true
        }
        if (!allowDuplicate) {
            for (i in 0 until controller.mediaItemCount) {
                if (controller.getMediaItemAt(i).mediaId == track.id) {
                    return false
                }
            }
        }
        controller.addMediaItem(toMediaItem(track))
        syncFromPlayer(controller)
        return true
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            persistCurrentPosition(controller)
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount && index != controller.currentMediaItemIndex) {
            controller.removeMediaItem(index)
            syncFromPlayer(controller)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) return
        controller.moveMediaItem(fromIndex, toIndex)
        syncFromPlayer(controller)
    }

    fun clearUpcomingQueue() {
        val controller = mediaController ?: return
        val currentIdx = controller.currentMediaItemIndex
        for (i in controller.mediaItemCount - 1 downTo 0) {
            if (i != currentIdx) {
                controller.removeMediaItem(i)
            }
        }
        syncFromPlayer(controller)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            persistCurrentPosition(controller)
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun skipBack15s() {
        val controller = mediaController ?: return
        if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
            controller.prepare()
        }
        val now = android.os.SystemClock.elapsedRealtime()
        val basePos = pendingSeekTargetMs?.takeIf { now - pendingSeekElapsedMs < 500L }
            ?: controller.currentPosition.coerceAtLeast(0L)
        val target = (basePos - RevolutionPlaybackService.SKIP_INTERVAL_MS).coerceAtLeast(0L)
        pendingSeekTargetMs = target
        pendingSeekElapsedMs = now
        controller.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun skipForward15s() {
        val controller = mediaController ?: return
        if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
            controller.prepare()
        }
        val now = android.os.SystemClock.elapsedRealtime()
        val basePos = pendingSeekTargetMs?.takeIf { now - pendingSeekElapsedMs < 500L }
            ?: controller.currentPosition.coerceAtLeast(0L)
        val duration = controller.duration.takeIf { it > 0L }
            ?: _state.value.durationMs.takeIf { it > 0L }
            ?: Long.MAX_VALUE
        val target = (basePos + RevolutionPlaybackService.SKIP_INTERVAL_MS).coerceAtMost(duration)
        pendingSeekTargetMs = target
        pendingSeekElapsedMs = now
        controller.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val target = positionMs.coerceAtLeast(0L)
        pendingSeekTargetMs = target
        pendingSeekElapsedMs = android.os.SystemClock.elapsedRealtime()
        controller.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun skipToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            persistCurrentPosition(controller)
            controller.seekToNextMediaItem()
            controller.play()
        }
    }

    fun skipToPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4_000L || !controller.hasPreviousMediaItem()) {
            controller.seekTo(0L)
        } else {
            persistCurrentPosition(controller)
            controller.seekToPreviousMediaItem()
        }
        controller.play()
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        syncFromPlayer(controller)
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncFromPlayer(controller)
    }

    fun setPlaybackSpeed(speed: Float) {
        val controller = mediaController ?: return
        controller.setPlaybackSpeed(speed)
        syncFromPlayer(controller)
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                mediaController?.let { controller ->
                    if (controller.isPlaying || controller.playbackState == Player.STATE_BUFFERING) {
                        val now = android.os.SystemClock.elapsedRealtime()
                        val pending = pendingSeekTargetMs?.takeIf { now - pendingSeekElapsedMs < 400L }
                        _state.update {
                            it.copy(
                                positionMs = pending ?: controller.currentPosition.coerceAtLeast(0L),
                                durationMs = controller.duration.coerceAtLeast(0L),
                                isPlaying = controller.isPlaying,
                                isBuffering = controller.playbackState == Player.STATE_BUFFERING
                            )
                        }
                        if (controller.isPlaying && now - lastPositionPersistAtMs >= 3_000L) {
                            lastPositionPersistAtMs = now
                            persistCurrentPosition(controller)
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun persistCurrentPosition(controller: Player) {
        val trackId = controller.currentMediaItem?.mediaId ?: return
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val dur = controller.duration.coerceAtLeast(0L)
        val effectivePos = if (dur > 0L && pos >= dur - 4_000L) 0L else pos
        scope.launch(Dispatchers.IO) {
            preferencesRepository.saveTrackPosition(trackId, effectivePos)
        }
    }

    private fun syncFromPlayer(player: Player) {
        val ids = (0 until player.mediaItemCount).map { idx ->
            player.getMediaItemAt(idx).mediaId
        }
        val now = android.os.SystemClock.elapsedRealtime()
        val pending = pendingSeekTargetMs?.takeIf { now - pendingSeekElapsedMs < 400L }
        _state.update {
            it.copy(
                currentTrackId = player.currentMediaItem?.mediaId,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = pending ?: player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.coerceAtLeast(0L),
                playbackSpeed = player.playbackParameters.speed,
                repeatMode = player.repeatMode,
                shuffleEnabled = player.shuffleModeEnabled,
                queueTrackIds = ids,
                currentQueueIndex = player.currentMediaItemIndex
            )
        }
    }

    private fun toMediaItem(track: AudioTrackEntity): MediaItem {
        val playableUri = repository.resolvePlayableUri(track)
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(
                track.collectionName.ifBlank {
                    if (track.audioType == com.example.data.local.AudioType.KIRTAN) "Kirtan" else "Katha"
                }
            )

        if (!track.coverUri.startsWith("drawable://")) {
            runCatching { Uri.parse(track.coverUri) }.getOrNull()?.let {
                metadataBuilder.setArtworkUri(it)
            }
        }

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(playableUri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }
}
