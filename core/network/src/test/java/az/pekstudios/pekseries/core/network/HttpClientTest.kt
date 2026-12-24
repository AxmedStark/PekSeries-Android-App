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

    @Test
    fun `a saved answer is given however old it is, without asking the server`() {
        respond("first", "public, max-age=0")
        val client = newClient()
        get(client)

        assertThat(get(client, CacheRule.SAVED_ONLY)).isEqualTo("first")
        assertThat(server.requestCount).isEqualTo(1)
    }

    /** It runs into the 20 second limit if the missing answer is taken for a busy server. */
    @Test(timeout = 900)
    fun `with nothing saved the answer is an error at once`() {
        val request = Request.Builder().url(server.url("/")).header("Cache-Control", CacheRule.SAVED_ONLY).build()

        assertThat(newClient().newCall(request).execute().use { it.code }).isEqualTo(504)
    }

    @Test
    fun `the server can be asked although the saved answer is still good`() {
        respond("first", "public, max-age=3600")
        respond("second", "public, max-age=3600")
        val client = newClient()
        get(client)

        assertThat(get(client, CacheRule.ASK_SERVER)).isEqualTo("second")
    }

    private fun newClient() = httpClientBuilder(folder.root).build()

    private fun respond(body: String, cacheControl: String) {
        server.enqueue(MockResponse.Builder().addHeader("Cache-Control", cacheControl).body(body).build())
    }

    private fun get(client: OkHttpClient, cacheRule: String = ""): String = client.newCall(
        Request.Builder().url(server.url("/")).header("Cache-Control", cacheRule).build(),
    ).execute().use {
        it.body.string()
    }
}
