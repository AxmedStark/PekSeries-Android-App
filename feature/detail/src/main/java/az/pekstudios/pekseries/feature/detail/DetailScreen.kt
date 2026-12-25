package az.pekstudios.pekseries.feature.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.ShowDetails
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.ui.component.PekBackButton
import az.pekstudios.pekseries.core.ui.component.PekErrorView
import az.pekstudios.pekseries.core.ui.component.UpdateFailedLabel
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme
import coil.compose.AsyncImage

@Composable
fun DetailScreen(showId: ShowId, onBackClick: () -> Unit, viewModel: DetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    LaunchedEffect(showId) {
        viewModel.loadEpisodes(showId)
    }

    DetailContent(
        uiState = uiState,
        isOnline = isOnline,
        onBackClick = onBackClick,
        onRetry = viewModel::retry,
        onSubscribeClick = viewModel::toggleSubscription,
    )
}

@Composable
internal fun DetailContent(
    uiState: DetailUiState,
    isOnline: Boolean,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onSubscribeClick: () -> Unit,
) {
    val listState = rememberLazyListState()
    val episodeList = remember { EpisodeListState() }
    var isPosterOpen by rememberSaveable { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize()) {
        // Instead of the list, not over it: what lies behind the poster could still be tapped.
        if (isPosterOpen) {
            FullScreenPoster(url = uiState.details?.posterUrl, onClose = { isPosterOpen = false })
            return@Surface
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                    TopRow(uiState, isOnline, onBackClick)
                    ShowInfo(uiState, isOnline, onRetry, onSubscribeClick, onPosterClick = { isPosterOpen = true })
                }
            }
            if (uiState.details != null || uiState.error == null) {
                episodes(uiState, episodeList)
            }
        }
    }
}

@Composable
private fun TopRow(uiState: DetailUiState, isOnline: Boolean, onBackClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PekBackButton(onClick = onBackClick, modifier = Modifier.offset(x = (-12).dp))
        // Being offline is said even if nothing had to be updated: it turns the button off.
        if (uiState.details != null && (uiState.updateFailed || !isOnline)) {
            Spacer(modifier = Modifier.weight(1f))
            UpdateFailedLabel(isOnline = isOnline)
        }
    }
}

/** Everything above the episodes. */
@Composable
private fun ShowInfo(
    uiState: DetailUiState,
    isOnline: Boolean,
    onRetry: () -> Unit,
    onSubscribeClick: () -> Unit,
    onPosterClick: () -> Unit,
) {
    val details = uiState.details
    val error = uiState.error

    if (details != null) {
        Text(
            text = details.title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    } else if (error != null) {
        PekErrorView(error = error, onRetry = onRetry)
        return
    }

    SubscribeButton(uiState, isOnline, onClick = onSubscribeClick)
    if (details != null) {
        ShowFacts(details, onPosterClick, modifier = Modifier.padding(top = 24.dp))
    } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 24.dp))
    }
}

@Composable
private fun FullScreenPoster(url: String?, onClose: () -> Unit) {
    BackHandler(onBack = onClose)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim)) {
        AsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        PekBackButton(onClick = onClose, modifier = Modifier.statusBarsPadding().padding(start = 4.dp))
    }
}

@Preview
@Composable
internal fun DetailContentPreview() = PekSeriesTheme {
    DetailContent(
        uiState = DetailUiState(
            details = ShowDetails(
                id = TmdbId("1"),
                title = "Severance",
                overview = "Office workers have their memories divided between work and home.",
                rating = 8.4,
                genres = listOf("Drama", "Mystery"),
            ),
            episodes = listOf(Episode(id = "1", name = "Good News About Hell", season = 1, number = 1)),
            isLoading = false,
            canSubscribe = true,
        ),
        isOnline = true,
        onBackClick = {},
        onRetry = {},
        onSubscribeClick = {},
    )
}
