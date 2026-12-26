package az.pekstudios.pekseries.core.model

/** @property premiereDate day, month and year. */
data class Show(
    val id: ShowId,
    val title: String,
    val premiereDate: String? = null,
    val rating: Double? = null,
    val nextEpisode: NextEpisode? = null,
    val imageUrl: String? = null,
    val isNew: Boolean = false,
    val isSubscribed: Boolean = false,
)

/**
 * The next episode of a show, with the day and time it airs in the time zone of the phone.
 *
 * @property time null if it is not known, which is common for streaming.
 */
data class NextEpisode(
    val season: Int,
    val number: Int,
    val name: String,
    val date: String,
    val time: String?,
    val airTimeMs: Long,
)

data class Episode(
    val id: String,
    val name: String,
    val season: Int,
    val number: Int,
    val airdate: String? = null,
    val airstamp: String? = null,
    val runtime: Int? = null,
)

/**
 * Show metadata for the detail screen, mapped from the TMDB response so that no
 * wire DTO reaches the UI.
 */
data class ShowDetails(
    val id: TmdbId,
    val title: String,
    val overview: String?,
    val rating: Double?,
    val genres: List<String> = emptyList(),
    val posterUrl: String? = null,
    val imdbId: String? = null,
    val tvdbId: Int? = null,
)

data class WatchStats(val seriesCount: Int = 0, val episodeCount: Int = 0, val totalMinutes: Int = 0) {
    val totalHours: Int get() = totalMinutes / 60

    companion object {
        val EMPTY = WatchStats()
    }
}

/**
 * What the profile screen renders: provider identity with any local override
 * already applied, so the UI never has to decide which value wins.
 */
data class UserProfile(
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val pushEnabled: Boolean = true,
    val isSignedIn: Boolean = false,
    val hasCustomDisplayName: Boolean = false,
    val hasCustomPhoto: Boolean = false,
)
