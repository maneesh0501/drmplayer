package com.example.drm.model

import com.google.android.exoplayer2.source.TrackGroup

data class VideoTrackOption(
    val label: String,           // e.g. "1280x720"
    val bitrate: Int,
    val rendererIndex: Int,
    val trackGroup: TrackGroup,
    val trackIndexInGroup: Int
)