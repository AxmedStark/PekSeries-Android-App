package az.pekstudios.pekseries.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.ui.R

/** One show in a list. [line] and [note] are the texts under the title, [note] is the quieter one. */
@Composable
fun ShowCard(
    title: String,
    line: String?,
    note: String?,
    posterUrl: String?,
    isSubscribed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Poster(url = posterUrl, modifier = Modifier.size(60.dp, 80.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium)
            line?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
            }
            note?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (isSubscribed) {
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
    val poster = "https://example.com/poster.jpg"
    ShowCard("Severance", "Premiere: 18-02-2022", "Rating: ★ 8.4", poster, isSubscribed = false, onClick = {})
    ShowCard("Severance", "Premiere: 18-02-2022", "Rating: ★ 8.4", poster, isSubscribed = true, onClick = {})
    ShowCard(
        title = "The Lord of the Rings: The Rings of Power",
        line = "Season 2, episode 8: Shadow and Flame",
        note = "Rating: ★ 7.3",
        posterUrl = poster,
        isSubscribed = true,
        onClick = {},
    )
    ShowCard("Only a title", null, null, null, isSubscribed = false, onClick = {})
}
