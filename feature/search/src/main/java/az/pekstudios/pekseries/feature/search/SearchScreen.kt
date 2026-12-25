package az.pekstudios.pekseries.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.ui.component.PekEmptyView
import az.pekstudios.pekseries.core.ui.component.PekErrorView
import az.pekstudios.pekseries.core.ui.component.PekLoadingView
import az.pekstudios.pekseries.core.ui.component.ShowCard
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme

@Composable
fun SearchScreen(searchViewModel: SearchViewModel = hiltViewModel(), onNavigateToDetail: (ShowId) -> Unit = {}) {
    val query by searchViewModel.searchQuery.collectAsStateWithLifecycle()
    val uiState by searchViewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        SearchField(query, onQueryChange = searchViewModel::onQueryChange, modifier = Modifier.padding(16.dp))

        when (val state = uiState) {
            SearchUiState.Idle -> PekEmptyView("Type at least 3 characters to search.")

            SearchUiState.Loading -> PekLoadingView()

            is SearchUiState.Empty -> PekEmptyView("No shows match \"${state.query}\".")

            is SearchUiState.Error -> PekErrorView(error = state.error, onRetry = searchViewModel::retry)

            is SearchUiState.Success -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.shows) { show ->
                    ShowCard(
                        title = show.title,
                        line = show.episode,
                        note = show.time,
                        posterUrl = show.getPosterUrl(),
                        isSubscribed = show.isSubscribed,
                        onClick = { onNavigateToDetail(show.id) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        shape = RoundedCornerShape(24.dp),
        placeholder = { Text("Find a show...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = {
                    onQueryChange("")
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.search_clear))
                }
            }
        },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            cursorColor = MaterialTheme.colorScheme.secondary,
        ),
    )
}

@Preview
@Composable
internal fun SearchFieldPreview() = PekSeriesTheme {
    Surface {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchField(query = "", onQueryChange = {})
            SearchField(query = "Severance", onQueryChange = {})
        }
    }
}
