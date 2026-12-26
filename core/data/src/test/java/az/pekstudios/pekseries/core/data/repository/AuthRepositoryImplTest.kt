package az.pekstudios.pekseries.core.data.repository

import app.cash.turbine.test
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import com.google.android.gms.tasks.Tasks
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserInfo
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Base64

/** Android has the JSON reader for the Google token, so the tests need an emulated one. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AuthRepositoryImplTest {

    private val google = mockk<UserInfo> {
        every { providerId } returns "google.com"
        every { uid } returns "google-1"
    }
    private val user = mockk<FirebaseUser> {
        every { uid } returns "user-1"
        every { providerData } returns listOf(google)
    }
    private val auth = mockk<FirebaseAuth> { every { currentUser } returns user }
    private val repository = AuthRepositoryImpl(auth)

    @Test
    fun `the signed-in user is confirmed with their Google account`() = runTest {
        every { user.reauthenticate(any()) } returns Tasks.forResult(null)

        assertThat(repository.confirmAccount(tokenOf("google-1"))).isEqualTo(PekResult.Success(Unit))

        // Signing in instead would let any other account in.
        verify(exactly = 0) { auth.signInWithCredential(any()) }
    }

    /** Firebase would create an account for them before it notices that it is not this user. */
    @Test
    fun `another Google account is refused without asking Firebase`() = runTest {
        every { user.reauthenticate(any()) } returns Tasks.forResult(null)

        assertThat(repository.confirmAccount(tokenOf("google-2")))
            .isEqualTo(PekResult.Failure(DataError.Auth.DifferentAccount))

        verify(exactly = 0) { user.reauthenticate(any()) }
    }

    @Test
    fun `a Google account does not confirm a user who has none`() = runTest {
        every { user.reauthenticate(any()) } returns Tasks.forResult(null)
        every { user.providerData } returns emptyList()

        assertThat(repository.confirmAccount(tokenOf("google-1")))
            .isEqualTo(PekResult.Failure(DataError.Auth.DifferentAccount))

        verify(exactly = 0) { user.reauthenticate(any()) }
    }

    @Test
    fun `an account that only Firebase recognises as another one does not confirm the user`() = runTest {
        val mismatch = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true) {
            every { errorCode } returns "ERROR_USER_MISMATCH"
        }
        every { user.reauthenticate(any()) } returns Tasks.forException(mismatch)

        assertThat(
            repository.confirmAccount(tokenOf("google-1")),
        ).isEqualTo(PekResult.Failure(DataError.Auth.DifferentAccount))
    }

    @Test
    fun `the account of the signed-in user is deleted`() = runTest {
        every { user.delete() } returns Tasks.forResult(null)

        assertThat(repository.deleteAccount()).isEqualTo(PekResult.Success(Unit))

        verify(exactly = 1) { user.delete() }
    }

    @Test
    fun `an account that Firebase refuses to delete is a failure`() = runTest {
        val refused = mockk<FirebaseAuthRecentLoginRequiredException>(relaxed = true)
        every { user.delete() } returns Tasks.forException(refused)

        assertThat(repository.deleteAccount()).isEqualTo(PekResult.Failure(DataError.Auth.RequiresRecentLogin))
    }

    /** Reporting success would tell the user that their account is gone. */
    @Test
    fun `nothing is confirmed or deleted without a signed-in user`() = runTest {
        every { auth.currentUser } returns null

        assertThat(
            repository.confirmAccount(tokenOf("google-1")),
        ).isEqualTo(PekResult.Failure(DataError.Unauthenticated))
        assertThat(repository.deleteAccount()).isEqualTo(PekResult.Failure(DataError.Unauthenticated))
    }

    @Test
    fun `the user id follows the account`() = runTest {
        val listener = slot<FirebaseAuth.AuthStateListener>()
        every { auth.addAuthStateListener(capture(listener)) } answers { listener.captured.onAuthStateChanged(auth) }
        justRun { auth.removeAuthStateListener(any()) }

        repository.userId.test {
            assertThat(awaitItem()).isEqualTo("user-1")
            assertThat(repository.userIdNow()).isEqualTo("user-1")

            every { auth.currentUser } returns null
            listener.captured.onAuthStateChanged(auth)

            assertThat(awaitItem()).isNull()
            assertThat(repository.userIdNow()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** A Google token is three parts with dots between them; the middle one says whose it is. */
    private fun tokenOf(googleId: String): String {
        val claims = """{"iss":"https://accounts.google.com","sub":"$googleId"}"""
        return "header.${Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toByteArray())}.signature"
    }
}
