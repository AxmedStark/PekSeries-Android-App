package az.pekstudios.pekseries.core.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Asks a busy server again, up to two more times.
 *
 * Only for answers that say "try later". A lost connection is not retried, so
 * that being offline shows up at once. Every call in this app is a GET, which is
 * safe to repeat.
 */
internal class RetryInterceptor(private val sleep: (Long) -> Unit = Thread::sleep) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var response = chain.proceed(chain.request())
        for (defaultWait in WAITS_MS) {
            val wait = response.waitBeforeRetry(defaultWait) ?: break
            response.close()
            sleep(wait)
            response = chain.proceed(chain.request())
        }
        return response
    }

    /** Null if asking again makes no sense, or would keep the user waiting too long. */
    private fun Response.waitBeforeRetry(defaultWait: Long): Long? {
        // No network response: OkHttp answers 504 by itself when nothing is saved.
        if (code !in RETRY_CODES || networkResponse == null) return null
        val asked = header("Retry-After")?.toLongOrNull()?.times(MS_PER_SECOND) ?: 0
        return maxOf(defaultWait, asked).takeIf { it <= MAX_WAIT_MS }
    }

    private companion object {
        val RETRY_CODES = setOf(429, 502, 503, 504)
        val WAITS_MS = listOf(1_000L, 2_000L)
        const val MAX_WAIT_MS = 5_000L
        const val MS_PER_SECOND = 1_000L
    }
}
