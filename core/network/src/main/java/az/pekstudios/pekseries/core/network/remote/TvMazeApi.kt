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

data class SearchResponseItem(val show: TvMazeShowDto)

data class TvMazeShowDto(
    val id: Int,
    val name: String,
    val image: TvMazeImageDto?,
    val genres: List<String>? = null,
    val rating: TvMazeRatingDto? = null,
    val premiered: String? = null,
    val type: String? = null,
    val externals: TvMazeExternalsDto? = null,
)

data class TvMazeRatingDto(val average: Double?)

data class TvMazeImageDto(val medium: String?)

data class TvMazeExternalsDto(val imdb: String?)

data class TvMazeShowEpisodeDto(
    val id: Int,
    val name: String,
    val season: Int,
    val number: Int,
    val airdate: String?,
    /** Empty if TVMaze does not know it. [airstamp] is then noon on the [airdate], which is not real. */
    val airtime: String?,
    val airstamp: String?,
    val runtime: Int?,
)
