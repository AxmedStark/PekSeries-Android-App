package az.pekstudios.pekseries.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notification_history")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    /** Whose notification it is: the id of the signed-in user when it arrived. */
    val accountId: String,
    val title: String,
    val body: String,
    val showId: String?,
    val timestamp: Long = System.currentTimeMillis(),
)
