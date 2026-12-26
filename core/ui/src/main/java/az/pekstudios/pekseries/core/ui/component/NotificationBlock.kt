package az.pekstudios.pekseries.core.ui.component

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import az.pekstudios.pekseries.core.ui.R

/** A setting of Android that stops the notifications. [settings] is where it can be changed. */
class NotificationBlock internal constructor(
    @StringRes internal val title: Int,
    @StringRes internal val text: Int,
    internal val settings: Intent,
)

/** `null` if notifications can arrive. Checked again when the user comes back from the settings. */
@Composable
fun rememberNotificationBlock(): NotificationBlock? {
    val context = LocalContext.current
    var block by remember(context) { mutableStateOf(context.findNotificationBlock()) }

    LifecycleResumeEffect(context) {
        block = context.findNotificationBlock()
        onPauseOrDispose {}
    }
    return block
}

/** Opens the right settings, because Android drops the notifications without a word. */
@Composable
fun NotificationBlockCard(block: NotificationBlock, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    PekCard(modifier = modifier, onClick = { context.startActivity(block.settings) }) {
        IconTile(Icons.Default.NotificationsOff)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(block.title),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(block.text),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun Context.findNotificationBlock(): NotificationBlock? {
    // The app is still allowed to notify when only one kind of its notifications is off.
    val blockedChannel = getSystemService<NotificationManager>()?.notificationChannels
        ?.firstOrNull { it.importance == NotificationManager.IMPORTANCE_NONE }

    return when {
        !NotificationManagerCompat.from(this).areNotificationsEnabled() -> notificationsOff(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
        )

        blockedChannel != null -> notificationsOff(
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, blockedChannel.id),
        )

        isBackgroundRestricted() -> NotificationBlock(
            title = R.string.battery_restricted,
            text = R.string.battery_restricted_about,
            settings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()),
        )

        else -> null
    }
}

private fun notificationsOff(settings: Intent) =
    NotificationBlock(title = R.string.notifications_off, text = R.string.notifications_off_about, settings = settings)

/** The user or the phone's battery care chose "Restricted" for this app. FCM may not wake it then. */
private fun Context.isBackgroundRestricted(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
    getSystemService<ActivityManager>()?.isBackgroundRestricted == true

@Preview
@Composable
internal fun NotificationBlockCardPreview() = PreviewScreen {
    NotificationBlockCard(notificationsOff(Intent()))
    NotificationBlockCard(
        NotificationBlock(R.string.battery_restricted, R.string.battery_restricted_about, settings = Intent()),
    )
}
