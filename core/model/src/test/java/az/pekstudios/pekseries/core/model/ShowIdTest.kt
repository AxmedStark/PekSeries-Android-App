package az.pekstudios.pekseries.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ShowIdTest {

    /** Android saves and restores the open screen with this text, so it must not change. */
    @Test
    fun `only a TVMaze id is marked in its key`() {
        assertThat(TmdbId("42").key).isEqualTo("42")
        assertThat(TvMazeId("42").key).isEqualTo("tvmaze_42")
    }

    @Test
    fun `an id is the same after it was passed on as a key`() {
        assertThat(ShowId.fromKey(TmdbId("42").key)).isEqualTo(TmdbId("42"))
        assertThat(ShowId.fromKey(TvMazeId("42").key)).isEqualTo(TvMazeId("42"))
    }

    /** They belong to two different shows. */
    @Test
    fun `the same number from TMDB and TVMaze is not the same id`() {
        assertThat(TmdbId("42") as ShowId).isNotEqualTo(TvMazeId("42"))
    }
}
