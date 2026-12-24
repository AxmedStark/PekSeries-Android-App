package az.pekstudios.pekseries.core.data.repository

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ConnectivityNetworkMonitorTest {

    private val context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val network = checkNotNull(manager.activeNetwork)

    @Test
    fun `it follows whether the network reaches the internet`() = runTest {
        shadowOf(manager).setNetworkCapabilities(network, capabilities(validated = false))

        ConnectivityNetworkMonitor(context).isOnline.test {
            assertThat(awaitItem()).isFalse()
            val callback = shadowOf(manager).networkCallbacks.single()

            callback.onCapabilitiesChanged(network, capabilities(validated = true))
            assertThat(awaitItem()).isTrue()

            // Android repeats this for every change of signal strength.
            callback.onCapabilitiesChanged(network, capabilities(validated = true))
            expectNoEvents()

            callback.onLost(network)
            assertThat(awaitItem()).isFalse()
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(shadowOf(manager).networkCallbacks).isEmpty()
    }

    private fun capabilities(validated: Boolean): NetworkCapabilities = ShadowNetworkCapabilities.newInstance().also {
        if (validated) shadowOf(it).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
