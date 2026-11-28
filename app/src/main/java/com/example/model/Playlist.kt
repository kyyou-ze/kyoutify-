package com.example.model

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val description: String,
    val trackCount: Int,
    val totalDurationMs: Long,
    val coverArtworkUri: String?,
    val createdAt: Long
)

data class PlaylistDetail(
    val id: Long,
    val name: String,
    val description: String,
    val tracks: List<Track>
)
