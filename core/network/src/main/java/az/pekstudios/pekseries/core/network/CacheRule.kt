package az.pekstudios.pekseries.core.network

/** Values of the `Cache-Control` request header, for calls that choose where the answer comes from. */
object CacheRule {

    /** What is saved on the phone, however old. Answers 504 if there is nothing. */
    const val SAVED_ONLY = "only-if-cached, max-stale=2147483647"

    /**
     * Always asks the server. Unlike `no-cache`, this lets the server answer
     * "not changed", and then the list is not downloaded again.
     */
    const val ASK_SERVER = "max-age=0"
}
