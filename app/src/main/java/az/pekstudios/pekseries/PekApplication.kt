package az.pekstudios.pekseries

import android.app.Application
import androidx.work.Configuration
import az.pekstudios.pekseries.core.domain.repository.SubscriptionBackfill
import az.pekstudios.pekseries.core.work.PekWorkerFactory
import az.pekstudios.pekseries.core.work.TopicSyncScheduler
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class PekApplication :
    Application(),
    Configuration.Provider {

    @Inject
    lateinit var topicSync: TopicSyncScheduler

    @Inject
    lateinit var workerFactory: PekWorkerFactory

    @Inject
    lateinit var subscriptionBackfill: SubscriptionBackfill

    /** WorkManager asks for it when it is first used. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            val crashlytics = FirebaseCrashlytics.getInstance()
            Timber.plant(CrashReportingTree(addNote = crashlytics::log, report = crashlytics::recordException))
        }

        topicSync.start()
        subscriptionBackfill.start()
    }
}
