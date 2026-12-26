package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.data.DifferentAccountException
import az.pekstudios.pekseries.core.data.NotSignedInException
import az.pekstudios.pekseries.core.data.runCatchingData
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(private val auth: FirebaseAuth) : AuthRepository {

    override val userId: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override fun userIdNow(): String? = auth.currentUser?.uid

    override val isSignedIn: Flow<Boolean> = userId.map { it != null }.distinctUntilChanged()

    override fun isSignedInNow(): Boolean = auth.currentUser != null

    override suspend fun signInWithGoogle(idToken: String): PekResult<Unit> = runCatchingData("signInWithGoogle") {
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun confirmAccount(idToken: String): PekResult<Unit> = runCatchingData("confirmAccount") {
        val user = currentUserOrThrow()

        // Firebase notices another account too, but creates a user for it before it does.
        val ownGoogleId = user.providerData.find { it.providerId == GoogleAuthProvider.PROVIDER_ID }?.uid
        if (googleIdOf(idToken) != ownGoogleId) throw DifferentAccountException()

        user.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    override suspend fun deleteAccount(): PekResult<Unit> = runCatchingData("deleteAccount") {
        currentUserOrThrow().delete().await()
    }

    /** The token is three parts with dots between them; the middle one says whose it is. */
    private fun googleIdOf(idToken: String): String {
        val claims = Base64.getUrlDecoder().decode(idToken.split('.')[1])
        return JSONObject(String(claims)).getString("sub")
    }

    private fun currentUserOrThrow(): FirebaseUser = auth.currentUser ?: throw NotSignedInException()
}
