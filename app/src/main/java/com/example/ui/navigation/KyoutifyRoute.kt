package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface KyoutifyRoute {
    @Serializable
    data object Home : KyoutifyRoute

    @Serializable
    data object Explore : KyoutifyRoute

    @Serializable
    data object Library : KyoutifyRoute

    @Serializable
    data object Playlists : KyoutifyRoute

    @Serializable
    data class PlaylistDetail(val playlistId: Long) : KyoutifyRoute

    @Serializable
    data object Mixer : KyoutifyRoute

    @Serializable
    data object Profile : KyoutifyRoute
}
