package az.pekstudios.pekseries.core.network

import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

private const val CACHE_BYTES = 20L * 1024 * 1024
private const val CALL_TIMEOUT_SECONDS = 20L

/**
 * The client for both APIs. The servers decide how long an answer is reused:
 * they send `Cache-Control` with everything the app asks for.
 */
internal fun httpClientBuilder(cacheDir: File): OkHttpClient.Builder = OkHttpClient.Builder()
    .cache(Cache(File(cacheDir, "http"), CACHE_BYTES))
    // Covers the whole call, retries included. Without it a slow server that
    // keeps sending a little data could hold a screen in loading forever.
    .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .addInterceptor(RetryInterceptor())
