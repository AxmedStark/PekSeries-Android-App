package az.pekstudios.pekseries.core.domain.usecase

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.getOrDefault
import az.pekstudios.pekseries.core.domain.getOrNull
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.model.WatchStats
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

/**
 * Totals shown on the profile screen.
 *
 * This existed twice before, and the two copies had already drifted:
 * ProfileViewModel summed each episode's real `runtime`, while WatchlistViewModel
 * multiplied the episode count by a hardcoded 45 minutes, so the same user saw
 * two different "hours watched" figures depending on the screen. One
 * implementation, used by both.
 */
class GetWatchStatsUseCase @Inject constructor(
    private val subscriptionRepository: SubscriptionRepository,
    private val showRepository: ShowRepository,
) {
    /** Saved stats are all or nothing: they fail if the episodes of one show are not on the phone. */
    suspend operator fun invoke(from: LoadFrom): PekResult<WatchStats> =
        when (val ids = subscriptionRepository.getSubscribedIds(from)) {
            is PekResult.Success -> countEpisodes(ids.data, from)
            is PekResult.Failure -> ids
        }

    private suspend fun countEpisodes(ids: Set<TvMazeId>, from: LoadFrom): PekResult<WatchStats> {
        val perShow = coroutineScope {
            ids.map { id -> async { episodesOf(id, from) } }.awaitAll()
        }
        val episodes = perShow.flatMap { it.getOrDefault(emptyList()) }

        return perShow.filterIsInstance<PekResult.Failure>().firstOrNull() ?: PekResult.Success(
            WatchStats(
                seriesCount = ids.size,
                episodeCount = episodes.size,
                // Fall back to 45 minutes only when the API omits a
                // runtime, rather than for every episode.
                totalMinutes = episodes.sumOf { it.runtime ?: DEFAULT_RUNTIME_MINUTES },
            ),
        )
    }

    private suspend fun episodesOf(id: TvMazeId, from: LoadFrom): PekResult<List<Episode>> = when (from) {
        LoadFrom.Saved -> showRepository.getEpisodes(id, savedOnly = true)

        LoadFrom.Server -> {
            val episodes = showRepository.getEpisodes(id).getOrNull()
                ?: showRepository.getEpisodes(id, savedOnly = true).getOrDefault(emptyList())
            PekResult.Success(episodes)
        }
    }

    private companion object {
        const val DEFAULT_RUNTIME_MINUTES = 45
    }
}
