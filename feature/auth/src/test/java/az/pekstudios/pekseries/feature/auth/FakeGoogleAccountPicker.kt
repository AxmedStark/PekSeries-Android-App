package az.pekstudios.pekseries.feature.auth

import android.content.Context
import az.pekstudios.pekseries.core.domain.PekResult
import kotlinx.coroutines.CompletableDeferred

internal class FakeGoogleAccountPicker : GoogleAccountPicker {
    var result: PekResult<String?> = PekResult.Success(null)
    var closed: CompletableDeferred<Unit>? = null
    var pickCount = 0
    var forgetCount = 0

    override suspend fun pickIdToken(activityContext: Context): PekResult<String?> {
        pickCount++
        closed?.await()
        return result
    }

    override suspend fun forgetAccount() {
        forgetCount++
    }
}
