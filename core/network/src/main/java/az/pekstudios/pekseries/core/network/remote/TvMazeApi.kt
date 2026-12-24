package az.pekstudios.pekseries.core.network.remote

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface TvMazeApi {

    @GET("lookup/shows")
    suspend fun getTvMazeShowByImdb(
        @Query("imdb") imdbId: String,
        @Header("Cache-Control") cacheRule: String? = null,
    ): TvMazeShowDto

    @GET("lookup/shows")
    suspend fun getTvMazeShowByTvdb(
        @Query("thetvdb") tvdbId: Int,
        @Header("Cache-Control") cacheRule: String? = null,
    ): TvMazeShowDto

    @GET("schedule")
    suspend fun getSchedule(
        @Query("country") country: String = "US",
        @Query("date") date: String,
    ): List<TvMazeEpisodeDto>

    @GET("shows/{id}/episodes")
    suspend fun getShowEpisodes(
        @Path("id") showId: String,
        @Header("Cache-Control") cacheRule: String? = null,
    ): List<TvMazeShowEpisodeDto>

    @GET("search/shows")
    suspend fun searchSeries(
        @Query("q") query: String,
        @Header("Cache-Control") cacheRule: String? = null,
    ): List<SearchResponseItem>

    @GET("shows/{id}")
    suspend fun getShowById(
        @Path("id") showId: String,
        @Header("Cache-Control") cacheRule: String? = null,
    ): TvMazeShowDto
}

data class SearchResponseItem(val score: Double? = null, val show: TvMazeShowDto)

data class TvMazeShowDto(
    val id: Int,
    val name: String,
    val image: TvMazeImageDto?,
    val summary: String? = null,
    val genres: List<String>? = null,
    val rating: TvMazeRatingDto? = null,
    val premiered: String? = null,
    val weight: Int? = 0,
    val type: String? = null,
    val externals: TvMazeExternalsDto? = null,
)

data class TvMazeRatingDto(val average: Double?)

data class TvMazeImageDto(val medium: String?, val original: String?)

data class TvMazeExternalsDto(val imdb: String?, val thetvdb: Int?)

data class TvMazeEpisodeDto(
    val id: Int,
    val name: String,
    val season: Int,
    val number: Int,
    val airdate: String?,
    val airtime: String?,
    val airstamp: String?,
    val runtime: Int? = null,
    val show: TvMazeShowDto,
)

/** An episode in the list of one show. Unlike [TvMazeEpisodeDto] it does not repeat the show. */
data class TvMazeShowEpisodeDto(
    val id: Int,
    val name: String,
    val season: Int,
    val number: Int,
    val airdate: String?,
    val airstamp: String?,
    val runtime: Int?,
)
