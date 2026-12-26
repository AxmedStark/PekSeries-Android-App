package az.pekstudios.pekseries.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.ui.component.PekButton
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme
import kotlinx.coroutines.launch
import java.time.Year

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSheet(filters: HomeFilters, onFiltersChange: (HomeFilters) -> Unit, onDismiss: () -> Unit) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val coroutineScope = rememberCoroutineScope()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        FilterSheetContent(
            filters = filters,
            onFiltersChange = onFiltersChange,
            onApply = { coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
        )
    }
}

/** A choice changes the list at once, so [onApply] only has to close the sheet. */
@Composable
internal fun FilterSheetContent(filters: HomeFilters, onFiltersChange: (HomeFilters) -> Unit, onApply: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.home_filters),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        FilterMenu(
            name = stringResource(R.string.home_genre),
            options = Genre.entries,
            selected = filters.genre,
            label = { stringResource(it.label) },
            onSelect = { onFiltersChange(filters.copy(genre = it)) },
        )
        FilterMenu(
            name = stringResource(R.string.home_type),
            options = ShowType.entries,
            selected = filters.type,
            label = { stringResource(it.label) },
            onSelect = { onFiltersChange(filters.copy(type = it)) },
        )
        FilterMenu(
            name = stringResource(R.string.home_year),
            options = YEARS,
            selected = filters.year,
            label = { it.toString() },
            onSelect = { onFiltersChange(filters.copy(year = it)) },
        )
        PekButton(
            text = stringResource(R.string.home_apply),
            onClick = onApply,
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
        )
    }
}

/** The first option is the [name] of the filter. It means any and gives `null`. */
@Composable
private fun <T> FilterMenu(
    name: String,
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T?) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(onClick = { isOpen = true }, modifier = Modifier.fillMaxWidth()) {
            Text(text = selected?.let { label(it) } ?: name, color = MaterialTheme.colorScheme.onSurface)
        }
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            // Almost 40 years would fill the whole screen. The menu scrolls by itself.
            modifier = Modifier.heightIn(max = MENU_ITEM_HEIGHT * MENU_VISIBLE_ITEMS),
        ) {
            (listOf(null) + options).forEach { option ->
                DropdownMenuItem(
                    text = { Text(option?.let { label(it) } ?: name) },
                    onClick = {
                        onSelect(option)
                        isOpen = false
                    },
                )
            }
        }
    }
}

// Outside, so that redrawing the sheet does not build it again.
private val YEARS = yearOptions(Year.now().value)
private const val MENU_VISIBLE_ITEMS = 5
private val MENU_ITEM_HEIGHT = 48.dp

@Preview
@Composable
internal fun FilterSheetContentPreview() = PekSeriesTheme {
    Surface { FilterSheetContent(HomeFilters(genre = Genre.Comedy), onFiltersChange = {}, onApply = {}) }
}
