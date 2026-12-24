package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.di.ApplicationScope
import az.pekstudios.pekseries.core.domain.getOrDefault
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionBackfill
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TmdbIdBackfill @Inject constructor(
    private val authRepository: AuthRepository,
    private val showRepository: ShowRepository,
    private val subscriptionRepository: SubscriptionRepository,
    @ApplicationScope private val scope: CoroutineScope,
) : SubscriptionBackfill {

    private val started = AtomicBoolean(false)

    override fun start() {
        if (!started.compareAndSet(false, true)) return

        scope.launch {
            authRepository.isSignedIn
                .distinctUntilChanged()
                .collect { signedIn -> if (signedIn) addMissingIds() }
        }
    }

    /**
     * One show at a time, so a long watchlist does not trip TVMaze's rate limit.
     * A show TMDB does not know is skipped. Any other failure ends the run, and
     * the next start of the app picks up whatever is left.
     */
    private suspend fun addMissingIds() {
        val tvMazeIds = subscriptionRepository.getIdsWithoutTmdbId().getOrDefault(emptySet())

        for (tvMazeId in tvMazeIds) {
            val result = when (val tmdbId = showRepository.findTmdbId(tvMazeId)) {
                is PekResult.Success -> subscriptionRepository.saveTmdbId(tvMazeId, tmdbId.data)
                is PekResult.Failure -> tmdbId
            }
            if (result is PekResult.Failure && result.error != DataError.NotFound) return
        }
    }
}
