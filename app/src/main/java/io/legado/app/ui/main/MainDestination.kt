package io.legado.app.ui.main

import androidx.annotation.StringRes
import io.legado.app.R
import kotlinx.collections.immutable.persistentListOf

sealed class MainDestination(
    val route: String,
    @StringRes val labelId: Int
) {
    object Home : MainDestination(
        route = "home",
        labelId = R.string.home
    )

    object Bookshelf : MainDestination(
        route = "bookshelf",
        labelId = R.string.bookshelf
    )

    object Explore : MainDestination(
        route = "explore",
        labelId = R.string.discovery
    )

    object Rss : MainDestination(
        route = "rss",
        labelId = R.string.rss
    )

    object Notes : MainDestination(
        route = "notes",
        labelId = R.string.all_bookmark
    )

    object My : MainDestination(
        route = "my",
        labelId = R.string.my
    )

    object Statistics : MainDestination(
        route = "statistics",
        labelId = R.string.read_record_overview
    )

    object Achievement : MainDestination(
        route = "achievement",
        labelId = R.string.achievement
    )

    object Authors : MainDestination(
        route = "authors",
        labelId = R.string.author
    )

    companion object {
        val mainDestinations = persistentListOf<MainDestination>(
            Home, Bookshelf, Explore, Notes, Rss, My, Statistics, Achievement, Authors
        )

        fun ordered(order: String): List<MainDestination> {
            val byRoute = mainDestinations.associateBy { it.route }
            val ordered = order
                .split(',')
                .map(String::trim)
                .distinct()
                .mapNotNull(byRoute::get)
            return ordered + mainDestinations.filterNot { it in ordered }
        }
    }
}
