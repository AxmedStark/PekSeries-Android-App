package az.pekstudios.pekseries.core.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.ui.R

/** Here and not in the screens, so that every screen describes the same problem the same way. */
@get:StringRes
internal val DataError.messageId: Int
    get() = when (this) {
        DataError.Network -> R.string.error_network
        DataError.RateLimited -> R.string.error_rate_limited
        DataError.NotFound -> R.string.error_not_found
        DataError.Unauthenticated -> R.string.error_sign_in_again
        DataError.Server -> R.string.error_server
        is DataError.Unknown -> R.string.error_unknown
        DataError.Auth.InvalidCredentials -> R.string.error_account_not_confirmed
        DataError.Auth.UserDisabled -> R.string.error_account_disabled
        DataError.Auth.DifferentAccount -> R.string.error_different_account
        DataError.Auth.RequiresRecentLogin -> R.string.error_sign_in_again
        DataError.Auth.TooManyAttempts -> R.string.error_too_many_attempts
        DataError.Auth.GoogleUnavailable -> R.string.error_google_unavailable
    }

@Composable
fun DataError.toUserMessage(): String = stringResource(messageId)

@Composable
fun PekLoadingView(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
fun PekErrorView(error: DataError, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = error.toUserMessage(),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )

        if (onRetry != null) {
            PekOutlinedButton(
                text = stringResource(R.string.retry),
                onClick = onRetry,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
fun PekEmptyView(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview
@Composable
internal fun PekLoadingViewPreview() = PreviewScreen { PekLoadingView() }

@Preview
@Composable
internal fun PekErrorViewPreview() = PreviewScreen {
    PekErrorView(DataError.Network, onRetry = {})
    PekErrorView(DataError.NotFound)
}

@Preview
@Composable
internal fun PekEmptyViewPreview() = PreviewScreen { PekEmptyView("No shows to show here right now.") }
