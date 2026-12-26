package az.pekstudios.pekseries.core.data.mapper

import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.NextEpisode
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.ShowDetails
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.network.remote.TmdbShowDetailDto
import az.pekstudios.pekseries.core.network.remote.TmdbShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeShowEpisodeDto
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

private val DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd-MM").withZone(ZoneId.systemDefault())

/** "2024-03-17" -> "17-03-2024". Returns the input unchanged if it is not a date. */
internal fun formatPremiereDate(raw: String): String {
    val parts = raw.split("-")
    return if (parts.size == 3) "${parts[2]}-${parts[1]}-${parts[0]}" else raw
}

internal val TmdbShowDto.showId: TmdbId get() = TmdbId(id.toString())

internal val TvMazeShowDto.showId: TvMazeId get() = TvMazeId(id.toString())

internal fun TmdbShowDto.toShow(isNew: Boolean, isSubscribed: Boolean): Show = Show(
    id = showId,
    title = name,
    // TMDB sends an empty text for a show without a date.
    premiereDate = first_air_date?.ifBlank { null }?.let(::formatPremiereDate),
    rating = vote_average,
    imageUrl = getFullPosterUrl(),
    isNew = isNew,
    isSubscribed = isSubscribed,
)

internal fun TvMazeShowDto.toShow(isSubscribed: Boolean): Show = Show(
    id = showId,
    title = name,
    imageUrl = image?.medium.orEmpty(),
    premiereDate = premiered?.let(::formatPremiereDate),
    rating = rating?.average,
    isSubscribed = isSubscribed,
)

internal fun TmdbShowDetailDto.toShowDetails(): ShowDetails = ShowDetails(
    id = TmdbId(id.toString()),
    title = name,
    overview = overview,
    rating = vote_average,
    genres = genres?.map { it.name }.orEmpty(),
    posterUrl = getFullPosterUrl(),
    imdbId = external_ids?.imdb_id,
    tvdbId = external_ids?.tvdb_id,
)

internal fun TvMazeShowEpisodeDto.toEpisode(): Episode = Episode(
    id = id.toString(),
    name = name,
    season = season,
    number = number,
    airdate = airdate,
    airstamp = airstamp,
    runtime = runtime,
)

/** Not Instant.parse: on older Android versions it only reads a time that ends in "Z", and TVMaze sends "+00:00". */
internal val TvMazeShowEpisodeDto.airsAt: Instant? get() = airstamp?.let { OffsetDateTime.parse(it).toInstant() }

/** A subscribed show rendered as its next upcoming episode. */
internal fun TvMazeShowDto.toUpcomingShow(episode: TvMazeShowEpisodeDto, airsAt: Instant): Show {
    val hasAirtime = !episode.airtime.isNullOrEmpty()

    return Show(
        id = showId,
        title = name,
        imageUrl = image?.medium.orEmpty(),
        nextEpisode = NextEpisode(
            season = episode.season,
            number = episode.number,
            name = episode.name,
            date = DATE_FORMATTER.format(if (hasAirtime) airsAt else LocalDate.parse(episode.airdate)),
            time = if (hasAirtime) TIME_FORMATTER.format(airsAt) else null,
            airTimeMs = airsAt.toEpochMilli(),
        ),
        isSubscribed = true,
    )
}
