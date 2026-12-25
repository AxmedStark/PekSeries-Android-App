package az.pekstudios.pekseries.feature.detail

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** How much of the episode list is open, and which episode is marked in it. */
@Stable
internal class EpisodeListState {
    var isExpanded by mutableStateOf(false)
        private set
    var visibleCount by mutableIntStateOf(PAGE_SIZE)
        private set
    var selectedId by mutableStateOf<String?>(null)

    fun toggle() {
        isExpanded = !isExpanded
        if (!isExpanded) visibleCount = PAGE_SIZE
    }

    fun showMore() {
        visibleCount += PAGE_SIZE
    }

    private companion object {
        const val PAGE_SIZE = 10
    }
}
