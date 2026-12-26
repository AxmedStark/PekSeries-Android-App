package az.pekstudios.pekseries.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.ui.component.toUserMessage
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme

@Composable
fun DeleteAccountDialog(viewModel: DeleteAccountViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (uiState.isOpen) {
        DeleteAccountDialogContent(
            uiState = uiState,
            onDelete = { viewModel.deleteAccount(context) },
            onClose = viewModel::close,
        )
    }
}

@Composable
internal fun DeleteAccountDialogContent(uiState: DeleteAccountUiState, onDelete: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.delete_account_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.delete_account_about))
                uiState.error?.let { Text(it.toUserMessage(), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDelete,
                enabled = !uiState.isDeleting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                if (uiState.isDeleting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                } else {
                    Text(stringResource(R.string.delete_account_delete))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !uiState.isDeleting) {
                Text(stringResource(R.string.delete_account_cancel))
            }
        },
    )
}

@Preview
@Composable
internal fun DeleteAccountDialogPreview() = PekSeriesTheme {
    DeleteAccountDialogContent(
        DeleteAccountUiState(isOpen = true, error = DataError.Auth.DifferentAccount),
        onDelete = {},
        onClose = {},
    )
}
