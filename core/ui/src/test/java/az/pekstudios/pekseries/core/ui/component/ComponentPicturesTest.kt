package az.pekstudios.pekseries.core.ui.component

import android.graphics.drawable.ColorDrawable
import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws the preview of every shared part and compares it with the picture saved in `src/test/pictures`.
 *
 * Not for parts that never stop moving, such as [PekLoadingView]: the test waits for them forever.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ComponentPicturesTest {

    @Before
    fun `load a blue square instead of images from the internet`() {
        val blueSquare = Interceptor { chain ->
            SuccessResult(ColorDrawable(0xFF3F51B5.toInt()), chain.request, DataSource.MEMORY)
        }
        Coil.setImageLoader(
            ImageLoader.Builder(ApplicationProvider.getApplicationContext())
                .components { add(blueSquare) }
                .build(),
        )
    }

    @After
    fun `forget the blue square`() = Coil.reset()

    @Test
    fun `show card`() = compare("show-card") { ShowCardPreview() }

    @Test
    fun poster() = compare("poster") { PosterPreview() }

    @Test
    fun `user photo`() = compare("user-photo") { UserPhotoPreview() }

    @Test
    fun `icon tile`() = compare("icon-tile") { IconTilePreview() }

    @Test
    fun buttons() = compare("buttons") { ButtonsPreview() }

    @Test
    fun error() = compare("error") { PekErrorViewPreview() }

    @Test
    fun empty() = compare("empty") { PekEmptyViewPreview() }

    @Test
    fun `update failed`() = compare("update-failed") { UpdateFailedLabelPreview() }

    @Test
    fun `notification block`() = compare("notification-block") { NotificationBlockCardPreview() }

    private fun compare(name: String, content: @Composable () -> Unit) =
        captureRoboImage("src/test/pictures/$name.png") { content() }
}
