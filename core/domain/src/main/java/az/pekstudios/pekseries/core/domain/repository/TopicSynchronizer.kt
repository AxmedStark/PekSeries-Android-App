package az.pekstudios.pekseries.core.domain.repository

import az.pekstudios.pekseries.core.domain.PekResult

/**
 * Keeps FCM topic subscriptions in step with the user's Firestore watchlist.
 *
 * FCM binds topic subscriptions to the *registration token*, not to the account.
 * A new token — from a reinstall, cleared app data, or a periodic rotation —
 * starts with no subscriptions at all, and FCM does not migrate them. Unless
 * something re-subscribes, pushes stop silently and permanently.
 */
interface TopicSynchronizer {

    /** Re-applies every topic subscription for the signed-in user. After a failure it has to be tried again. */
    suspend fun reconcile(): PekResult<Unit>

    /**
     * Ends the notifications of the account on this phone. To be called before it
     * signs out, because nobody may read its subscriptions after that.
     * Works offline: FCM keeps the requests and sends them when the phone is online.
     */
    suspend fun leave()
}
