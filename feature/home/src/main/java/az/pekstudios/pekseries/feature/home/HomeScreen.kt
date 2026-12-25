package az.pekstudios.pekseries.feature.home

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.ui.component.PekButton
import az.pekstudios.pekseries.core.ui.component.PekEmptyView
import az.pekstudios.pekseries.core.ui.component.PekErrorView
import az.pekstudios.pekseries.core.ui.component.PekLoadingView
import az.pekstudios.pekseries.core.ui.component.ShowCard
import az.pekstudios.pekseries.core.ui.component.UpdateFailedLabel
import az.pekstudios.pekseries.core.ui.component.UserPhoto
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme
import kotlinx.coroutines.launch
import java.time.Year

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
    val userName = profile.displayName.split(" ").firstOrNull().orEmpty().ifBlank { "User" }
    val photoUrl = profile.photoUrl

    var selectedMainFilter by remember { mutableStateOf(MAIN_FILTERS.first()) }

    // Состояния фильтров
    var genreExpanded by remember { mutableStateOf(false) }
    var selectedGenre by remember { mutableStateOf("Genre") }

    var typeExpanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Type") }

    var yearExpanded by remember { mutableStateOf(false) }
    var selectedYear by remember { mutableStateOf("Year") }

    // Состояния шторки
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBottomSheet by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val isAnyFilterApplied = selectedGenre != "Genre" || selectedType != "Type" || selectedYear != "Year"
    val shown = uiState as? HomeUiState.Success
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    // Ends the "time to full display" that :benchmark and Play Console measure.
    ReportDrawnWhen { uiState !is HomeUiState.Loading }

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                Text(
                    text = stringResource(R.string.home_filters),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(16.dp))
                DropdownFilter(selectedGenre, GENRES, genreExpanded, { genreExpanded = it }) {
                    selectedGenre = it
                    selectedMainFilter = ""
                    viewModel.applyFilters(selectedGenre, selectedType, selectedYear)
                }
                Spacer(modifier = Modifier.height(8.dp))
                DropdownFilter(selectedType, TYPES, typeExpanded, { typeExpanded = it }) {
                    selectedType = it
                    selectedMainFilter = ""
                    viewModel.applyFilters(selectedGenre, selectedType, selectedYear)
                }
                Spacer(modifier = Modifier.height(8.dp))
                DropdownFilter(selectedYear, YEARS, yearExpanded, { yearExpanded = it }) {
                    selectedYear = it
                    selectedMainFilter = ""
                    viewModel.applyFilters(selectedGenre, selectedType, selectedYear)
                }
                Spacer(modifier = Modifier.height(24.dp))
                PekButton(
                    text = "Apply",
                    onClick = {
                        coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { showBottomSheet = false }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState is HomeUiState.Loading || shown?.isRefreshing == true,
        onRefresh = viewModel::retry,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(modifier = Modifier.padding(16.dp)) {
            item {
                HomeHeader(userName, photoUrl, onNavigateToProfile, onNavigateToNotifications)
                Spacer(modifier = Modifier.height(24.dp))
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MAIN_FILTERS) { filter ->
                        FilterChip(
                            selected = selectedMainFilter == filter,
                            onClick = {
                                selectedMainFilter = filter
                                viewModel.loadEpisodes(filterCategory = filter)
                            },
                            label = { Text(filter) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            item {
                ResultsHeader(
                    updateFailed = shown?.updateFailed == true,
                    isOnline = isOnline,
                    isFiltered = isAnyFilterApplied,
                    onFiltersClick = { showBottomSheet = true },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            // Exhaustive on purpose: an `else -> Unit` here previously meant a
            // failed load rendered a blank screen with no way to retry.
            when (val state = uiState) {
                is HomeUiState.Success ->
                    // Keys keep the scroll position when the new list replaces the saved one.
                    items(state.shows, key = { it.id.key }) {
                        ShowCard(
                            title = it.title,
                            line = it.episode,
                            note = it.time,
                            posterUrl = it.getPosterUrl(),
                            isSubscribed = it.isSubscribed,
                            onClick = { onNavigateToDetail(it.id) },
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                HomeUiState.Loading -> item { PekLoadingView() }

                HomeUiState.Empty -> item {
                    PekEmptyView("No shows to show here right now.")
                }

                is HomeUiState.Error -> item {
                    PekErrorView(error = state.error, onRetry = viewModel::retry)
                }
            }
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
            text = "Hello, $name",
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
        Text("Results", color = colors.primary, style = MaterialTheme.typography.titleLarge)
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

@Composable
private fun DropdownFilter(
    selected: String,
    options: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (String) -> Unit,
) {
    Box {
        OutlinedButton(onClick = { onExpandedChange(true) }, modifier = Modifier.fillMaxWidth()) {
            Text(selected, color = MaterialTheme.colorScheme.onSurface)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            // The year list is nearly 40 entries and filled almost the whole
            // screen. Material's menu content already scrolls, so capping the
            // height to about five rows is all that is needed.
            modifier = Modifier.heightIn(max = DROPDOWN_ITEM_HEIGHT * DROPDOWN_MAX_VISIBLE_ITEMS),
        ) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = {
                    onSelect(option)
                    onExpandedChange(false)
                })
            }
        }
    }
}

// Fixed lists, kept outside so that redrawing Home does not build them again.
private val MAIN_FILTERS = HomeCategory.entries.map { it.label }
private val GENRES = listOf(
    "Genre",
    "Action & Adventure",
    "Animation",
    "Comedy",
    "Crime",
    "Documentary",
    "Drama",
    "Family",
    "Sci-Fi & Fantasy",
    "Mystery",
    "Reality",
    "Talk",
    "Western",
)
private val TYPES = listOf("Type", "Scripted", "Miniseries", "Documentary", "Reality", "Talk Show", "News")
private val YEARS = yearOptions(Year.now().value)

internal fun yearOptions(currentYear: Int) = listOf("Year") + (currentYear downTo 1990).map { it.toString() }

private const val DROPDOWN_MAX_VISIBLE_ITEMS = 5
private val DROPDOWN_ITEM_HEIGHT = 48.dp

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
