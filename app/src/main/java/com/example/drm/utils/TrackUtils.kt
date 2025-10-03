package com.example.drm.utils

import com.example.drm.model.VideoTrackOption
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector

fun buildVideoOptionsFromTrackSelector(trackSelector: DefaultTrackSelector): List<VideoTrackOption> {
    val options = mutableListOf<VideoTrackOption>()
    val mappedTrackInfo = trackSelector.currentMappedTrackInfo ?: return options

    for (rendererIndex in 0 until mappedTrackInfo.rendererCount) {
        val rendererType = mappedTrackInfo.getRendererType(rendererIndex)
        if (rendererType != C.TRACK_TYPE_VIDEO) continue

        val trackGroupArray = mappedTrackInfo.getTrackGroups(rendererIndex)
        for (groupIndex in 0 until trackGroupArray.length) {
            val trackGroup = trackGroupArray.get(groupIndex)
            for (trackIndex in 0 until trackGroup.length) {
                val format = trackGroup.getFormat(trackIndex)
                val label = "${format.width}x${format.height}" +
                        (if (format.frameRate != Format.NO_VALUE.toFloat()) " @${format.frameRate.toInt()}fps" else "")

                options.add(
                    VideoTrackOption(
                        label = label,
                        bitrate = if (format.bitrate != Format.NO_VALUE) format.bitrate else 0,
                        rendererIndex = rendererIndex,
                        trackGroup = trackGroup,
                        trackIndexInGroup = trackIndex
                    )
                )
            }
        }
    }

    return options
}

fun extractVideoId(url: String): String? {
    val uri = android.net.Uri.parse(url)
    return when {
        uri.host?.contains("youtu.be") == true -> uri.lastPathSegment
        uri.host?.contains("youtube.com") == true -> uri.getQueryParameter("v")
        else -> null
    }
}