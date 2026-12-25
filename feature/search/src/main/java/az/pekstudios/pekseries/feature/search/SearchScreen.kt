package az.pekstudios.pekseries.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.material3.TextFieldDefaults.colors
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.ui.component.PekEmptyView
import az.pekstudios.pekseries.core.ui.component.PekErrorView
import az.pekstudios.pekseries.core.ui.component.PekLoadingView
import az.pekstudios.pekseries.core.ui.theme.CardBg
import az.pekstudios.pekseries.core.ui.theme.PekTeal
import az.pekstudios.pekseries.core.ui.theme.PekYellow
import az.pekstudios.pekseries.core.ui.theme.Primary
import az.pekstudios.pekseries.core.ui.theme.TextPrimary
import az.pekstudios.pekseries.core.ui.theme.TextSecondary
import az.pekstudios.pekseries.feature.search.SearchViewModel
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(searchViewModel: SearchViewModel = hiltViewModel(), onNavigateToDetail: (ShowId) -> Unit = {}) {
    val query by searchViewModel.searchQuery.collectAsStateWithLifecycle()
    val uiState by searchViewModel.uiState.collectAsStateWithLifecycle()

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { searchViewModel.onQueryChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .focusRequester(focusRequester),
            shape = RoundedCornerShape(24.dp),
            placeholder = { Text("Find a show...", color = Color.Gray) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        searchViewModel.onQueryChange("")
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = null, tint = Color.Gray)
                    }
                }
            },
            singleLine = true,
            colors = colors(
                focusedIndicatorColor = Primary,
                unfocusedIndicatorColor = Primary.copy(alpha = 0.5f),
                cursorColor = PekYellow,
                unfocusedContainerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
        )

        when (val state = uiState) {
            SearchUiState.Idle -> PekEmptyView("Type at least 3 characters to search.")

            SearchUiState.Loading -> PekLoadingView()

            is SearchUiState.Empty -> PekEmptyView("No shows match \"${state.query}\".")

            is SearchUiState.Error -> PekErrorView(
                error = state.error,
                onRetry = { searchViewModel.onQueryChange(query) },
            )

            is SearchUiState.Success -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
            ) {
                items(state.shows) { show ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardBg)
                            .clickable { onNavigateToDetail(show.id) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = show.getPosterUrl(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(60.dp, 80.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.DarkGray),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                show.title,
                                color = PekYellow,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(show.episode ?: "", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(show.time ?: "", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        if (show.isSubscribed) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = PekTeal,
                                modifier = Modifier
                                    .size(24.dp)
                                    .padding(end = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
