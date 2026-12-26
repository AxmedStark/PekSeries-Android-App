package az.pekstudios.pekseries.feature.home

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.ui.component.NotificationBlockCard
import az.pekstudios.pekseries.core.ui.component.PekEmptyView
import az.pekstudios.pekseries.core.ui.component.PekErrorView
import az.pekstudios.pekseries.core.ui.component.PekLoadingView
import az.pekstudios.pekseries.core.ui.component.ShowCard
import az.pekstudios.pekseries.core.ui.component.UpdateFailedLabel
import az.pekstudios.pekseries.core.ui.component.UserPhoto
import az.pekstudios.pekseries.core.ui.component.rememberNotificationBlock
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onNavigateToDetail: (ShowId) -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    val filters = selection as? HomeFilters ?: HomeFilters()
    var isFilterSheetOpen by remember { mutableStateOf(false) }
    val shown = uiState as? HomeUiState.Success
    val notificationBlock = rememberNotificationBlock()

    // Ends the "time to full display" that :benchmark and Play Console measure.
    ReportDrawnWhen { uiState !is HomeUiState.Loading }

    if (isFilterSheetOpen) {
        FilterSheet(
            filters = filters,
            onFiltersChange = viewModel::applyFilters,
            onDismiss = { isFilterSheetOpen = false },
        )
    }

    PullToRefreshBox(
        isRefreshing = uiState is HomeUiState.Loading || shown?.isRefreshing == true,
        onRefresh = viewModel::retry,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(modifier = Modifier.padding(16.dp)) {
            item {
                val firstName = profile.displayName.substringBefore(' ')
                HomeHeader(
                    name = firstName.ifBlank { stringResource(R.string.home_unknown_user) },
                    photoUrl = profile.photoUrl,
                    onProfileClick = onNavigateToProfile,
                    onNotificationsClick = onNavigateToNotifications,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
            notificationBlock?.let { block ->
                item {
                    NotificationBlockCard(block)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            item {
                Categories(selected = selection as? HomeCategory, onSelect = viewModel::loadEpisodes)
                Spacer(modifier = Modifier.height(16.dp))
            }
            item {
                ResultsHeader(
                    updateFailed = shown?.updateFailed == true,
                    isOnline = isOnline,
                    isFiltered = filters != HomeFilters(),
                    onFiltersClick = { isFilterSheetOpen = true },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            results(uiState, onRetry = viewModel::retry, onShowClick = onNavigateToDetail)
        }
    }
}

private fun LazyListScope.results(uiState: HomeUiState, onRetry: () -> Unit, onShowClick: (ShowId) -> Unit) {
    when (uiState) {
        is HomeUiState.Success ->
            // Keys keep the scroll position when the new list replaces the saved one.
            items(uiState.shows, key = { it.id.key }) { show ->
                ShowCard(show, onClick = { onShowClick(show.id) })
                Spacer(modifier = Modifier.height(12.dp))
            }

        HomeUiState.Loading -> item { PekLoadingView() }

        HomeUiState.Empty -> item { PekEmptyView(stringResource(R.string.home_empty)) }

        is HomeUiState.Error -> item { PekErrorView(error = uiState.error, onRetry = onRetry) }
    }
}

@Composable
private fun Categories(selected: HomeCategory?, onSelect: (HomeCategory) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(HomeCategory.entries) { category ->
            FilterChip(
                selected = category == selected,
                onClick = { onSelect(category) },
                label = { Text(stringResource(category.label)) },
            )
        }
    }
}

@Composable
internal fun HomeHeader(
    name: String,
    photoUrl: String?,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserPhoto(
            url = photoUrl,
            size = 40.dp,
            contentDescription = stringResource(R.string.home_profile),
            onClick = onProfileClick,
        )
        Text(
            text = stringResource(R.string.home_greeting, name),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNotificationsClick) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = stringResource(R.string.home_notifications),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** [isFiltered] makes the filter icon yellow. */
@Composable
internal fun ResultsHeader(updateFailed: Boolean, isOnline: Boolean, isFiltered: Boolean, onFiltersClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.home_results),
            color = colors.primary,
            style = MaterialTheme.typography.titleLarge,
        )
        if (updateFailed) {
            UpdateFailedLabel(isOnline = isOnline)
        }
        IconButton(onClick = onFiltersClick) {
            Icon(
                imageVector = Icons.Default.FilterList,
                contentDescription = stringResource(R.string.home_filters),
                tint = if (isFiltered) colors.secondary else colors.primary,
            )
        }
    }
}

@Preview
@Composable
internal fun HomeHeadersPreview() = PekSeriesTheme {
    Surface {
        Column(modifier = Modifier.padding(16.dp)) {
            HomeHeader("Alex", photoUrl = null, onProfileClick = {}, onNotificationsClick = {})
            ResultsHeader(updateFailed = true, isOnline = false, isFiltered = true, onFiltersClick = {})
        }
    }
}
