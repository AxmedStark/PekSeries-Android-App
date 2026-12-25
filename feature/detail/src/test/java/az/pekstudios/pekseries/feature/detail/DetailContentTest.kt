package az.pekstudios.pekseries.feature.detail

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.testing.repository.TestData
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class DetailContentTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var subscribeClicks = 0

    private val loaded = DetailUiState(details = TestData.details(), isLoading = false, canSubscribe = true)

    @Test
    fun `a tap on the open poster does not press the button behind it`() {
        show(loaded)
        val button = compose.onNodeWithText(ADD).fetchSemanticsNode().boundsInRoot.center

        compose.onNodeWithContentDescription("Poster").performClick()
        compose.onRoot().performTouchInput { click(button) }

        assertThat(subscribeClicks).isEqualTo(0)
    }

    @Test
    fun `going back closes the poster and stays on the show`() {
        show(loaded)
        compose.onNodeWithContentDescription("Poster").performClick()
        compose.waitForIdle()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        assertThat(compose.activity.isFinishing).isFalse()
        compose.onNodeWithText(ADD).assertIsDisplayed()
    }

    @Test
    fun `a subscription that could not be changed says why`() {
        show(loaded.copy(error = DataError.Server))

        compose.onNodeWithText("The service is having trouble. Try again shortly.").assertIsDisplayed()
        compose.onNodeWithText(ADD).assertIsDisplayed()
    }

    @Test
    fun `every button has a name for screen readers`() {
        show(loaded)
        compose.onAllNodes(namelessButton).assertCountEquals(0)

        compose.onNodeWithContentDescription("Poster").performClick()
        compose.onAllNodes(namelessButton).assertCountEquals(0)
    }

    @Test
    fun `the button is off without internet`() {
        show(loaded, isOnline = false)

        compose.onNodeWithText(ADD).assertIsNotEnabled()
        compose.onNodeWithText("No internet").assertIsDisplayed()
    }

    @Test
    fun `episodes are shown ten at a time`() {
        show(loaded.copy(episodes = List(12) { TestData.episode(id = "${it + 1}") }))

        compose.onNodeWithText("Episodes (12)").performClick()
        val list = compose.onNode(hasScrollAction())
        list.performScrollToNode(hasText("Show more (2)"))
        compose.onNodeWithText("S01E11 • Episode 11").assertDoesNotExist()

        compose.onNodeWithText("Show more (2)").performClick()
        list.performScrollToNode(hasText("S01E12 • Episode 12"))
        compose.onNodeWithText("Show more (2)").assertDoesNotExist()
    }

    private fun show(state: DetailUiState, isOnline: Boolean = true) = compose.setContent {
        DetailContent(
            uiState = state,
            isOnline = isOnline,
            onBackClick = {},
            onRetry = {},
            onSubscribeClick = { subscribeClicks++ },
        )
    }

    private companion object {
        const val ADD = "Add to Subscriptions"

        val namelessButton = hasClickAction() and
            SemanticsMatcher.keyNotDefined(SemanticsProperties.Text) and
            SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)
    }
}
