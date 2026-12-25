package az.pekstudios.pekseries.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The buttons without a text, found the way a screen reader finds them.
 * Native graphics, because without them every text is almost 0 wide.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class HomeHeadersTest {

    @get:Rule
    val compose = createComposeRule()

    private val opened = mutableListOf<String>()

    @Test
    fun `the photo opens the profile and the bell the notifications`() {
        compose.setContent { Greeting("Alex") }

        compose.onNodeWithContentDescription("Profile").performClick()
        compose.onNodeWithContentDescription("Notifications").performClick()

        assertThat(opened).containsExactly("profile", "notifications").inOrder()
    }

    @Test
    fun `a very long name leaves room for the bell`() {
        compose.setContent { Greeting("Alexandria".repeat(10)) }

        compose.onNodeWithContentDescription("Notifications", useUnmergedTree = true).assertWidthIsEqualTo(24.dp)
    }

    @Test
    fun `the icon next to the results opens the filters`() {
        compose.setContent { Results(updateFailed = false) }

        compose.onNodeWithContentDescription("Filters").performClick()

        assertThat(opened).containsExactly("filters")
    }

    @Test
    fun `a saved list says why it is not new`() {
        compose.setContent { Results(updateFailed = true) }

        compose.onNodeWithText("No internet").assertIsDisplayed()
    }

    @Composable
    private fun Greeting(name: String) = HomeHeader(
        name = name,
        photoUrl = null,
        onProfileClick = { opened += "profile" },
        onNotificationsClick = { opened += "notifications" },
    )

    @Composable
    private fun Results(updateFailed: Boolean) = ResultsHeader(
        updateFailed = updateFailed,
        isOnline = false,
        isFiltered = false,
        onFiltersClick = { opened += "filters" },
    )
}
