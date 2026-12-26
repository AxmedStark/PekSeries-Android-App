package az.pekstudios.pekseries.core.network

import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import az.pekstudios.pekseries.core.network.remote.TvMazeShowEpisodeDto
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TvMazeApiTest {

    private val server = MockWebServer()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `the episodes of a show are read from the answer`() = runBlocking<Unit> {
        server.enqueue(
            MockResponse.Builder().body(
                """
                [{"id":12192,"url":"https://www.tvmaze.com/episodes/12192","name":"Pilot","season":1,"number":1,
                  "airdate":"2008-01-20","airtime":"22:00","airstamp":"2008-01-21T03:00:00+00:00","runtime":60},
                 {"id":12193,"name":"TBA","season":1,"number":2,"airdate":"","airtime":"","airstamp":null,"runtime":null}]
                """.trimIndent(),
            ).build(),
        )
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TvMazeApi::class.java)

        assertThat(api.getShowEpisodes("169")).containsExactly(
            TvMazeShowEpisodeDto(
                id = 12192,
                name = "Pilot",
                season = 1,
                number = 1,
                airdate = "2008-01-20",
                airtime = "22:00",
                airstamp = "2008-01-21T03:00:00+00:00",
                runtime = 60,
            ),
            TvMazeShowEpisodeDto(
                id = 12193,
                name = "TBA",
                season = 1,
                number = 2,
                airdate = "",
                airtime = "",
                airstamp = null,
                runtime = null,
            ),
        ).inOrder()
        assertThat(server.takeRequest().target).isEqualTo("/shows/169/episodes")
    }
}
