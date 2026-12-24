package az.pekstudios.pekseries.core.network

import com.google.common.truth.Truth.assertThat
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Before
import org.junit.Test

class RetryInterceptorTest {

    private val server = MockWebServer()
    private val waits = mutableListOf<Long>()
    private val client = OkHttpClient.Builder()
        .addInterceptor(RetryInterceptor(sleep = { waits += it }))
        .build()

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    @Test
    fun `a busy server is asked again after a wait`() {
        listOf(429, 503, 200).forEach { respond(it) }

        assertThat(get()).isEqualTo(200)
        assertThat(waits).containsExactly(1_000L, 2_000L).inOrder()
    }

    @Test
    fun `it gives up after two more tries`() {
        repeat(4) { respond(502) }

        assertThat(get()).isEqualTo(502)
        assertThat(server.requestCount).isEqualTo(3)
    }

    @Test
    fun `an answer that would not change is not asked for again`() {
        listOf(404, 401, 500).forEach { code ->
            respond(code)
            assertThat(get()).isEqualTo(code)
        }

        assertThat(server.requestCount).isEqualTo(3)
        assertThat(waits).isEmpty()
    }

    @Test
    fun `the wait the server asks for is respected`() {
        respond(429, retryAfter = "4")
        respond(200)

        assertThat(get()).isEqualTo(200)
        assertThat(waits).containsExactly(4_000L)
    }

    @Test
    fun `a wait that is too long shows the error instead`() {
        respond(429, retryAfter = "60")

        assertThat(get()).isEqualTo(429)
        assertThat(server.requestCount).isEqualTo(1)
        assertThat(waits).isEmpty()
    }

    private fun respond(code: Int, retryAfter: String? = null) {
        val response = MockResponse.Builder().code(code)
        retryAfter?.let { response.addHeader("Retry-After", it) }
        server.enqueue(response.build())
    }

    private fun get(): Int = client.newCall(Request.Builder().url(server.url("/")).build()).execute().use { it.code }
}
