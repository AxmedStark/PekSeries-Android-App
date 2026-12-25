package az.pekstudios.pekseries.core.ui.component

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.TvMazeId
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

    private var taps = 0
    private val card get() = compose.onNode(hasClickAction())

    private val show = Show(id = TvMazeId("1"), title = "Severance")

    @Test
    fun `the card is one item that also says the show is subscribed`() {
        show(show.copy(premiereDate = "18-02-2022", rating = 8.4, isSubscribed = true))

        card.assertTextEquals("Severance", "Premiere: 18-02-2022", "Rating: ★ 8.4")
        card.assertContentDescriptionEquals("Subscribed")
    }

    @Test
    fun `what is not known takes no place`() {
        show(show)

        card.assertTextEquals("Severance")
    }

    @Test
    @Config(qualifiers = "ru")
    fun `a rating has one digit after a point in every language`() {
        show(show.copy(rating = 8.46))

        card.assertTextEquals("Severance", "Rating: ★ 8.5")
    }

    @Test
    fun `a tap opens the show`() {
        show(show)

        card.performClick()

        assertThat(taps).isEqualTo(1)
    }

    private fun show(show: Show) = compose.setContent { ShowCard(show, onClick = { taps++ }) }
}
