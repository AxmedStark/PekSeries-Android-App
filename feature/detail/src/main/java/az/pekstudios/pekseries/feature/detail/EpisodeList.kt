package az.pekstudios.pekseries.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.model.Episode

internal fun LazyListScope.episodes(uiState: DetailUiState, state: EpisodeListState) {
    val episodes = uiState.episodes

    stickyHeader { EpisodesHeader(count = episodes.size, isExpanded = state.isExpanded, onClick = state::toggle) }
    if (!state.isExpanded) return

    if (episodes.isEmpty() && !uiState.isLoading) {
        item {
            Text(
                text = stringResource(
                    if (uiState.updateFailed) R.string.detail_episodes_failed else R.string.detail_no_episodes,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
    items(episodes.take(state.visibleCount)) { episode ->
        EpisodeRow(
            episode = episode,
            isSelected = episode.id == (state.selectedId ?: episodes.first().id),
            onClick = { state.selectedId = episode.id },
        )
    }
    val hidden = episodes.size - state.visibleCount
    if (hidden > 0) {
        item {
            TextButton(onClick = state::showMore, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                Text(stringResource(R.string.detail_show_more, hidden))
            }
        }
    }
}

@Composable
private fun EpisodesHeader(count: Int, isExpanded: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = stringResource(R.string.detail_episodes, count), style = MaterialTheme.typography.titleLarge)
        Icon(
            imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
        )
    }
}

@Composable
private fun EpisodeRow(episode: Episode, isSelected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) primary.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.detail_episode, episode.season, episode.number, episode.name),
            color = if (isSelected) primary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = episode.airdate ?: stringResource(R.string.detail_no_date),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
