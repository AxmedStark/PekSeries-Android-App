package az.pekstudios.pekseries.feature.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.ui.component.PekErrorView
import az.pekstudios.pekseries.core.ui.component.UpdateFailedLabel
import az.pekstudios.pekseries.core.ui.theme.DarkBg
import az.pekstudios.pekseries.core.ui.theme.Primary
import coil.compose.AsyncImage
import java.util.Locale
import kotlin.collections.first
import kotlin.collections.isNotEmpty

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailScreen(showId: ShowId, onBackClick: () -> Unit, viewModel: DetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val episodes = uiState.episodes
    val isLoading = uiState.isLoading
    val showDetails = uiState.details

    var selectedEpisode by remember { mutableStateOf<Episode?>(null) }
    var showFullScreenPoster by remember { mutableStateOf(false) }

    LaunchedEffect(episodes) {
        if (episodes.isNotEmpty() && selectedEpisode == null) {
            selectedEpisode = episodes.first()
        }
    }

    LaunchedEffect(showId) {
        viewModel.loadEpisodes(showId)
    }

    var isEpisodesExpanded by remember { mutableStateOf(false) }
    var visibleEpisodesCount by remember { mutableStateOf(10) }
    val visibleEpisodes = episodes.take(visibleEpisodesCount)
    val loadError = uiState.error.takeIf { showDetails == null }

    Box(modifier = Modifier.fillMaxSize().background(DarkBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 32.dp)) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.offset(x = (-12).dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                            }
                            // Being offline is said even if nothing had to be updated: it turns the button off.
                            if (showDetails != null && (uiState.updateFailed || !isOnline)) {
                                Spacer(modifier = Modifier.weight(1f))
                                UpdateFailedLabel(isOnline = isOnline)
                            }
                        }

                        if (showDetails != null) {
                            Text(
                                text = showDetails!!.title,
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 16.dp),
                            )
                        }

                        if (loadError != null) {
                            PekErrorView(error = loadError, onRetry = viewModel::retry)
                        } else {
                            SubscribeButton(uiState, isOnline, onClick = viewModel::toggleSubscription)
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        if (showDetails != null) {
                            val cleanSummary = remember(showDetails) {
                                showDetails.overview?.replace(Regex("<.*?>"), "") ?: "No description available."
                            }
                            val rating =
                                showDetails!!.rating?.let { String.format(Locale.US, "%.1f", it) + " ⭐" } ?: "No rating"
                            val genres = showDetails!!.genres.joinToString(", ")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = genres,
                                    color = Primary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = rating,
                                    color = Color.Yellow,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = cleanSummary,
                                    color = Color.LightGray,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 16.dp),
                                )

                                AsyncImage(
                                    model = showDetails!!.posterUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .width(110.dp)
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showFullScreenPoster = true },
                                    contentScale = ContentScale.Crop,
                                )
                            }
                        } else if (isLoading) {
                            LinearProgressIndicator(color = Primary, modifier = Modifier.fillMaxWidth())
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                if (loadError != null) return@LazyColumn

                stickyHeader {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkBg)
                            .clickable {
                                isEpisodesExpanded = !isEpisodesExpanded
                                if (!isEpisodesExpanded) visibleEpisodesCount = 10
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Episodes (${episodes.size})",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Icon(
                            imageVector = if (isEpisodesExpanded) {
                                Icons.Filled.KeyboardArrowUp
                            } else {
                                Icons.Filled.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }
                }

                if (isEpisodesExpanded) {
                    if (episodes.isEmpty() && !isLoading) {
                        item {
                            Text(
                                if (uiState.updateFailed) "Episodes couldn't be loaded" else "No episodes found",
                                color = Color.Gray,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        items(visibleEpisodes) { episode ->
                            val isSelected = (selectedEpisode == episode)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) Primary.copy(alpha = 0.2f) else Color.Transparent)
                                    .clickable { selectedEpisode = episode }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "S${episode.season.toString().padStart(2, '0')}" +
                                            "E${episode.number.toString().padStart(2, '0')} • ${episode.name}",
                                        color = if (isSelected) Primary else Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(text = episode.airdate ?: "TBA", color = Color.Gray, fontSize = 12.sp)
                            }
                        }

                        if (visibleEpisodesCount < episodes.size) {
                            item {
                                TextButton(
                                    onClick = { visibleEpisodesCount += 10 },
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                ) {
                                    Text(
                                        "Show more (${episodes.size - visibleEpisodesCount})",
                                        color = Primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showFullScreenPoster && showDetails != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                AsyncImage(
                    model = showDetails!!.posterUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )

                IconButton(
                    onClick = { showFullScreenPoster = false },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 32.dp, start = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}

/** Subscribing needs the server, so the button is off without internet. */
@Composable
private fun SubscribeButton(uiState: DetailUiState, isOnline: Boolean, onClick: () -> Unit) {
    val isSubscribed = uiState.isSubscribed

    if (uiState.canSubscribe) {
        Button(
            onClick = onClick,
            enabled = isOnline,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSubscribed) Color.DarkGray else Primary,
                contentColor = if (isSubscribed) Primary else DarkBg,
                disabledContainerColor = Color.DarkGray.copy(alpha = 0.5f),
                disabledContentColor = Color.Gray,
            ),
            modifier = Modifier.fillMaxWidth().height(SUBSCRIBE_BUTTON_HEIGHT),
        ) {
            Text(
                text = if (isSubscribed) "Remove from Subscriptions" else "Add to Subscriptions",
                fontWeight = FontWeight.Bold,
            )
        }
    } else if (uiState.cannotSubscribe) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.DarkGray.copy(alpha = 0.5f)),
        ) {
            Text(
                text = "Tracking and subscriptions are unavailable for this show.",
                color = Color.LightGray,
                modifier = Modifier.padding(16.dp),
                fontSize = 13.sp,
            )
        }
    } else {
        // Keeps the place of the button, so the text below does not jump when it appears.
        Spacer(modifier = Modifier.height(SUBSCRIBE_BUTTON_HEIGHT))
    }
}

private val SUBSCRIBE_BUTTON_HEIGHT = 50.dp
