package az.pekstudios.pekseries.feature.profile

import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun EditNameDialog(
    currentName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    // Cut, because the name of the Google account can be longer than what may be typed here.
    var name by remember(currentName) { mutableStateOf(currentName.take(MAX_DISPLAY_NAME_LENGTH)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Display name") },
        text = { NameField(name, onNameChange = { name = it }) },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = !isSaving) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(16.dp)) else Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/** Takes the first [MAX_DISPLAY_NAME_LENGTH] letters of what is typed or pasted. */
@Composable
internal fun NameField(name: String, onNameChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = { onNameChange(it.take(MAX_DISPLAY_NAME_LENGTH)) },
        singleLine = true,
        supportingText = {
            Text("${name.length}/$MAX_DISPLAY_NAME_LENGTH · leave empty to use your account name")
        },
    )
}
