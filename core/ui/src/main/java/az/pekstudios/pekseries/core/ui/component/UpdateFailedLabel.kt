package az.pekstudios.pekseries.core.ui.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import az.pekstudios.pekseries.core.ui.theme.TextSecondary

/** Says why the list on screen is a saved one. */
@Composable
fun UpdateFailedLabel(isOnline: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = if (isOnline) "Couldn't update" else "No internet",
        color = TextSecondary,
        fontSize = 14.sp,
        modifier = modifier,
    )
}

@Preview
@Composable
internal fun UpdateFailedLabelPreview() = PreviewScreen {
    UpdateFailedLabel(isOnline = false)
    UpdateFailedLabel(isOnline = true)
}
