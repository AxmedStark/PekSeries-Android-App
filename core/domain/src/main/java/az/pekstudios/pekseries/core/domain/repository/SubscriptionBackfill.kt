package az.pekstudios.pekseries.core.domain.repository

/**
 * Adds the TMDB id to subscriptions saved before the app stored it, so the home
 * screen can mark them as subscribed.
 */
interface SubscriptionBackfill {

    /** Starts observing auth state; safe to call more than once. */
    fun start()
}
