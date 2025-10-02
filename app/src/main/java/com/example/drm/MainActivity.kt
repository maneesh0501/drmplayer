package com.example.drm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.drm.ui.MetadataScreen
import com.example.drm.ui.PlayerScreen
import com.example.drm.ui.theme.DRMTheme
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector

class MainActivity : ComponentActivity() {
    // Switch to MPD manifest with multiple resolutions for proper testing
//    private val manifestUrl = "https://storage.googleapis.com/wvmedia/clear/vp9/tears/tears.mpd"
//    private val licenseUrl = "" // Empty for non-DRM content

    // Alternative MPD URLs to try:
    // private val manifestUrl = "https://dash.akamaized.net/dash264/TestCases/2c/qualcomm/1/MultiResMPEG2.mpd"
    // private val manifestUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"

    // DRM content URLs (commented out for testing)
     private val manifestUrl = "https://bitmovin-a.akamaihd.net/content/art-of-motion_drm/mpds/11331.mpd"
     private val licenseUrl = "https://cwip-shaka-proxy.appspot.com/no_auth"

    private var player: ExoPlayer? = null
    private lateinit var trackSelector: DefaultTrackSelector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface {
                    var showPlayer by remember { mutableStateOf(true) }
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Show Player")
                            Switch(
                                checked = showPlayer,
                                onCheckedChange = { showPlayer = it }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (showPlayer) {
                            PlayerScreen (
                                manifestUrl = manifestUrl,
                                licenseUrl = licenseUrl,
                                onPlayerReady = { exo, selector ->
                                    player = exo
                                    trackSelector = selector
                                },
                                getPlayer = { player }
                            )
                        } else {
                            MetadataScreen(manifestUrl = manifestUrl)
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
//        player?.pause()
        player?.release()
        player = null
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    DRMTheme {
        Greeting("Android")
    }
}