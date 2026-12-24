package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.repository.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow

class FakeNetworkMonitor : NetworkMonitor {
    override val isOnline = MutableStateFlow(true)
}
