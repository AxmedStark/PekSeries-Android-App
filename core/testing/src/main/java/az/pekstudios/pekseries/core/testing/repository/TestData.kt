package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.ShowDetails
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.model.TmdbId

object TestData {

    fun show(id: ShowId = TmdbId("1"), title: String = "Test Show", isSubscribed: Boolean = false) = Show(
        id = id,
        title = title,
        premiereDate = "17-03-2024",
        rating = 8.5,
        imageUrl = "https://example.test/poster.jpg",
        isSubscribed = isSubscribed,
    )

    fun shows(count: Int) = List(count) { show(id = TmdbId("${it + 1}"), title = "Show ${it + 1}") }

    fun episode(id: String = "1", runtime: Int? = 45) = Episode(
        id = id,
        name = "Episode $id",
        season = 1,
        number = id.toIntOrNull() ?: 1,
        airdate = "2026-01-01",
        airstamp = "2026-01-01T20:00:00+00:00",
        runtime = runtime,
    )

    fun details(id: TmdbId = TmdbId("1"), title: String = "Test Show") = ShowDetails(
        id = id,
        title = title,
        overview = "An overview.",
        rating = 8.5,
        genres = listOf("Drama"),
        posterUrl = "https://example.test/poster.jpg",
        imdbId = "tt0000001",
    )
}
