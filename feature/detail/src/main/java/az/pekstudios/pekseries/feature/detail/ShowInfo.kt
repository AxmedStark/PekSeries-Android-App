package az.pekstudios.pekseries.feature.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.model.ShowDetails
import az.pekstudios.pekseries.core.ui.component.PekButton
import az.pekstudios.pekseries.core.ui.component.PekCard
import az.pekstudios.pekseries.core.ui.component.Poster
import az.pekstudios.pekseries.core.ui.component.toUserMessage
import java.util.Locale

/** Genres, rating, description and poster. */
@Composable
internal fun ShowFacts(details: ShowDetails, onPosterClick: () -> Unit, modifier: Modifier = Modifier) {
    val overview = remember(details) { details.overview?.replace(Regex("<.*?>"), "") }
    val rating = details.rating?.let { String.format(Locale.US, "%.1f", it) }
    val posterName = stringResource(R.string.detail_poster)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = details.genres.joinToString(", "),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text =
                    rating?.let { stringResource(R.string.detail_rating, it) }
                        ?: stringResource(R.string.detail_no_rating),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = overview ?: stringResource(R.string.detail_no_description),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Poster(
                url = details.posterUrl,
                modifier = Modifier
                    .size(110.dp, 160.dp)
                    .semantics { contentDescription = posterName }
                    .clickable(role = Role.Button, onClick = onPosterClick),
            )
        }
    }
}

/** Subscribing needs the server, so the button is off without internet. */
@Composable
internal fun SubscribeButton(uiState: DetailUiState, isOnline: Boolean, onClick: () -> Unit) {
    if (uiState.canSubscribe) {
        PekButton(
            text = stringResource(if (uiState.isSubscribed) R.string.detail_unsubscribe else R.string.detail_subscribe),
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            enabled = isOnline,
            isQuiet = uiState.isSubscribed,
        )
        uiState.error?.let {
            Text(
                text = it.toUserMessage(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    } else if (uiState.cannotSubscribe) {
        PekCard {
            Text(
                text = stringResource(R.string.detail_cannot_subscribe),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    } else {
        // Keeps the place of the button, so the text below does not jump when it appears.
        Spacer(modifier = Modifier.height(50.dp))
    }
}
