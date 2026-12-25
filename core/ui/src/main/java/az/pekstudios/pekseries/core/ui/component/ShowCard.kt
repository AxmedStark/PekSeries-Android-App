package az.pekstudios.pekseries.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.ui.R
import java.util.Locale

/** One show in a list, with its premiere date and rating if they are known. */
@Composable
fun ShowCard(show: Show, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PekCard(onClick = onClick, modifier = modifier) {
        Poster(url = show.imageUrl, modifier = Modifier.size(60.dp, 80.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(show.title, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium)
            show.premiereDate?.let {
                Text(
                    text = stringResource(R.string.show_premiere, it),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            show.rating?.let {
                Text(
                    // Always with a point: "8.5", not "8,5".
                    text = stringResource(R.string.show_rating, String.format(Locale.US, "%.1f", it)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (show.isSubscribed) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.subscribed),
                tint = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}

@Preview
@Composable
internal fun ShowCardPreview() = PreviewScreen {
    val show = Show(
        id = TvMazeId("1"),
        title = "Severance",
        premiereDate = "18-02-2022",
        rating = 8.4,
        imageUrl = "https://example.com/poster.jpg",
    )
    ShowCard(show, onClick = {})
    ShowCard(show.copy(isSubscribed = true), onClick = {})
    ShowCard(show.copy(title = "The Lord of the Rings: The Rings of Power", isSubscribed = true), onClick = {})
    ShowCard(Show(id = TvMazeId("2"), title = "Only a title"), onClick = {})
}
