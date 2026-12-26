package az.pekstudios.pekseries.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.di.ApplicationScope
import az.pekstudios.pekseries.core.domain.flatMap
import az.pekstudios.pekseries.core.domain.getOrDefault
import az.pekstudios.pekseries.core.domain.getOrNull
import az.pekstudios.pekseries.core.domain.map
import az.pekstudios.pekseries.core.domain.onSuccess
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.NetworkMonitor
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.ShowDetails
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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

data class DetailUiState(
    val details: ShowDetails? = null,
    val episodes: List<Episode> = emptyList(),
    /** The server has not answered yet. Saved data may already be on screen. */
    val isLoading: Boolean = true,
    val isSubscribed: Boolean = false,
    val canSubscribe: Boolean = false,
    val error: DataError? = null,
    /** Some of what is on screen is saved or missing, because the server could not be asked. */
    val updateFailed: Boolean = false,
) {
    /** The server has answered, and the show cannot be tracked. */
    val cannotSubscribe: Boolean get() = details != null && !canSubscribe && !isLoading && !updateFailed
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val showRepository: ShowRepository,
    private val subscriptionRepository: SubscriptionRepository,
    networkMonitor: NetworkMonitor,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = true)

    private var passedId: ShowId? = null
    private var currentTvMazeId: TvMazeId? = null
    private var currentTmdbId: TmdbId? = null

    private var loadJob: Job? = null
    private var toggleJob: Job? = null

    /** Whether the server's own answer is on screen, rather than saved data or an error. */
    private var isUpToDate = false

    init {
        updateWhenBackOnline()
    }

    fun loadEpisodes(passedId: ShowId) {
        if (passedId != this.passedId) {
            this.passedId = passedId
            currentTvMazeId = null
            currentTmdbId = null
            _uiState.value = DetailUiState()
        }
        load()
    }

    fun retry() = load()

    /**
     * The load in flight is awaited first: it may still bring an older answer than
     * this one, or show that the saved answer on the button was out of date.
     *
     * Goes on after the user has left the screen: stopped halfway, the show would not
     * be saved, or it would be saved without its notifications.
     */
    fun toggleSubscription() {
        if (toggleJob?.isActive == true) return
        val wanted = !_uiState.value.isSubscribed

        toggleJob = applicationScope.launch(Dispatchers.Main.immediate) {
            loadJob?.join()
            val mazeId = currentTvMazeId ?: return@launch
            val tmdbId = currentTmdbId ?: return@launch
            if (_uiState.value.isSubscribed == wanted) return@launch
            _uiState.update { it.copy(error = null) }

            when (val result = subscriptionRepository.setSubscribed(mazeId, tmdbId, wanted)) {
                is PekResult.Success -> _uiState.update { it.copy(isSubscribed = wanted) }
                is PekResult.Failure -> _uiState.update { it.copy(error = result.error) }
            }
        }
    }

    /** Nothing is loaded if the show is up to date, so a weak signal does not cost requests. */
    private fun updateWhenBackOnline() {
        viewModelScope.launch {
            var wasOffline = false
            isOnline.collect { online ->
                if (online && wasOffline && !isUpToDate) load()
                wasOffline = !online
            }
        }
    }

    /**
     * Fills the screen with what is saved, then asks the server. What the server
     * could not be asked for stays as it is.
     */
    private fun load() {
        val id = passedId ?: return
        isUpToDate = false
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            // One after the other, so a saved answer can never replace a newer one.
            // Reading the phone takes milliseconds, so this hardly delays the server.
            if (_uiState.value.details == null) showParts(id, LoadFrom.Saved)
            val result = showParts(id, LoadFrom.Server)

            isUpToDate = result is PekResult.Success
            _uiState.update {
                val error = (result as? PekResult.Failure)?.error
                it.copy(
                    isLoading = false,
                    // Without details to keep, an empty screen needs the full explanation.
                    error = error.takeIf { _ -> it.details == null },
                    updateFailed = error != null && it.details != null,
                )
            }
        }
    }

    /** Puts each part on screen as soon as it is there, and stops at the first that fails. */
    private suspend fun showParts(passedId: ShowId, from: LoadFrom): PekResult<Unit> {
        val savedOnly = from == LoadFrom.Saved
        // Screens can be opened with either id: a push carries the TVMaze id,
        // the home grid carries the TMDB one.
        val tmdbId = when (passedId) {
            is TmdbId -> PekResult.Success(passedId)
            is TvMazeId -> showRepository.findTmdbId(passedId, savedOnly)
        }
        return tmdbId
            .flatMap { id -> showRepository.getShowDetails(id, savedOnly).onSuccess { currentTmdbId = id } }
            .onSuccess { details -> _uiState.update { it.copy(details = details) } }
            .flatMap { if (passedId is TvMazeId) PekResult.Success(passedId) else findTvMazeId(it, savedOnly) }
            .flatMap { if (it == null) PekResult.Success(Unit) else showEpisodes(it, from) }
    }

    /** @return `null` if TVMaze does not have the show: its details are still worth showing. */
    private suspend fun findTvMazeId(details: ShowDetails, savedOnly: Boolean): PekResult<TvMazeId?> {
        val result = showRepository.findTvMazeId(details, savedOnly)
        return if (result == PekResult.Failure(DataError.NotFound)) PekResult.Success(null) else result
    }

    private suspend fun showEpisodes(tvMazeId: TvMazeId, from: LoadFrom): PekResult<Unit> = coroutineScope {
        val subscription = async { subscriptionRepository.isSubscribed(tvMazeId, from).getOrNull() }
        val episodes = showRepository.getEpisodes(tvMazeId, savedOnly = from == LoadFrom.Saved)
        val isSubscribed = subscription.await()

        currentTvMazeId = tvMazeId
        _uiState.update {
            it.copy(
                episodes = episodes.getOrDefault(it.episodes),
                isSubscribed = isSubscribed ?: it.isSubscribed,
                // The button would say "Add" while nobody knows whether the show is already added.
                canSubscribe = it.canSubscribe || isSubscribed != null || from == LoadFrom.Server,
            )
        }
        episodes.map { }
    }
}
