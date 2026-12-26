package az.pekstudios.pekseries

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.startup.InitializationProvider
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BackgroundWorkTest {

    /** It would not know how to create the app's workers, so they would fail and nobody would see it. */
    @Test
    fun `WorkManager does not start by itself`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val startedByThemselves = context.packageManager
            .getProviderInfo(ComponentName(context, InitializationProvider::class.java), PackageManager.GET_META_DATA)
            .metaData.keySet()

        assertThat(startedByThemselves).doesNotContain("androidx.work.WorkManagerInitializer")
    }
}
