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
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.URL

@Composable
fun MetadataScreen(manifestUrl: String) {
    var metadata by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(manifestUrl) {
        isLoading = true
        metadata = fetchManifestMetadata(manifestUrl)
        isLoading = false
    }

    if (isLoading) {
        CircularProgressIndicator()
    } else {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("Manifest Metadata:", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(12.dp))

            metadata.forEach { line ->
                Text("$line", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

suspend fun fetchManifestMetadata(manifestUrl: String): List<String> {
    return withContext(Dispatchers.IO) {
        val metadataList = mutableListOf<String>()

        try {
            val url = URL(manifestUrl)
            val connection = url.openConnection()
            connection.connect()

            val inputStream = connection.getInputStream()
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(inputStream, null)

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "Representation") {
                    val id = parser.getAttributeValue(null, "id") ?: "N/A"
                    val bandwidth = parser.getAttributeValue(null, "bandwidth") ?: "N/A"
                    val codecs = parser.getAttributeValue(null, "codecs") ?: "N/A"
                    val width = parser.getAttributeValue(null, "width") ?: "N/A"
                    val height = parser.getAttributeValue(null, "height") ?: "N/A"

                    metadataList.add(
                        "ID: $id | ${width}x$height} | Bandwidth: $bandwidth | Codec:$codecs")
                }
                eventType = parser.next()
            }
            inputStream.close()
        } catch (e: Exception) {
            metadataList.add("Error fetching or parsing manifest: ${e.message}")
        }
        metadataList
    }
}