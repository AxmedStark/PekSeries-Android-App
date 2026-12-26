package az.pekstudios.pekseries.core.data.mapper

import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.network.remote.TmdbExternalIdsDto
import az.pekstudios.pekseries.core.network.remote.TmdbGenreDto
import az.pekstudios.pekseries.core.network.remote.TmdbShowDetailDto
import az.pekstudios.pekseries.core.network.remote.TmdbShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeShowEpisodeDto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ShowMappersTest {

    @Test
    fun `premiere dates are reordered to day-month-year`() {
        assertThat(formatPremiereDate("2024-03-17")).isEqualTo("17-03-2024")
    }

    /**
     * TMDB sometimes returns a bare year or an empty string. The original
     * implementation indexed parts[2] inside a try/catch; this asserts the
     * input survives rather than being silently blanked.
     */
    @Test
    fun `an unparseable premiere date is passed through unchanged`() {
        assertThat(formatPremiereDate("2024")).isEqualTo("2024")
        assertThat(formatPremiereDate("")).isEmpty()
    }

    @Test
    fun `a TMDB show maps onto the domain model`() {
        val dto = TmdbShowDto(
            id = 99,
            name = "Severance",
            poster_path = "/poster.jpg",
            first_air_date = "2022-02-18",
            vote_average = 8.7,
        )

        val show = dto.toShow(isNew = true, isSubscribed = true)

        assertThat(show.id).isEqualTo(TmdbId("99"))
        assertThat(show.title).isEqualTo("Severance")
        assertThat(show.premiereDate).isEqualTo("18-02-2022")
        assertThat(show.rating).isEqualTo(8.7)
        assertThat(show.imageUrl).endsWith("/poster.jpg")
        assertThat(show.isNew).isTrue()
        assertThat(show.isSubscribed).isTrue()
    }

    @Test
    fun `a TMDB show without a date has no premiere date`() {
        listOf(null, "").forEach { noDate ->
            val dto = TmdbShowDto(
                id = 1,
                name = "Unknown",
                poster_path = null,
                first_air_date = noDate,
                vote_average = null,
            )

            val show = dto.toShow(isNew = false, isSubscribed = false)

            assertThat(show.premiereDate).isNull()
            assertThat(show.rating).isNull()
            assertThat(show.imageUrl).isEmpty()
        }
    }

    @Test
    fun `a followed show carries its next episode`() {
        val airs = Instant.parse("2027-01-05T20:00:00Z")

        val show = TvMazeShowDto(id = 44933, name = "Severance", image = null)
            .toUpcomingShow(episode(airdate = "2027-01-05", airtime = "15:00"), airsAt = airs)

        assertThat(show.id).isEqualTo(TvMazeId("44933"))
        assertThat(show.isSubscribed).isTrue()
        with(checkNotNull(show.nextEpisode)) {
            assertThat(listOf(season, number)).containsExactly(3, 1).inOrder()
            assertThat(name).isEqualTo("Hello")
            assertThat(airTimeMs).isEqualTo(airs.toEpochMilli())
            assertThat(time).isEqualTo(airs.atZone(ZoneId.systemDefault()).toLocalTime().toString())
        }
    }

    /** TVMaze says noon where the show is made, which can be another day here. */
    @Test
    fun `an episode without an airing time only has the announced day`() {
        val show = TvMazeShowDto(id = 1, name = "Shortland Street", image = null).toUpcomingShow(
            episode(airdate = "2027-01-03", airtime = ""),
            airsAt = Instant.parse("2027-01-02T09:00:00Z"),
        )

        assertThat(show.nextEpisode?.time).isNull()
        assertThat(show.nextEpisode?.date).isEqualTo("03-01")
    }

    private fun episode(airdate: String, airtime: String) = TvMazeShowEpisodeDto(
        id = 1,
        name = "Hello",
        season = 3,
        number = 1,
        airdate = airdate,
        airtime = airtime,
        airstamp = null,
        runtime = null,
    )

    @Test
    fun `show details carry the external ids needed to reach TVMaze`() {
        val dto = TmdbShowDetailDto(
            id = 7,
            name = "Dark",
            overview = "Time travel.",
            poster_path = "/dark.jpg",
            vote_average = 8.8,
            genres = listOf(TmdbGenreDto(18, "Drama"), TmdbGenreDto(9648, "Mystery")),
            external_ids = TmdbExternalIdsDto(imdb_id = "tt5753856", tvdb_id = 70523),
        )

        val details = dto.toShowDetails()

        assertThat(details.id).isEqualTo(TmdbId("7"))
        assertThat(details.genres).containsExactly("Drama", "Mystery").inOrder()
        assertThat(details.imdbId).isEqualTo("tt5753856")
        assertThat(details.tvdbId).isEqualTo(70523)
    }

    @Test
    fun `a TVMaze episode maps onto the domain model`() {
        val dto = TvMazeShowEpisodeDto(
            id = 12192,
            name = "Pilot",
            season = 1,
            number = 2,
            airdate = "2008-01-20",
            airtime = "22:00",
            airstamp = "2008-01-21T03:00:00+00:00",
            runtime = 60,
        )

        assertThat(dto.toEpisode()).isEqualTo(
            Episode(
                id = "12192",
                name = "Pilot",
                season = 1,
                number = 2,
                airdate = "2008-01-20",
                airstamp = "2008-01-21T03:00:00+00:00",
                runtime = 60,
            ),
        )
    }
}
