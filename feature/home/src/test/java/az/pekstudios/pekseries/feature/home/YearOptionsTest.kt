package az.pekstudios.pekseries.feature.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class YearOptionsTest {

    @Test
    fun `years start with the current one and go back to 1990`() {
        val options = yearOptions(currentYear = 2027)

        assertThat(options.take(3)).containsExactly("Year", "2027", "2026").inOrder()
        assertThat(options.last()).isEqualTo("1990")
    }
}
