package az.pekstudios.pekseries.feature.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.database.NotificationEntity
import az.pekstudios.pekseries.core.ui.component.IconTile
import az.pekstudios.pekseries.core.ui.component.NotificationBlock
import az.pekstudios.pekseries.core.ui.component.NotificationBlockCard
import az.pekstudios.pekseries.core.ui.component.PekBackButton
import az.pekstudios.pekseries.core.ui.component.PekCard
import az.pekstudios.pekseries.core.ui.component.PekEmptyView
import az.pekstudios.pekseries.core.ui.component.rememberNotificationBlock
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsScreen(onBack: () -> Unit, viewModel: NotificationsViewModel = hiltViewModel()) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    NotificationsContent(
        notifications = notifications,
        block = rememberNotificationBlock(),
        onBack = onBack,
        onClear = viewModel::clearNotifications,
    )
}

/** @param notifications `null` until they are read from the phone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsContent(
    notifications: List<NotificationEntity>?,
    block: NotificationBlock?,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notifications_title)) },
                navigationIcon = { PekBackButton(onClick = onBack) },
                actions = {
                    if (!notifications.isNullOrEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.notifications_clear),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (notifications?.isEmpty() == true) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                PekEmptyView(stringResource(R.string.notifications_empty))
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            block?.let { item { NotificationBlockCard(it) } }
            items(notifications.orEmpty()) { NotificationItem(it) }
        }
    }
}

@Composable
private fun NotificationItem(notification: NotificationEntity) {
    val date = remember(notification.timestamp) {
        SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(notification.timestamp))
    }

    PekCard {
        IconTile(Icons.Default.Notifications)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = notification.title,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(text = notification.body, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = date,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Preview
@Composable
internal fun NotificationsContentPreview() = PekSeriesTheme {
    NotificationsContent(
        notifications = listOf(
            NotificationEntity(
                accountId = "user-1",
                title = "Severance",
                body = "S2 E8 is out today",
                showId = "1",
                timestamp = 0,
            ),
        ),
        block = null,
        onBack = {},
        onClear = {},
    )
}
