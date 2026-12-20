package io.xcf.shell.ui

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data class DetailRoute(
    val id: String,
    val title: String,
    val cover: String,
)

@Serializable
data object SettingsRoute

@Serializable
data object FavoritesRoute

@Serializable
data object ExploreRoute
