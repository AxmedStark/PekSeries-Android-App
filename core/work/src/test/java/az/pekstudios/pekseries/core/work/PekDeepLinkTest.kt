package az.pekstudios.pekseries.core.work

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PekDeepLinkTest {

    /**
     * The Cloud Function sends the bare TVMaze id, and the detail screen reads a
     * bare id as a TMDB one, so without the prefix a push opens another show.
     */
    @Test
    fun `a bare id from a push is marked as a TVMaze id`() {
        assertThat(PekDeepLink.detailId("42")).isEqualTo("tvmaze_42")
    }

    @Test
    fun `an id that already carries the prefix is left alone`() {
        assertThat(PekDeepLink.detailId("tvmaze_42")).isEqualTo("tvmaze_42")
    }
}
