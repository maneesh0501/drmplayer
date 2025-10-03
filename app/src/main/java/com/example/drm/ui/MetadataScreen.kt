package com.example.drm.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class YouTubeMetadata(
    val title: String,
    val description: String,
    val uploadDate: String,
    val duration: String?,
    val viewCount: String?,
    val channelName: String?
)

@Composable
fun MetadataScreen(videoId: String) {
    var metadata by remember { mutableStateOf<YouTubeMetadata?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(videoId) {
        isLoading = true
        errorMessage = null
        try {
            metadata = fetchVideoMetadata(videoId)
        } catch (e: Exception) {
            errorMessage = "Error: ${e.message}"
        }
        isLoading = false
    }

    if (isLoading) {
        CircularProgressIndicator()
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Video Internal API Metadata:", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(12.dp))

            metadata?.let {
                Text("Title: ${it.title}")
                Spacer(modifier = Modifier.height(6.dp))
                Text("Channel: ${it.channelName ?: "Unknown"}")
                Spacer(modifier = Modifier.height(6.dp))
                Text("Duration: ${it.duration ?: "Unknown"}")
                Spacer(modifier = Modifier.height(6.dp))
                Text("Views: ${it.viewCount ?: "Unknown"}")
                Spacer(modifier = Modifier.height(6.dp))
                Text("Upload Date: ${it.uploadDate}")
                Spacer(modifier = Modifier.height(6.dp))
                Text("Description: ${it.description}")
            } ?: Text(errorMessage ?: "Error fetching metadata")
        }
    }
}

suspend fun fetchVideoMetadata(videoId: String): YouTubeMetadata? {
    return withContext(Dispatchers.IO) {
        try {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()

            // Try WEB client first for more complete metadata
            val webRequestBody = """
                {
                  "videoId": "$videoId",
                  "context": {
                    "client": {
                      "clientName": "WEB",
                      "clientVersion": "2.20241001.00.00"
                    }
                  }
                }
            """.trimIndent()

            val webRequest = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player?key=AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8")
                .post(webRequestBody.toRequestBody("application/json".toMediaType()))
                .header("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36")
                .header("X-YouTube-Client-Name", "1")
                .header("X-YouTube-Client-Version", "2.20241001.00.00")
                .build()

            val webResponse = client.newCall(webRequest).execute()

            if (webResponse.isSuccessful) {
                val responseBody = webResponse.body?.string()
                if (responseBody != null) {
                    val result = parsePlayerResponse(responseBody)
                    if (result != null) return@withContext result
                }
            }

            // Fallback to Android client
            val androidRequestBody = """
                {
                  "videoId": "$videoId",
                  "context": {
                    "client": {
                      "clientName": "ANDROID",
                      "clientVersion": "17.31.35",
                      "androidSdkVersion": "30"
                    }
                  }
                }
            """.trimIndent()

            val androidRequest = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player?key=AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8")
                .post(androidRequestBody.toRequestBody("application/json".toMediaType()))
                .header("User-Agent", "com.google.android.youtube/17.31.35 (Linux; U; Android 11) gzip")
                .header("X-YouTube-Client-Name", "3")
                .header("X-YouTube-Client-Version", "17.31.35")
                .build()

            val androidResponse = client.newCall(androidRequest).execute()

            if (androidResponse.isSuccessful) {
                val responseBody = androidResponse.body?.string()
                if (responseBody != null) {
                    val result = parsePlayerResponse(responseBody)
                    if (result != null) return@withContext result
                }
            }

            fetchOEmbedMetadata(videoId, client)
        } catch (e: Exception) {
            throw Exception("Network error: ${e.message}")
        }
    }
}

