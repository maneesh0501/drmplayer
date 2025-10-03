package com.example.drm.ui

import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.drm.model.VideoTrackOption
import com.example.drm.utils.buildVideoOptionsFromTrackSelector
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.PlaybackException
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.source.TrackGroupArray
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.ui.PlayerView
import com.google.android.exoplayer2.util.MimeTypes

@Composable
fun PlayerScreen(
    manifestUrl: String,
    licenseUrl: String,
    onPlayerReady: (ExoPlayer, DefaultTrackSelector) -> Unit,
    getPlayer: () -> ExoPlayer?
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var trackSelector by remember { mutableStateOf<DefaultTrackSelector?>(null) }
    var videoOptions by remember { mutableStateOf<List<VideoTrackOption>>(emptyList()) }
    var infoText by remember { mutableStateOf("Loading...") }

    DisposableEffect(lifecycleOwner) {

        val selectorInstance = DefaultTrackSelector(context)
        val playerInstance = ExoPlayer.Builder(context)
            .setTrackSelector(selectorInstance)
            .build()

        // Check if we have a license URL for DRM content
        val mediaItem = if (licenseUrl.isNotEmpty()) {
            val drmConfig = MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                .setLicenseUri(licenseUrl)
                .build()

            MediaItem.Builder()
                .setUri(manifestUrl)
                .setDrmConfiguration(drmConfig)
                .setMimeType(MimeTypes.APPLICATION_MPD)
                .build()
        } else {
            val mediaItemBuilder = MediaItem.Builder().setUri(manifestUrl)

            when {
                manifestUrl.endsWith(".mpd", ignoreCase = true) -> {
                    mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
                }
                manifestUrl.endsWith(".mp4", ignoreCase = true) -> {
                    // No need to set MIME type for MP4, ExoPlayer can auto-detect
                }
                else -> {
                    Log.d("DRMPlayer", "Unknown content type, letting ExoPlayer auto-detect")
                }
            }

            mediaItemBuilder.build()
        }

        playerInstance.setMediaItem(mediaItem)
        playerInstance.prepare()
        playerInstance.playWhenReady = true

        exoPlayer = playerInstance
        trackSelector = selectorInstance
        onPlayerReady(playerInstance, selectorInstance)

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_IDLE -> {
                        infoText = "Player idle"
                    }
                    Player.STATE_BUFFERING -> {
                        infoText = "Buffering..."
                    }
                    Player.STATE_READY -> {
                        // Player is ready, we can access track information
                        val mappedTrackInfo = selectorInstance.currentMappedTrackInfo
                        if (mappedTrackInfo != null) {
                            // Build video options from track selector
                            videoOptions = buildVideoOptionsFromTrackSelector(selectorInstance)
                            infoText = if (videoOptions.isNotEmpty()) {
                                "Tap a resolution to select it. Found ${videoOptions.size} options."
                            } else {
                                "Player ready - no video tracks found"
                            }
                        } else {
                            infoText = "Player ready - no track info available"
                        }
                    }
                    Player.STATE_ENDED -> {
                        infoText = "Playback ended"
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                when (error.errorCode) {
                    PlaybackException.ERROR_CODE_DRM_DEVICE_REVOKED -> {
                        infoText = "DRM Error: Device revoked"
                    }
                    PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED -> {
                        infoText = "DRM Error: License acquisition failed"
                    }
                    PlaybackException.ERROR_CODE_DRM_PROVISIONING_FAILED -> {
                        infoText = "DRM Error: Provisioning failed"
                    }
                    PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR -> {
                        infoText = "DRM Error: System error"
                    }
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> {
                        infoText = "Network Error: Connection failed"
                    }
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> {
                        infoText = "Network Error: Connection timeout"
                    }
                    else -> {
                        infoText = "Playback error: ${error.message}"
                    }
                }
            }

            override fun onIsLoadingChanged(isLoading: Boolean) {
                if (isLoading) {
                    infoText = "Loading content..."
                }
            }
        }

        playerInstance.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) playerInstance.pause()
            if (event == Lifecycle.Event.ON_DESTROY) playerInstance.release()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            playerInstance.removeListener(listener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            playerInstance.release()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        useController = true
                        player = exoPlayer
                    }
                },
                update = { view -> view.player = exoPlayer },
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(text = infoText, modifier = Modifier.padding(8.dp))
        Divider()

        Text(
            "Available Resolutions:",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(8.dp)
        )

        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
            items(videoOptions) { option ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clickable {
                            Log.d("DRMPlayer", "Resolution clicked: ${option.label}")
                            val selector = trackSelector
                            if (selector != null && exoPlayer != null) {
                                try {
                                    val trackGroupArray = TrackGroupArray(option.trackGroup)
                                    val selectionOverride = DefaultTrackSelector.SelectionOverride(0, option.trackIndexInGroup)

                                    val parameters = selector.parameters.buildUpon()
                                        .setSelectionOverride(
                                            option.rendererIndex,
                                            trackGroupArray,
                                            selectionOverride
                                        )
                                        .build()
                                    selector.setParameters(parameters)

                                    // Update UI to show selection was successful
                                    infoText = "Selected: ${option.label}"
                                } catch (e: Exception) {
                                    infoText = "Error selecting resolution: ${e.message}"
                                }
                            } else {
                                infoText = "Error: Player not ready"
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bitrate: ${option.bitrate} bps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Renderer: ${option.rendererIndex}, Track: ${option.trackIndexInGroup}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            Button(onClick = { exoPlayer?.play() }) { Text("Play") }
            Button(onClick = { exoPlayer?.pause() }) { Text("Pause") }
            Button(onClick = { exoPlayer?.seekTo(0) }) { Text("Restart") }
        }
    }
}
