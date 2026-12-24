package az.pekstudios.pekseries.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.UserProfileRepository
import az.pekstudios.pekseries.core.model.UserProfile
import az.pekstudios.pekseries.core.model.Show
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
    data class Success(val shows: List<Show>) : HomeUiState

    /** Reached the server, but there is genuinely nothing to show. */
    data object Empty : HomeUiState

    data class Error(val error: DataError) : HomeUiState
}

enum class HomeCategory(val label: String) {
    AiringToday("Airing Now"),
    Popular("Popular"),
    Upcoming("Upcoming"),
    ;

    companion object {
        fun fromLabel(label: String): HomeCategory =
            entries.firstOrNull { it.label == label } ?: AiringToday
    }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val showRepository: ShowRepository,
    userProfileRepository: UserProfileRepository,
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

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val genreMap = mapOf(
        "Action & Adventure" to "10759",
        "Animation" to "16",
        "Comedy" to "35",
        "Crime" to "80",
        "Documentary" to "99",
        "Drama" to "18",
        "Family" to "10751",
        "Sci-Fi & Fantasy" to "10765",
        "Mystery" to "9648",
        "Reality" to "10764",
        "Talk" to "10767",
        "Western" to "10770",
    )

    private val typeMap = mapOf(
        "Scripted" to "4",
        "Miniseries" to "2",
        "Documentary" to "0",
        "Reality" to "3",
        "Talk Show" to "5",
        "News" to "1",
    )

    private var loadJob: Job? = null

    /** What the screen is showing, kept so [retry] can repeat it. */
    private var lastRequest: suspend () -> PekResult<List<Show>> = showRepository::getAiringToday

    init {
        loadEpisodes()
    }

    fun loadEpisodes(filterCategory: String = HomeCategory.AiringToday.label) {
        val category = HomeCategory.fromLabel(filterCategory)
        load {
            when (category) {
                HomeCategory.Popular -> showRepository.getTrending()
                HomeCategory.Upcoming -> showRepository.getUpcomingPremieres()
                HomeCategory.AiringToday -> showRepository.getAiringToday()
            }
        }
    }

    fun applyFilters(genre: String, type: String, year: String) {
        load {
            showRepository.discover(
                genreId = genreMap[genre]?.takeUnless { genre.isUnset() },
                year = year.takeUnless { it.isUnset() },
                typeId = typeMap[type]?.takeUnless { type.isUnset() },
            )
        }
    }

    /** Repeats the last request, filters included. Also used by pull-to-refresh. */
    fun retry() = load(lastRequest)

    /** Cancels the load in flight, so a slow old response cannot replace a newer one. */
    private fun load(request: suspend () -> PekResult<List<Show>>) {
        lastRequest = request
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            _uiState.value = request().toUiState()
        }
    }

    private fun String.isUnset(): Boolean = this == "All" || this in UNSET_LABELS

    private fun PekResult<List<Show>>.toUiState(): HomeUiState = when (this) {
        is PekResult.Failure -> HomeUiState.Error(error)
        is PekResult.Success -> if (data.isEmpty()) HomeUiState.Empty else HomeUiState.Success(data)
    }

    private companion object {
        val UNSET_LABELS = setOf("Genre", "Type", "Year")
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
