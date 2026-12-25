package az.pekstudios.pekseries.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.getOrDefault
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.NetworkMonitor
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.domain.repository.UserProfileRepository
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HomeUiState {
    data object Loading : HomeUiState

    /** [updateFailed]: these are saved shows, because the server could not be asked. */
    data class Success(val shows: List<Show>, val isRefreshing: Boolean = false, val updateFailed: Boolean = false) :
        HomeUiState

    /** Reached the server, but there is genuinely nothing to show. */
    data object Empty : HomeUiState

    data class Error(val error: DataError) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val showRepository: ShowRepository,
    private val subscriptionRepository: SubscriptionRepository,
    userProfileRepository: UserProfileRepository,
    networkMonitor: NetworkMonitor,
) : ViewModel() {

    /**
     * Sourced from the profile repository rather than FirebaseAuth directly, so
     * a name or photo edited on the profile screen shows up in the greeting too.
     */
    val profile: StateFlow<UserProfile> = userProfileRepository.profile
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserProfile(),
        )

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = true)

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** Kept here with the list, because the screen forgets it when a show is opened. */
    private val _selection = MutableStateFlow<HomeSelection>(HomeCategory.AiringToday)
    val selection: StateFlow<HomeSelection> = _selection.asStateFlow()

    private var loadJob: Job? = null

    /** What the screen is showing, kept so [retry] can repeat it. */
    private var lastRequest: suspend (LoadFrom) -> PekResult<List<Show>> = showRepository::getAiringToday

    /** Whether the server's own answer is on screen, rather than saved shows or an error. */
    private var isUpToDate = false

    init {
        loadEpisodes()
        updateWhenBackOnline()
        updateWhenSubscriptionsChange()
    }

    fun loadEpisodes(category: HomeCategory = HomeCategory.AiringToday) {
        _selection.value = category
        load { from ->
            when (category) {
                HomeCategory.Popular -> showRepository.getTrending(from)
                HomeCategory.Upcoming -> showRepository.getUpcomingPremieres(from)
                HomeCategory.AiringToday -> showRepository.getAiringToday(from)
            }
        }
    }

    fun applyFilters(filters: HomeFilters) {
        _selection.value = filters
        load { from ->
            showRepository.discover(
                genreId = filters.genre?.id,
                year = filters.year?.toString(),
                typeId = filters.type?.id,
                from = from,
            )
        }
    }

    /** Repeats the last request, filters included. Also used by pull-to-refresh. */
    fun retry() = load(keep = shownShows()?.copy(isRefreshing = true), request = lastRequest)

    /** Nothing is loaded if the shows are up to date, so a weak signal does not cost requests. */
    private fun updateWhenBackOnline() {
        viewModelScope.launch {
            var wasOffline = false
            isOnline.collect { online ->
                if (online && wasOffline && !isUpToDate) load(keep = shownShows(), request = lastRequest)
                wasOffline = !online
            }
        }
    }

    /** A show is added on its details screen, while its card waits here without the mark. */
    private fun updateWhenSubscriptionsChange() {
        viewModelScope.launch {
            subscriptionRepository.changes.collect { load(keep = shownShows(), request = lastRequest) }
        }
    }

    /**
     * Asks the server. Meanwhile [keep] stays on screen or, without it, the shows
     * saved from an earlier answer appear. They also stay if the server fails.
     *
     * Cancels the load in flight, so a slow old response cannot replace a newer one.
     */
    private fun load(keep: HomeUiState.Success? = null, request: suspend (LoadFrom) -> PekResult<List<Show>>) {
        lastRequest = request
        isUpToDate = false
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = keep ?: HomeUiState.Loading
            val savedShows = launch { if (keep == null) showSaved(request) }

            when (val result = request(LoadFrom.Server)) {
                is PekResult.Success -> {
                    savedShows.cancel()
                    isUpToDate = true
                    _uiState.value = result.data.toUiState()
                }

                is PekResult.Failure -> {
                    savedShows.join()
                    _uiState.value = shownShows()?.copy(isRefreshing = false, updateFailed = true)
                        ?: HomeUiState.Error(result.error)
                }
            }
        }
    }

    private suspend fun showSaved(request: suspend (LoadFrom) -> PekResult<List<Show>>) {
        val saved = request(LoadFrom.Saved).getOrDefault(emptyList())
        if (saved.isNotEmpty()) _uiState.value = HomeUiState.Success(saved)
    }

    private fun shownShows() = _uiState.value as? HomeUiState.Success

    private fun List<Show>.toUiState() = if (isEmpty()) HomeUiState.Empty else HomeUiState.Success(this)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
