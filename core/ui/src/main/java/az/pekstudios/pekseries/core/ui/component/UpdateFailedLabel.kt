package az.pekstudios.pekseries.core.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import az.pekstudios.pekseries.core.ui.R

/** Says why the list on screen is a saved one. */
@Composable
fun UpdateFailedLabel(isOnline: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(if (isOnline) R.string.update_failed else R.string.no_internet),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}

@Preview
@Composable
internal fun UpdateFailedLabelPreview() = PreviewScreen {
    UpdateFailedLabel(isOnline = false)
    UpdateFailedLabel(isOnline = true)
}
