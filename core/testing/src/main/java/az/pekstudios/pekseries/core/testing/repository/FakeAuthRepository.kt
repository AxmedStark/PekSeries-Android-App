package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository : AuthRepository {

    private val signedIn = MutableStateFlow(false)
    override val isSignedIn: Flow<Boolean> = signedIn

    override fun isSignedInNow(): Boolean = signedIn.value

    fun setSignedIn(value: Boolean) {
        signedIn.value = value
    }

    var googleResult: PekResult<Unit> = PekResult.Success(Unit)

    val googleCalls = mutableListOf<String>()
    var signOutCallCount = 0

    override suspend fun signInWithGoogle(idToken: String): PekResult<Unit> {
        googleCalls += idToken
        if (googleResult is PekResult.Success) signedIn.value = true
        return googleResult
    }

    var confirmResult: PekResult<Unit> = PekResult.Success(Unit)
    var deleteResult: PekResult<Unit> = PekResult.Success(Unit)

    val confirmCalls = mutableListOf<String>()
    var deleteCallCount = 0

    override suspend fun signOut() {
        signOutCallCount++
        signedIn.value = false
    }

    override suspend fun confirmAccount(idToken: String): PekResult<Unit> {
        confirmCalls += idToken
        return confirmResult
    }

    override suspend fun deleteAccount(): PekResult<Unit> {
        deleteCallCount++
        if (deleteResult is PekResult.Success) signedIn.value = false
        return deleteResult
    }
}
