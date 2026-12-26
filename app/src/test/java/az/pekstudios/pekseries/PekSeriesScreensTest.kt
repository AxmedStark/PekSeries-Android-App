package az.pekstudios.pekseries

import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class PekSeriesScreensTest {

    private val navController = NavHostController(ApplicationProvider.getApplicationContext()).apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = MainRoute) {
            pekSeriesScreens(this@apply, onLogout = {}, onDeleteAccount = {})
        }
    }
    private val firstScreen = navController.currentBackStackEntry

    private val openShow: ShowId? get() = navController.currentBackStackEntry?.openShowId()

    @Test
    fun `a TMDB show opens with its TMDB id`() {
        navController.openShow(TmdbId("1396"))

        assertThat(openShow).isEqualTo(TmdbId("1396"))
    }

    @Test
    fun `a TVMaze show opens with its TVMaze id`() {
        navController.openShow(TvMazeId("169"))

        assertThat(openShow).isEqualTo(TvMazeId("169"))
    }

    @Test
    fun `back from a show opened from another show goes to the first one`() {
        navController.openShow(TmdbId("1"))
        navController.openShow(TmdbId("2"))

        navController.popBackStack()

        assertThat(openShow).isEqualTo(TmdbId("1"))
    }

    @Test
    fun `a second link replaces the show of the first one`() {
        navController.openShowFromLink(TvMazeId("1"))
        navController.openShowFromLink(TvMazeId("2"))

        assertThat(openShow).isEqualTo(TvMazeId("2"))
        navController.popBackStack()
        assertThat(navController.currentBackStackEntry).isEqualTo(firstScreen)
    }

    /** Any app can send a link, so its id can be any text. */
    @Test
    fun `an id with special characters opens a show instead of crashing`() {
        val id = TvMazeId("1/2?a=b#c%20d {e}")

        navController.openShowFromLink(id)

        assertThat(openShow).isEqualTo(id)
    }
}
