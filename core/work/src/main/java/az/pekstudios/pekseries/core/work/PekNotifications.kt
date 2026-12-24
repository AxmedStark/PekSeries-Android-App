package az.pekstudios.pekseries.core.work

import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.model.TvMazeId

/**
 * Deep-link contract shared between the notification builder and the app's
 * navigation graph.
 *
 * :core:work cannot reference MainActivity without inverting the module
 * dependency, so the notification fires an implicit VIEW intent at this URI and
 * the app module declares the matching intent-filter.
 */
object PekDeepLink {
    const val SCHEME = "pekseries"
    const val HOST_SHOW = "show"

    /** pekseries://show/{showId} */
    fun showUri(showId: TvMazeId): String = "$SCHEME://$HOST_SHOW/${showId.value}"

    const val SHOW_URI_PATTERN = "$SCHEME://$HOST_SHOW/{showId}"

    /** Reads the id in a push or a link. It is always a TVMaze one, although the Cloud Function does not mark it. */
    fun showId(text: String): TvMazeId = ShowId.fromKey(text) as? TvMazeId ?: TvMazeId(text)
}

object PekNotificationChannels {
    const val NEW_EPISODES_ID = "pekseries_new_episodes"
}
