package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.model.ContentType
import com.example.data.model.Episode
import com.example.data.preferences.OttStrings
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VelvetCharcoal
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    contentId: String,
    contentType: ContentType,
    title: String,
    posterUrl: String?,
    streamUrl: String,
    startPositionSeconds: Long,
    episodes: List<Episode>,
    initialEpisodeId: String?,
    strings: OttStrings,
    onSyncProgress: (
        contentId: String,
        contentType: ContentType,
        title: String,
        posterUrl: String?,
        episodeId: String?,
        seasonNumber: Long?,
        episodeNumber: Long?,
        progressSeconds: Long,
        durationSeconds: Long
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current

    var currentEpisodeIndex by remember(episodes, initialEpisodeId) {
        val idx = if (initialEpisodeId != null) episodes.indexOfFirst { it.id == initialEpisodeId } else -1
        mutableIntStateOf(idx)
    }

    val activeEpisode = episodes.getOrNull(currentEpisodeIndex)
    val activeStreamUrl = activeEpisode?.streamUrl ?: streamUrl
    val activeTitle = if (activeEpisode != null) "$title • S${activeEpisode.seasonNumber}E${activeEpisode.episodeNumber}: ${activeEpisode.title}" else title

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var currentPosMs by remember { mutableLongStateOf(startPositionSeconds * 1000L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isFullscreen by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var captionsEnabled by remember { mutableStateOf(true) }
    var maxVideoHeight by remember { mutableIntStateOf(Int.MAX_VALUE) }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var autoNextCountdown by remember { mutableIntStateOf(-1) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    // Load active stream URL whenever episode changes
    LaunchedEffect(activeStreamUrl) {
        playbackError = null
        isBuffering = true
        autoNextCountdown = -1
        val itemBuilder = MediaItem.Builder().setUri(activeStreamUrl)
        if (activeStreamUrl.contains(".m3u8", ignoreCase = true)) {
            itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        exoPlayer.setMediaItem(itemBuilder.build())
        exoPlayer.prepare()
        if (currentEpisodeIndex <= 0 && startPositionSeconds > 0L) {
            exoPlayer.seekTo(startPositionSeconds * 1000L)
        }
        exoPlayer.playWhenReady = true
    }

    // Apply speed, quality cap, and subtitle preference
    LaunchedEffect(playbackSpeed, maxVideoHeight, captionsEnabled) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, maxVideoHeight)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !captionsEnabled)
            .build()
    }

    // Fullscreen orientation & immersive system bars
    LaunchedEffect(isFullscreen) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, view)
        if (isFullscreen) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Player listener & lifecycle cleanup
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED && currentEpisodeIndex in 0 until episodes.lastIndex) {
                    autoNextCountdown = 5
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = error.localizedMessage ?: "Stream playback error"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val posSec = (exoPlayer.currentPosition / 1000L).coerceAtLeast(0L)
            val durSec = (exoPlayer.duration / 1000L).coerceAtLeast(1L)
            onSyncProgress(
                contentId,
                contentType,
                title,
                posterUrl,
                activeEpisode?.id,
                activeEpisode?.seasonNumber,
                activeEpisode?.episodeNumber,
                posSec,
                durSec
            )
            val activity = context as? Activity
            activity?.let {
                it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(it.window, view).show(WindowInsetsCompat.Type.systemBars())
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic progress ticker & Firestore watch history sync
    LaunchedEffect(exoPlayer, activeEpisode?.id) {
        var tick = 0
        while (true) {
            delay(1000L)
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            tick++
            if (tick % 10 == 0 && durationMs > 0L) {
                onSyncProgress(
                    contentId,
                    contentType,
                    title,
                    posterUrl,
                    activeEpisode?.id,
                    activeEpisode?.seasonNumber,
                    activeEpisode?.episodeNumber,
                    currentPosMs / 1000L,
                    durationMs / 1000L
                )
            }
            if (autoNextCountdown > 0) {
                autoNextCountdown--
                if (autoNextCountdown == 0 && currentEpisodeIndex in 0 until episodes.lastIndex) {
                    currentEpisodeIndex++
                    autoNextCountdown = -1
                }
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                controlsVisible = !controlsVisible
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                playerView.player = exoPlayer
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = CinemaCrimson,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (playbackError != null) {
            Surface(
                color = VelvetCharcoal.copy(alpha = 0.92f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text("Playback Error", style = MaterialTheme.typography.titleLarge, color = RoyalGold)
                    Spacer(Modifier.height(6.dp))
                    Text(playbackError!!, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            playbackError = null
                            exoPlayer.prepare()
                            exoPlayer.play()
                        }) {
                            Text(strings.retry)
                        }
                        M3TextButton(onClick = onBack) {
                            Text("Exit")
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.45f))
                    .systemBarsPadding()
                    .padding(16.dp)
            ) {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    Row {
                        IconButton(onClick = { captionsEnabled = !captionsEnabled }) {
                            Icon(
                                imageVector = if (captionsEnabled) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionDisabled,
                                contentDescription = strings.subtitlesLabel,
                                tint = if (captionsEnabled) RoyalGold else Color.White
                            )
                        }
                        IconButton(onClick = { showQualityDialog = true }) {
                            Icon(Icons.Rounded.HighQuality, contentDescription = strings.qualityLabel, tint = Color.White)
                        }
                        IconButton(onClick = { showSpeedDialog = true }) {
                            Icon(Icons.Rounded.Speed, contentDescription = strings.speedLabel, tint = Color.White)
                        }
                    }
                }

                // Center Playback Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    if (currentEpisodeIndex > 0) {
                        IconButton(onClick = { currentEpisodeIndex-- }) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = strings.previousEpisode, tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                    IconButton(onClick = {
                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                    }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(CinemaCrimson)
                            .clickable {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }
                            .testTag("player_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    IconButton(onClick = {
                        val maxDur = exoPlayer.duration.coerceAtLeast(0L)
                        exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(maxDur))
                    }) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                    if (currentEpisodeIndex in 0 until episodes.lastIndex) {
                        IconButton(onClick = { currentEpisodeIndex++ }) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = strings.nextEpisode, tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                }

                // Bottom Timeline & Fullscreen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    if (autoNextCountdown > 0 && currentEpisodeIndex in 0 until episodes.lastIndex) {
                        Surface(
                            color = CinemaCrimson,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(bottom = 8.dp)
                                .clickable {
                                    currentEpisodeIndex++
                                    autoNextCountdown = -1
                                }
                        ) {
                            Text(
                                text = "${strings.upNextIn} ${autoNextCountdown}s • ${strings.nextEpisode}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    val safeDur = durationMs.coerceAtLeast(1L).toFloat()
                    Slider(
                        value = currentPosMs.toFloat().coerceIn(0f, safeDur),
                        onValueChange = { newPos ->
                            currentPosMs = newPos.toLong()
                            exoPlayer.seekTo(newPos.toLong())
                        },
                        valueRange = 0f..safeDur,
                        colors = SliderDefaults.colors(
                            thumbColor = CinemaCrimson,
                            activeTrackColor = CinemaCrimson,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${formatDuration(currentPosMs)} / ${formatDuration(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${playbackSpeed}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGold,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            IconButton(
                                onClick = { isFullscreen = !isFullscreen },
                                modifier = Modifier.testTag("player_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Toggle Fullscreen",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = VelvetCharcoal,
            title = { Text(strings.speedLabel) },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playbackSpeed = spd
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = playbackSpeed == spd, onClick = {
                                playbackSpeed = spd
                                showSpeedDialog = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text("${spd}x")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }

    if (showQualityDialog) {
        val qualities = listOf(
            Int.MAX_VALUE to "Auto (Adaptive HLS)",
            1080 to "1080p Full HD",
            720 to "720p HD",
            480 to "480p SD"
        )
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            containerColor = VelvetCharcoal,
            title = { Text(strings.qualityLabel) },
            text = {
                Column {
                    qualities.forEach { (cap, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    maxVideoHeight = cap
                                    showQualityDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = maxVideoHeight == cap, onClick = {
                                maxVideoHeight = cap
                                showQualityDialog = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) { Text("Close") }
            }
        )
    }
}

private fun formatDuration(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) String.format("%d:%02d:%02d", hrs, mins, secs)
    else String.format("%02d:%02d", mins, secs)
}
