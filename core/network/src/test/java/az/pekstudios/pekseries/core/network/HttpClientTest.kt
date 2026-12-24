package az.pekstudios.pekseries.core.network

import com.google.common.truth.Truth.assertThat
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HttpClientTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `an answer is reused for as long as the server allows, also after a restart`() {
        respond("first", "public, max-age=3600")
        respond("second", "public, max-age=3600")

        assertThat(get(newClient())).isEqualTo("first")
        assertThat(get(newClient())).isEqualTo("first")
        assertThat(server.requestCount).isEqualTo(1)
    }

    @Test
    fun `an answer that is too old is asked for again`() {
        respond("first", "public, max-age=0")
        respond("second", "public, max-age=0")

        val client = newClient()

        assertThat(get(client)).isEqualTo("first")
        assertThat(get(client)).isEqualTo("second")
    }

    @Test
    fun `a busy server is asked again`() {
        server.enqueue(MockResponse.Builder().code(503).build())
        respond("shows", "no-store")

        assertThat(get(newClient())).isEqualTo("shows")
    }

    @Test
    fun `a whole request has a time limit`() {
        assertThat(newClient().callTimeoutMillis).isEqualTo(20_000)
    }

    private fun newClient() = httpClientBuilder(folder.root).build()

    private fun respond(body: String, cacheControl: String) {
        server.enqueue(MockResponse.Builder().addHeader("Cache-Control", cacheControl).body(body).build())
    }

    private fun get(client: OkHttpClient): String =
        client.newCall(Request.Builder().url(server.url("/")).build()).execute().use { it.body.string() }
}
