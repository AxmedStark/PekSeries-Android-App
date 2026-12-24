package az.pekstudios.pekseries.core.domain.repository

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {

    /** Whether the internet can be reached. Starts with the current state. */
    val isOnline: Flow<Boolean>
}
