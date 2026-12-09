package ir.sina.harmonia.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import ir.sina.harmonia.data.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class QueueItem(
    val index: Int,
    val title: String,
    val artist: String,
    val artwork: Uri?
)

data class PlayerState(
    val songId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val artwork: Uri? = null,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Boolean = false,
    val speed: Float = 1f,
    val sleepMinutes: Int = 0,
    val queue: List<QueueItem> = emptyList()
)

data class Playhead(
    val fraction: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class PlayerConnection(context: Context) {
    private val future = MediaController.Builder(
        context,
        SessionToken(context, ComponentName(context, PlaybackService::class.java))
    ).buildAsync()

    private var controller: MediaController? = null
    private val mutableState = MutableStateFlow(PlayerState())
    val state = mutableState.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private val sleepRunnable = Runnable {
        controller?.pause()
        mutableState.value = mutableState.value.copy(sleepMinutes = 0)
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish(player)
    }

    init {
        future.addListener(
            {
                if (!future.isCancelled) {
                    controller = future.get().also {
                        it.addListener(listener)
                        publish(it)
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    private fun publish(player: Player) {
        val item = player.currentMediaItem
        mutableState.value = mutableState.value.copy(
            songId = item?.mediaId?.toLongOrNull(),
            title = item?.mediaMetadata?.title?.toString().orEmpty(),
            artist = item?.mediaMetadata?.artist?.toString().orEmpty(),
            artwork = item?.mediaMetadata?.artworkUri,
            isPlaying = player.isPlaying,
            shuffle = player.shuffleModeEnabled,
            repeat = player.repeatMode == Player.REPEAT_MODE_ALL,
            speed = player.playbackParameters.speed,
            queue = buildQueue(player)
        )
    }

    private fun buildQueue(player: Player): List<QueueItem> {
        val timeline = player.currentTimeline
        if (timeline.isEmpty) return emptyList()
        val items = mutableListOf<QueueItem>()
        var index = player.currentMediaItemIndex
        var guard = 0
        while (index != C.INDEX_UNSET && guard < 30) {
            val meta = player.getMediaItemAt(index).mediaMetadata
            items += QueueItem(
                index = index,
                title = meta.title?.toString().orEmpty(),
                artist = meta.artist?.toString().orEmpty(),
                artwork = meta.artworkUri
            )
            index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
            guard++
        }
        return items
    }

    fun play(songs: List<Song>, index: Int, shuffle: Boolean = false) {
        val player = controller ?: return
        if (index !in songs.indices) return
        player.shuffleModeEnabled = shuffle
        player.setMediaItems(songs.map { it.toMediaItem() }, index, 0L)
        player.prepare()
        player.play()
    }

    fun toggle() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
            player.prepare()
            player.play()
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun toggleRepeat() {
        controller?.let {
            it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ALL) {
                Player.REPEAT_MODE_OFF
            } else {
                Player.REPEAT_MODE_ALL
            }
        }
    }

    fun playhead(): Playhead {
        val player = controller ?: return Playhead()
        val duration = player.duration.let { if (it == C.TIME_UNSET || it < 0) 0L else it }
        val position = player.currentPosition.coerceAtLeast(0L)
        val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
        return Playhead(fraction, position, duration)
    }

    fun seek(fraction: Float) {
        val player = controller ?: return
        if (player.duration > 0) player.seekTo((player.duration * fraction).toLong())
    }

    /** Podcast-style jump; negative seconds go back. */
    fun skipBy(seconds: Int) {
        val player = controller ?: return
        val duration = player.duration
        var target = (player.currentPosition + seconds * 1000L).coerceAtLeast(0L)
        if (duration > 0) target = target.coerceAtMost(duration)
        player.seekTo(target)
    }

    fun seekToMs(ms: Long) {
        controller?.seekTo(ms.coerceAtLeast(0L))
    }

    fun setSpeed(speed: Float) {
        controller?.setPlaybackSpeed(speed)
    }

    fun skipTo(index: Int) {
        controller?.let {
            if (index in 0 until it.mediaItemCount) it.seekToDefaultPosition(index)
        }
    }

    fun clearQueue() {
        val player = controller ?: return
        val current = player.currentMediaItemIndex
        if (current + 1 < player.mediaItemCount) player.removeMediaItems(current + 1, player.mediaItemCount)
        if (current > 0) player.removeMediaItems(0, current)
    }

    fun setSleep(minutes: Int) {
        handler.removeCallbacks(sleepRunnable)
        if (minutes > 0) handler.postDelayed(sleepRunnable, minutes * 60_000L)
        mutableState.value = mutableState.value.copy(sleepMinutes = minutes)
    }

    fun release() {
        handler.removeCallbacks(sleepRunnable)
        controller?.removeListener(listener)
        MediaController.releaseFuture(future)
        controller = null
    }

    private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setArtworkUri(artwork)
                .build()
        )
        .build()
}
