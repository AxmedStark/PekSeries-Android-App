package az.pekstudios.pekseries.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Show
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

sealed interface SearchUiState {
    /** Query too short to be worth a request. */
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(val shows: List<Show>) : SearchUiState
    data class Empty(val query: String) : SearchUiState
    data class Error(val error: DataError) : SearchUiState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val showRepository: ShowRepository,
    private val subscriptionRepository: SubscriptionRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val retries = MutableStateFlow(0)

    /**
     * debounce + flatMapLatest replaces the hand-rolled `searchJob?.cancel()`
     * plus `delay(500)`. flatMapLatest cancels the in-flight request when a new
     * query arrives, so a slow response for "brea" can no longer land after
     * "breaking bad" and overwrite the newer results.
     */
    val uiState: StateFlow<SearchUiState> = _searchQuery
        .debounce(DEBOUNCE_MS)
        .distinctUntilChanged()
        .combine(retries) { query, _ -> query }
        .flatMapLatest { query ->
            if (query.trim().length < MIN_QUERY_LENGTH) flowOf(SearchUiState.Idle) else resultsFor(query)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SearchUiState.Idle,
        )

    fun onQueryChange(query: String) {
        _searchQuery.value = query
    }

    /** Sends the same query again. Setting it again would do nothing, because it did not change. */
    fun retry() = retries.update { it + 1 }

    /**
     * Searches again after a subscription was added or removed, because the results are
     * marked with it. Meanwhile they stay on screen, and also if that search fails.
     */
    private fun resultsFor(query: String): Flow<SearchUiState> = subscriptionRepository.changes
        .onStart { emit(Unit) }
        .mapLatest { search(query) }
        .runningReduce { shown, new ->
            val keepShown = shown is SearchUiState.Success && new is SearchUiState.Error
            if (keepShown) shown else new
        }
        .onStart { emit(SearchUiState.Loading) }

    private suspend fun search(query: String): SearchUiState = when (val result = showRepository.search(query.trim())) {
        is PekResult.Failure -> SearchUiState.Error(result.error)

        is PekResult.Success ->
            if (result.data.isEmpty()) SearchUiState.Empty(query) else SearchUiState.Success(result.data)
    }

    private companion object {
        const val DEBOUNCE_MS = 400L
        const val MIN_QUERY_LENGTH = 3
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
