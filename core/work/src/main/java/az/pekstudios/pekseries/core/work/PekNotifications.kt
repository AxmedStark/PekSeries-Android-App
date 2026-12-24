package az.pekstudios.pekseries.core.work

import az.pekstudios.pekseries.core.model.TVMAZE_ID_PREFIX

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
    fun showUri(showId: String): String = "$SCHEME://$HOST_SHOW/$showId"

    const val SHOW_URI_PATTERN = "$SCHEME://$HOST_SHOW/{showId}"

    /**
     * The id the detail screen expects for a show opened from a push. The Cloud
     * Function sends the bare TVMaze id, which the screen would read as TMDB.
     */
    fun detailId(tvMazeId: String): String =
        TVMAZE_ID_PREFIX + tvMazeId.removePrefix(TVMAZE_ID_PREFIX)
}

object PekNotificationChannels {
    const val NEW_EPISODES_ID = "pekseries_new_episodes"
}
