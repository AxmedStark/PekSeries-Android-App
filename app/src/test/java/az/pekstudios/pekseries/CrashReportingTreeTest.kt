package az.pekstudios.pekseries

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CrashReportingTreeTest {

    private val notes = mutableListOf<String>()
    private val reported = mutableListOf<Throwable>()
    private val tree = CrashReportingTree(addNote = notes::add, report = reported::add)

    @Test
    fun `an error with an exception is reported`() {
        val failure = IllegalStateException("broken")

        tree.e(failure, "Loading failed")

        assertThat(reported).containsExactly(failure)
        assertThat(notes).containsExactly("Loading failed")
    }

    @Test
    fun `a warning is only a note for the next crash`() {
        tree.w(IllegalStateException("offline"), "Search failed")

        assertThat(reported).isEmpty()
        assertThat(notes).containsExactly("Search failed")
    }

    @Test
    fun `an error without an exception is only a note`() {
        tree.e("Something is off")

        assertThat(reported).isEmpty()
        assertThat(notes).containsExactly("Something is off")
    }

    // Exception messages can hold user data, such as an email address.
    @Test
    fun `a note leaves out the stack trace and the exception message`() {
        tree.w(IllegalStateException("user@example.com"), "Sign-in failed")

        assertThat(notes.single()).doesNotContain("user@example.com")
    }

    @Test
    fun `info and debug messages are ignored`() {
        tree.i("Topics reconciled")
        tree.d("token")

        assertThat(notes).isEmpty()
        assertThat(reported).isEmpty()
    }
}
