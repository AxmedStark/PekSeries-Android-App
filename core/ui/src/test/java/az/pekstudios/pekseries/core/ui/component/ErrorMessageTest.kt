package az.pekstudios.pekseries.core.ui.component

import az.pekstudios.pekseries.core.domain.DataError
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class ErrorMessageTest {

    /** Google is the only way in, so advice about an email or a password leads nowhere. */
    @Test
    fun `sign-in errors do not talk about an email or a password`() {
        listOf(
            DataError.Auth.InvalidCredentials,
            DataError.Auth.UserDisabled,
            DataError.Auth.RequiresRecentLogin,
            DataError.Auth.TooManyAttempts,
            DataError.Auth.GoogleUnavailable,
        ).forEach { error ->
            assertWithMessage("$error").that(error.toUserMessage()).doesNotContainMatch("(?i)email|password")
        }
    }
}
