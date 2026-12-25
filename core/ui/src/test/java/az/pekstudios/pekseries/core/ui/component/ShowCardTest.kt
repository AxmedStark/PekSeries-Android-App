package az.pekstudios.pekseries.core.ui.component

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What a screen reader says and does with the card. How it looks is in [ComponentPicturesTest]. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShowCardTest {

    @get:Rule
    val compose = createComposeRule()

    private val card get() = compose.onNode(hasClickAction())

    @Test
    fun `the card is one item that also says the show is subscribed`() {
        compose.setContent {
            ShowCard("Severance", "Premiere: 18-02-2022", "Rating: 8.4", null, isSubscribed = true, onClick = {})
        }

        card.assertTextEquals("Severance", "Premiere: 18-02-2022", "Rating: 8.4")
        card.assertContentDescriptionEquals("Subscribed")
    }

    @Test
    fun `a missing text takes no place`() {
        compose.setContent {
            ShowCard("Severance", line = null, note = "", posterUrl = null, isSubscribed = false, onClick = {})
        }

        card.assertTextEquals("Severance")
    }

    @Test
    fun `a tap opens the show`() {
        var taps = 0
        compose.setContent {
            ShowCard("Severance", null, null, null, isSubscribed = false, onClick = { taps++ })
        }

        card.performClick()

        assertThat(taps).isEqualTo(1)
    }
}
