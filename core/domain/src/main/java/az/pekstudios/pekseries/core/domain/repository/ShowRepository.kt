package az.pekstudios.pekseries.core.domain.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.ShowDetails

/** Read-only catalogue data, sourced from TMDB and TVMaze. */
interface ShowRepository {

    suspend fun getAiringToday(from: LoadFrom): PekResult<List<Show>>

    suspend fun getTrending(from: LoadFrom): PekResult<List<Show>>

    suspend fun getUpcomingPremieres(from: LoadFrom): PekResult<List<Show>>

    suspend fun discover(genreId: String?, year: String?, typeId: String?, from: LoadFrom): PekResult<List<Show>>

    suspend fun search(query: String): PekResult<List<Show>>

    suspend fun getShowDetails(tmdbId: String): PekResult<ShowDetails>

    /**
     * Reuses an earlier answer for as long as the server allows. With [savedOnly] the
     * server is never asked: any earlier answer is used, and it fails if there is none.
     */
    suspend fun getEpisodes(tvMazeId: String, savedOnly: Boolean = false): PekResult<List<Episode>>

    /**
     * TMDB and TVMaze use different ids, and only TVMaze exposes an episode
     * schedule, so a TMDB id has to be translated before episodes or
     * subscriptions are available.
     */
    suspend fun findTvMazeId(details: ShowDetails): PekResult<String>

    suspend fun findTmdbId(tvMazeId: String): PekResult<String>
}
