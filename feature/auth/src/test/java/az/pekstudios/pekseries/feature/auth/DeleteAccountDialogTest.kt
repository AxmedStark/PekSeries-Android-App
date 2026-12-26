package az.pekstudios.pekseries.feature.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.pekseries.core.domain.DataError
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DeleteAccountDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val taps = mutableListOf<String>()

    @Test
    fun `the dialog says what is lost before anything is deleted`() {
        show(DeleteAccountUiState(isOpen = true))

        compose.onNodeWithText("This deletes your account and all your subscriptions. It can't be undone.")
            .assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Delete").performClick()

        assertThat(taps).containsExactly("close", "delete").inOrder()
    }

    @Test
    fun `a failure says why and the deletion can be tried again`() {
        show(DeleteAccountUiState(isOpen = true, error = DataError.Auth.DifferentAccount))

        compose.onNodeWithText("This is not the account you are signed in with.").assertIsDisplayed()
        compose.onNodeWithText("Delete").performClick()

        assertThat(taps).containsExactly("delete")
    }

    @Test
    fun `the dialog cannot be left while the account is being deleted`() {
        show(DeleteAccountUiState(isOpen = true, isDeleting = true))

        compose.onNodeWithText("Cancel").assertIsNotEnabled()
        compose.onNodeWithText("Delete").assertDoesNotExist()
    }

    private fun show(uiState: DeleteAccountUiState) = compose.setContent {
        DeleteAccountDialogContent(uiState, onDelete = { taps += "delete" }, onClose = { taps += "close" })
    }
}
