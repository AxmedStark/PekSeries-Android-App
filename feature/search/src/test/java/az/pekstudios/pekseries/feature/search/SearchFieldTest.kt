package az.pekstudios.pekseries.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SearchFieldTest {

    @get:Rule
    val compose = createComposeRule()

    private var query by mutableStateOf("")

    @Test
    fun `the clear button empties the field and keeps it ready for typing`() {
        query = "dark"
        compose.setContent { SearchField(query, onQueryChange = { query = it }) }

        compose.onNodeWithContentDescription("Clear search").performClick()

        assertThat(query).isEmpty()
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `an empty field has no clear button`() {
        compose.setContent { SearchField(query, onQueryChange = { query = it }) }

        compose.onNodeWithContentDescription("Clear search").assertDoesNotExist()
    }
}
