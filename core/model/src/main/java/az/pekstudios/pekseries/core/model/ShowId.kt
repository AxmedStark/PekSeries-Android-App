package az.pekstudios.pekseries.core.model

private const val TVMAZE_KEY_PREFIX = "tvmaze_"

/**
 * The id of a show, in one of the two catalogues the app uses. The same number
 * means a different show in each, so the types keep them apart.
 */
sealed interface ShowId {

    /**
     * The id as text that also says which catalogue it is from. For places that
     * only take text, such as screen routes and list keys. [fromKey] reads it back.
     */
    val key: String

    companion object {
        fun fromKey(key: String): ShowId = if (key.startsWith(TVMAZE_KEY_PREFIX)) {
            TvMazeId(key.removePrefix(TVMAZE_KEY_PREFIX))
        } else {
            TmdbId(key)
        }
    }
}

/** Used for show details and the lists on the home screen. */
@JvmInline
value class TmdbId(val value: String) : ShowId {
    override val key: String get() = value
}

/** Used for episodes, subscriptions and push topics. */
@JvmInline
value class TvMazeId(val value: String) : ShowId {
    override val key: String get() = TVMAZE_KEY_PREFIX + value
}
