package az.pekstudios.pekseries.feature.watchlist

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.NextEpisode
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.ui.component.PekCard
import az.pekstudios.pekseries.core.ui.component.PekEmptyView
import az.pekstudios.pekseries.core.ui.component.PekErrorView
import az.pekstudios.pekseries.core.ui.component.Poster
import az.pekstudios.pekseries.core.ui.component.ShowCard
import az.pekstudios.pekseries.core.ui.component.UpdateFailedLabel
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme
import kotlinx.coroutines.launch

@Composable
fun WatchListScreen(onNavigateToDetail: (ShowId) -> Unit = {}, viewModel: WatchlistViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    WatchlistContent(
        uiState = uiState,
        isOnline = isOnline,
        onRefresh = { viewModel.loadData(isRefresh = true) },
        onRetry = viewModel::retry,
        onShowClick = onNavigateToDetail,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WatchlistContent(
    uiState: WatchlistUiState,
    isOnline: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onShowClick: (ShowId) -> Unit,
) {
    val tabs = listOf(R.string.watchlist_upcoming, R.string.watchlist_subscriptions)
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = pagerState.currentPage) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                    text = { Text(stringResource(title)) },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (uiState.updateFailed) {
            UpdateFailedLabel(
                isOnline = isOnline,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
            )
        }

        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                if (page == 0) {
                    ShowList(uiState.upcoming, R.string.watchlist_no_upcoming, uiState, onRetry) { show ->
                        UpcomingCard(show, onClick = { onShowClick(show.id) })
                    }
                } else {
                    ShowList(uiState.subscriptions, R.string.watchlist_no_subscriptions, uiState, onRetry) { show ->
                        ShowCard(show, onClick = { onShowClick(show.id) })
                    }
                }
            }
        }
    }
}

/** [shows], or what there is to say instead. Always a list, because only a list can be pulled down to refresh. */
@Composable
private fun ShowList(
    shows: List<Show>,
    @StringRes emptyText: Int,
    uiState: WatchlistUiState,
    onRetry: () -> Unit,
    card: @Composable (Show) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            shows.isNotEmpty() -> items(shows, key = { it.id.key }) { card(it) }
            uiState.isInitialLoading -> items(LOADING_CARDS) { LoadingCard() }
            uiState.error != null -> item { PekErrorView(uiState.error, onRetry = onRetry) }
            else -> item { PekEmptyView(stringResource(emptyText)) }
        }
    }
}

/** The next episode of a show, with the day and time in front. */
@Composable
private fun UpcomingCard(show: Show, onClick: () -> Unit) {
    val episode = show.nextEpisode

    PekCard(onClick = onClick) {
        Column(modifier = Modifier.width(52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = episode?.date.orEmpty(),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = episode?.time.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = show.title,
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleMedium,
            )
            if (episode != null) {
                Text(
                    text = stringResource(R.string.watchlist_episode, episode.season, episode.number, episode.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Poster(url = show.imageUrl, modifier = Modifier.size(60.dp, 80.dp))
    }
}

private const val LOADING_CARDS = 6

@Preview
@Composable
internal fun WatchlistContentPreview() = PekSeriesTheme {
    val show = Show(
        id = TvMazeId("1"),
        title = "Severance",
        nextEpisode = NextEpisode(
            season = 2,
            number = 8,
            "Sweet Vitriol",
            date = "25-12",
            time = "20:00",
            airTimeMs = 0,
        ),
    )
    Surface {
        WatchlistContent(
            uiState = WatchlistUiState(upcoming = listOf(show), isInitialLoading = false),
            isOnline = true,
            onRefresh = {},
            onRetry = {},
            onShowClick = {},
        )
    }
}