private fun parsePlayerResponse(jsonResponse: String): YouTubeMetadata? {
    return try {
        val json = JSONObject(jsonResponse)

        val videoDetails = json.optJSONObject("videoDetails")
        val microformat = json.optJSONObject("microformat")
            ?.optJSONObject("playerMicroformatRenderer")

        if (videoDetails != null) {
            val title = videoDetails.optString("title", "Unknown")
            val description = videoDetails.optString("shortDescription", "No description")
            val author = videoDetails.optString("author", "Unknown")

            // Try multiple ways to get duration
            val lengthSeconds = videoDetails.optString("lengthSeconds").takeIf { it.isNotEmpty() }
                ?: microformat?.optString("lengthSeconds")

            // Try multiple ways to get view count
            val viewCount = videoDetails.optString("viewCount").takeIf { it.isNotEmpty() }
                ?: microformat?.optString("viewCount")

            // Try multiple ways to get upload date
            val uploadDate = microformat?.optString("uploadDate")
                ?: microformat?.optString("publishDate")
                ?: videoDetails.optString("publishDate")
                ?: "Unknown"

            // Also check if the video is live or has different duration format
            val isLive = videoDetails.optBoolean("isLive", false)
            val isLiveContent = videoDetails.optBoolean("isLiveContent", false)

            val formattedDuration = when {
                isLive || isLiveContent -> "Live"
                lengthSeconds != null && lengthSeconds.isNotEmpty() -> {
                    formatDuration(lengthSeconds.toIntOrNull() ?: 0)
                }
                else -> "Unknown"
            }

            val formattedViewCount = when {
                viewCount != null && viewCount.isNotEmpty() -> {
                    formatViewCount(viewCount.toLongOrNull() ?: 0)
                }
                else -> "Unknown"
            }

            YouTubeMetadata(
                title = title,
                description = description,
                uploadDate = uploadDate,
                duration = formattedDuration,
                viewCount = formattedViewCount,
                channelName = author
            )
        } else {
            null
        }
    } catch (e: Exception) {
        try {
            val json = JSONObject(jsonResponse)
            val playerResponse = json.optJSONObject("playerResponse") ?: json
            val videoDetails = playerResponse.optJSONObject("videoDetails")

            if (videoDetails != null) {
                YouTubeMetadata(
                    title = videoDetails.optString("title", "Unknown"),
                    description = videoDetails.optString("shortDescription", "No description"),
                    uploadDate = "Unknown",
                    duration = videoDetails.optString("lengthSeconds")?.let {
                        if (it.isNotEmpty()) formatDuration(it.toIntOrNull() ?: 0) else "Unknown"
                    } ?: "Unknown",
                    viewCount = videoDetails.optString("viewCount")?.let {
                        if (it.isNotEmpty()) formatViewCount(it.toLongOrNull() ?: 0) else "Unknown"
                    } ?: "Unknown",
                    channelName = videoDetails.optString("author", "Unknown")
                )
            } else null
        } catch (e2: Exception) {
            null
        }
    }
}

private fun fetchOEmbedMetadata(videoId: String, client: OkHttpClient): YouTubeMetadata? {
    return try {
        val oEmbedUrl = "https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json"

        val request = Request.Builder()
            .url(oEmbedUrl)
            .header("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36")
            .build()

        val response = client.newCall(request).execute()

        if (response.isSuccessful) {
            val responseBody = response.body?.string()
            if (responseBody != null) {
                val json = JSONObject(responseBody)

                YouTubeMetadata(
                    title = json.optString("title", "Unknown"),
                    description = "Retrieved via oEmbed API",
                    uploadDate = "Unknown",
                    duration = null,
                    viewCount = null,
                    channelName = json.optString("author_name", "Unknown")
                )
            } else null
        } else null
    } catch (e: Exception) {
        null
    }
}

private fun formatDuration(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60

    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, secs)
    } else {
        "%d:%02d".format(minutes, secs)
    }
}

private fun formatViewCount(count: Long): String {
    return when {
        count >= 1_000_000_000 -> "%.1fB".format(count / 1_000_000_000.0)
        count >= 1_000_000 -> "%.1fM".format(count / 1_000_000.0)
        count >= 1_000 -> "%.1fK".format(count / 1_000.0)
        else -> count.toString()
    }
}
