package az.pekstudios.pekseries.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Until version 2 nobody knew whose notifications these were. They belong to whoever is signed in
 * while the app is updated; without anyone, nobody could ever see or delete them.
 */
internal class NotificationsPerAccountMigration(private val userIdNow: () -> String?) : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notification_history ADD COLUMN accountId TEXT NOT NULL DEFAULT ''")

        val userId = userIdNow()
        if (userId == null) {
            db.execSQL("DELETE FROM notification_history")
        } else {
            db.execSQL("UPDATE notification_history SET accountId = ?", arrayOf(userId))
        }
    }
}
