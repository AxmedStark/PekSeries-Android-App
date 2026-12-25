package az.pekstudios.pekseries.feature.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.getOrDefault
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.NetworkMonitor
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Show
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchlistUiState(
    val upcoming: List<Show> = emptyList(),
    val subscriptions: List<Show> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: DataError? = null,
    /** The lists on screen are saved ones, because the server could not be asked. */
    val updateFailed: Boolean = false,
) {
    val isEmpty: Boolean get() = upcoming.isEmpty() && subscriptions.isEmpty()
}

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val subscriptionRepository: SubscriptionRepository,
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = true)

    private var loadJob: Job? = null

    /** Whether both lists were loaded at least once, saved or new, so there is something to keep. */
    private var hasLists = false

    /** Whether the server's own answer is on screen, rather than saved lists or an error. */
    private var isUpToDate = false

    init {
        loadData()
        updateWhenBackOnline()
        updateWhenSubscriptionsChange()
    }

    /**
     * Asks the server. Meanwhile the lists on screen stay or, on the first load, the
     * ones saved from an earlier answer appear. They also stay if the server fails.
     */
    fun loadData(isRefresh: Boolean = false) {
        isUpToDate = false
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(isRefreshing = isRefresh, isInitialLoading = !hasLists, error = null)
            }
            val savedLists = launch { if (!hasLists) showSaved() }

            val (upcoming, subscriptions) = loadLists(LoadFrom.Server)
            val error = (upcoming as? PekResult.Failure)?.error
                ?: (subscriptions as? PekResult.Failure)?.error

            if (error == null) savedLists.cancel() else savedLists.join()
            isUpToDate = error == null
            hasLists = hasLists || isUpToDate

            _uiState.update { current ->
                WatchlistUiState(
                    upcoming = upcoming.getOrDefault(current.upcoming),
                    subscriptions = subscriptions.getOrDefault(current.subscriptions),
                    isInitialLoading = false,
                    // Without lists to keep, an empty screen needs the full explanation.
                    error = error.takeUnless { hasLists },
                    updateFailed = error != null && hasLists,
                )
            }
        }
    }

    fun retry() = loadData()

    /** Nothing is loaded if the lists are up to date, so a weak signal does not cost requests. */
    private fun updateWhenBackOnline() {
        viewModelScope.launch {
            var wasOffline = false
            isOnline.collect { online ->
                if (online && wasOffline && !isUpToDate) loadData()
                wasOffline = !online
            }
        }
    }

    /** A show is added on its details screen, while these lists wait behind it. */
    private fun updateWhenSubscriptionsChange() {
        viewModelScope.launch { subscriptionRepository.changes.collect { loadData() } }
    }

    /**
     * Only a complete pair is shown. Firestore also answers with an empty list when it
     * has nothing saved, and that must not appear as "No subscriptions yet".
     */
    private suspend fun showSaved() {
        val (upcoming, subscriptions) = loadLists(LoadFrom.Saved)
        if (upcoming !is PekResult.Success || subscriptions !is PekResult.Success) return
        if (subscriptions.data.isEmpty()) return

        hasLists = true
        _uiState.update {
            it.copy(upcoming = upcoming.data, subscriptions = subscriptions.data, isInitialLoading = false)
        }
    }

    private suspend fun loadLists(from: LoadFrom) = coroutineScope {
        val upcoming = async { subscriptionRepository.getUpcomingEpisodes(from) }
        val subscriptions = async { subscriptionRepository.getSubscribedShows(from) }
        upcoming.await() to subscriptions.await()
    }
}
