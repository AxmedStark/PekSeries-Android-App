package az.pekstudios.pekseries.feature.profile

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.model.UserProfile
import az.pekstudios.pekseries.core.model.WatchStats
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val pushChanges = mutableListOf<Boolean>()
    private val taps = mutableListOf<String>()

    @Test
    fun `a long name leaves place for the edit button`() {
        show(UserProfile(displayName = "Wilhelmina Montgomery-Worthington"))

        compose.onNodeWithContentDescription("Edit name").assertWidthIsAtLeast(40.dp)
    }

    @Test
    fun `a tap anywhere on the setting changes it`() {
        show(UserProfile(pushEnabled = true))

        compose.onNodeWithText("Push Notifications").performClick()

        assertThat(pushChanges).containsExactly(false)
    }

    @Test
    fun `screen readers read the setting and its state together`() {
        show(UserProfile(pushEnabled = true))

        compose.onNode(isToggleable()).assertTextContains("Push Notifications").assertIsOn()
    }

    @Test
    fun `the account can be left or deleted`() {
        show(UserProfile())

        compose.onNodeWithText("Log Out").performClick()
        compose.onNodeWithText("Delete account").performClick()

        assertThat(taps).containsExactly("log out", "delete account").inOrder()
    }

    /**
     * The name of a Google account can be longer than what the field takes.
     * Without the dialog around it, because Robolectric never stops laying out a text field in a dialog.
     */
    @Test
    fun `a name that is too long can be shortened`() {
        val long = "x".repeat(MAX_DISPLAY_NAME_LENGTH + 5)
        var name by mutableStateOf(long)
        show { NameField(name, onNameChange = { name = it }) }

        compose.onNode(hasSetTextAction()).performTextReplacement(long.dropLast(1))

        assertThat(name).isEqualTo("x".repeat(MAX_DISPLAY_NAME_LENGTH))
    }

    private fun show(profile: UserProfile) = show {
        ProfileContent(
            profile = profile,
            stats = WatchStats.EMPTY,
            appVersion = "1.0.0",
            onChangePhoto = {},
            onResetPhoto = {},
            onEditName = {},
            onPushChange = { pushChanges += it },
            onLogout = { taps += "log out" },
            onDeleteAccount = { taps += "delete account" },
        )
    }

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        PekSeriesTheme { Surface { content() } }
    }
}
