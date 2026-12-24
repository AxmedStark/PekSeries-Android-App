package az.pekstudios.pekseries.core.work

import az.pekstudios.pekseries.core.model.TvMazeId
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PekDeepLinkTest {

    /** The Cloud Function sends the bare id. Read as a TMDB id, it would open another show. */
    @Test
    fun `a bare id from a push is a TVMaze id`() {
        assertThat(PekDeepLink.showId("42")).isEqualTo(TvMazeId("42"))
    }

    @Test
    fun `an id that already says it is from TVMaze is not marked twice`() {
        assertThat(PekDeepLink.showId("tvmaze_42")).isEqualTo(TvMazeId("42"))
    }

    /** Notifications that are already on the phone hold this link. */
    @Test
    fun `a link carries the bare id`() {
        assertThat(PekDeepLink.showUri(TvMazeId("42"))).isEqualTo("pekseries://show/42")
    }
}
