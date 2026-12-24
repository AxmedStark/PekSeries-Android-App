package az.pekstudios.pekseries.core.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import az.pekstudios.pekseries.core.domain.repository.NetworkMonitor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConnectivityNetworkMonitor @Inject constructor(@ApplicationContext context: Context) : NetworkMonitor {

    private val manager = context.getSystemService(ConnectivityManager::class.java)

    override val isOnline: Flow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(networkCapabilities.reachesInternet())
            }

            override fun onLost(network: Network) {
                trySend(false)
            }
        }

        // The callback says nothing at all while there is no network.
        trySend(manager.getNetworkCapabilities(manager.activeNetwork)?.reachesInternet() == true)
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()

    /** Validated: Android checked it. A Wi-Fi without internet is connected, but not validated. */
    private fun NetworkCapabilities.reachesInternet() = hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
