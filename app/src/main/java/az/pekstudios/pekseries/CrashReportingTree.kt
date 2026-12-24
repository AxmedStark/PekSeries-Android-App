package az.pekstudios.pekseries

import android.util.Log
import timber.log.Timber

/**
 * Sends logged problems from release builds to Crashlytics.
 *
 * An error with an exception becomes a report of its own. Warnings, such as a
 * request that failed offline, are only notes attached to the next report.
 */
class CrashReportingTree(private val addNote: (String) -> Unit, private val report: (Throwable) -> Unit) :
    Timber.Tree() {

    override fun isLoggable(tag: String?, priority: Int): Boolean = priority >= Log.WARN

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        // Timber appends the stack trace to the message. It would fill the small
        // note buffer, and exception messages can hold user data.
        addNote(message.lineSequence().first())
        if (priority >= Log.ERROR && t != null) report(t)
    }
}
