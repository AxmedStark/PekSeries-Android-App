package az.pekstudios.pekseries.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationsPerAccountMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** Updating the app must not cost anyone their history. */
    @Test
    fun `notifications from before belong to the signed-in user`() = runTest {
        saveWithVersion1("Severance")

        val saved = updated(userId = "user-1") { it.getNotifications("user-1").first() }

        assertThat(saved).containsExactly(
            NotificationEntity(
                id = 1,
                accountId = "user-1",
                title = "Severance",
                body = "S2 E8",
                showId = "42",
                timestamp = 1_000,
            ),
        )
    }

    /** Nobody could ever see or delete them. */
    @Test
    fun `notifications from before are removed if nobody is signed in`() = runTest {
        saveWithVersion1("Severance")

        val deleted = updated(userId = null) { it.deleteNotifications("") }

        assertThat(deleted).isEqualTo(0)
    }

    /** The table is the one in schemas/1.json. */
    private fun saveWithVersion1(title: String) {
        context.openOrCreateDatabase(NAME, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                "CREATE TABLE `notification_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `body` TEXT NOT NULL, `showId` TEXT, `timestamp` INTEGER NOT NULL)",
            )
            db.execSQL(
                "INSERT INTO notification_history (title, body, showId, timestamp) VALUES (?, 'S2 E8', '42', 1000)",
                arrayOf(title),
            )
            db.version = 1
        }
    }

    private suspend fun <T> updated(userId: String?, read: suspend (NotificationDao) -> T): T {
        val database = Room.databaseBuilder(context, PekDatabase::class.java, NAME)
            .addMigrations(NotificationsPerAccountMigration { userId })
            .allowMainThreadQueries()
            .build()
        return try {
            read(database.notificationDao())
        } finally {
            database.close()
        }
    }

    private companion object {
        const val NAME = "old.db"
    }
}
