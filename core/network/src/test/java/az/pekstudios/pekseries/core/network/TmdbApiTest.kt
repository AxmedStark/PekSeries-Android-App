package az.pekstudios.pekseries.core.network

import az.pekstudios.pekseries.core.network.remote.TmdbApi
import az.pekstudios.pekseries.core.network.remote.TmdbExternalIdsDto
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TmdbApiTest {

    private val server = MockWebServer()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `the details of a show come with its ids on other sites and nothing else`() = runBlocking<Unit> {
        server.enqueue(
            MockResponse.Builder().body(
                """{"id":1396,"name":"Breaking Bad","external_ids":{"imdb_id":"tt0903747","tvdb_id":81189}}""",
            ).build(),
        )
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TmdbApi::class.java)

        val details = api.getShowDetails("1396", apiKey = "key")

        assertThat(details.external_ids).isEqualTo(TmdbExternalIdsDto(imdb_id = "tt0903747", tvdb_id = 81189))
        assertThat(server.takeRequest().url.queryParameter("append_to_response")).isEqualTo("external_ids")
    }
}
