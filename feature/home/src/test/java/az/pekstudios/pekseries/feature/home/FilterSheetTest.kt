package az.pekstudios.pekseries.feature.home

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class FilterSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private var filters by mutableStateOf(HomeFilters(type = ShowType.Miniseries))

    @Test
    fun `a chosen genre is added to the other filters`() {
        show()

        compose.onNodeWithText("Genre").performClick()
        compose.onNodeWithText("Comedy").performClick()

        assertThat(filters).isEqualTo(HomeFilters(Genre.Comedy, ShowType.Miniseries))
        compose.onAllNodesWithText("Genre").assertCountEquals(0)
    }

    @Test
    fun `the first option takes the filter away`() {
        show()

        compose.onNodeWithText("Miniseries").performClick()
        compose.onAllNodesWithText("Type").onLast().performClick()

        assertThat(filters).isEqualTo(HomeFilters())
    }

    private fun show() = compose.setContent {
        Surface { FilterSheetContent(filters, onFiltersChange = { filters = it }, onApply = {}) }
    }
}
