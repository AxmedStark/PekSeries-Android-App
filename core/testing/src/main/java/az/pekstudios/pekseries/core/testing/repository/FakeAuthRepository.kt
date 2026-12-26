package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class FakeAuthRepository : AuthRepository {

    private val user = MutableStateFlow<String?>(null)
    override val userId: Flow<String?> = user
    override val isSignedIn: Flow<Boolean> = user.map { it != null }.distinctUntilChanged()

    override fun userIdNow(): String? = user.value

    override fun isSignedInNow(): Boolean = user.value != null

    fun setSignedIn(value: Boolean) = signInAs(if (value) USER_ID else null)

    fun signInAs(userId: String?) {
        user.value = userId
    }

    var googleResult: PekResult<Unit> = PekResult.Success(Unit)

    val googleCalls = mutableListOf<String>()
    var signOutCallCount = 0

    override suspend fun signInWithGoogle(idToken: String): PekResult<Unit> {
        googleCalls += idToken
        if (googleResult is PekResult.Success) setSignedIn(true)
        return googleResult
    }

    var confirmResult: PekResult<Unit> = PekResult.Success(Unit)
    var deleteResult: PekResult<Unit> = PekResult.Success(Unit)

    val confirmCalls = mutableListOf<String>()
    var deleteCallCount = 0

    override suspend fun signOut() {
        signOutCallCount++
        setSignedIn(false)
    }

    override suspend fun confirmAccount(idToken: String): PekResult<Unit> {
        confirmCalls += idToken
        return confirmResult
    }

    override suspend fun deleteAccount(): PekResult<Unit> {
        deleteCallCount++
        if (deleteResult is PekResult.Success) setSignedIn(false)
        return deleteResult
    }

    companion object {
        const val USER_ID = "user-1"
    }
}
