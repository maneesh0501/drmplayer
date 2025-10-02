package com.example.drm.utils

import android.util.Log
import com.example.drm.model.VideoTrackOption
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.Format
import com.google.android.exoplayer2.source.TrackGroup
import com.google.android.exoplayer2.source.TrackGroupArray
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector
import com.google.android.exoplayer2.trackselection.MappingTrackSelector

/**
 * Build video options by scanning MappingTrackSelector.MappedTrackInfo.
 * Returns list of VideoTrackOption with rendererIndex, TrackGroup and track index in that group.
 */
fun buildVideoOptionsFromTrackSelector(trackSelector: DefaultTrackSelector): List<VideoTrackOption> {
    val options = mutableListOf<VideoTrackOption>()
    val mappedTrackInfo = trackSelector.currentMappedTrackInfo ?: return options

    // Iterate through all renderers to find video renderers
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

    Log.d("DRMPlayer", "Found ${options.size} video track options")
    return options
}

/**
 * Returns TrackGroupArray for the rendererIndex using player's current mappedTrackInfo if available.
 * This is needed to call DefaultTrackSelector.setSelectionOverride(...)
 */
fun trackGroupArrayForRenderer(trackSelector: DefaultTrackSelector, rendererIndex: Int): TrackGroupArray {
    val mappedTrackInfo = trackSelector.currentMappedTrackInfo
    return if (mappedTrackInfo != null && rendererIndex < mappedTrackInfo.rendererCount) {
        mappedTrackInfo.getTrackGroups(rendererIndex)
    } else {
        TrackGroupArray.EMPTY
    }
}
