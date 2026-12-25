package az.pekstudios.pekseries.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.ui.R

/** The main action of a screen. [isQuiet] makes it grey, for undoing what the blue one did. */
@Composable
fun PekButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isQuiet: Boolean = false,
) {
    val colors = if (isQuiet) {
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.primary,
        )
    } else {
        ButtonDefaults.buttonColors()
    }

    Button(onClick = onClick, modifier = modifier.heightIn(min = ButtonHeight), enabled = enabled, colors = colors) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

/** An action next to the main one, such as trying again or signing out. */
@Composable
fun PekOutlinedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ButtonHeight),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    ) {
        icon?.let { Icon(it, contentDescription = null, modifier = Modifier.padding(end = 8.dp)) }
        Text(text)
    }
}

/** The arrow that leads out of a screen. */
@Composable
fun PekBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            Icons.AutoMirrored.Default.ArrowBack,
            contentDescription = stringResource(R.string.back),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private val ButtonHeight = 50.dp

@Preview
@Composable
internal fun ButtonsPreview() = PreviewScreen {
    PekBackButton(onClick = {})
    PekButton("Add to Subscriptions", onClick = {}, modifier = Modifier.fillMaxWidth())
    PekButton("Remove from Subscriptions", onClick = {}, modifier = Modifier.fillMaxWidth(), isQuiet = true)
    PekButton("No internet", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
    PekOutlinedButton(
        text = "Log Out",
        onClick = {},
        modifier = Modifier.fillMaxWidth(),
        icon = Icons.AutoMirrored.Default.ExitToApp,
    )
    PekOutlinedButton("Retry", onClick = {})
}
