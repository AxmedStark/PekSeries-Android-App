package az.pekstudios.pekseries.core.work

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.ZoneId

class EpisodeTextTest {

    private val baku = ZoneId.of("Asia/Baku")

    @Test
    fun `the airing time is shown on the clock of the phone`() {
        assertThat(episodeText("S67 E237 - Fri 25 Dec", airTime = "2026-12-25T07:00:00+00:00", zone = baku))
            .isEqualTo("S67 E237 - Fri 25 Dec - 11:00")
    }

    /** TVMaze does not know it for about half of the streaming episodes. */
    @Test
    fun `there is no time if the push has none`() {
        assertThat(episodeText("S1 E1 - The Boy Who Lived", airTime = null, zone = baku))
            .isEqualTo("S1 E1 - The Boy Who Lived")
    }

    @Test
    fun `a time that cannot be read does not stop the notification`() {
        assertThat(episodeText("S1 E1 - Pilot", airTime = "soon", zone = baku)).isEqualTo("S1 E1 - Pilot")
    }
}
