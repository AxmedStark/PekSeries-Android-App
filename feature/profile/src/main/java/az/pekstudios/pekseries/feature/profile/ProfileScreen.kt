package az.pekstudios.pekseries.feature.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.pekstudios.pekseries.core.model.UserProfile
import az.pekstudios.pekseries.core.model.WatchStats
import az.pekstudios.pekseries.core.ui.component.PekOutlinedButton
import az.pekstudios.pekseries.core.ui.component.toUserMessage
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme

@Composable
fun ProfileScreen(onLogout: () -> Unit, onDeleteAccount: () -> Unit, viewModel: ProfileViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Photo picker needs no storage permission and returns a persistable URI.
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.savePhotoUri(it.toString())
        }
    }

    val appVersion = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
                .versionName.orEmpty().split(".").take(3).joinToString(".")
        }.getOrNull()
    } ?: stringResource(R.string.profile_unknown_version)

    val errorMessage = uiState.error?.toUserMessage()
    LaunchedEffect(uiState.error) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    if (uiState.isEditingProfile) {
        EditNameDialog(
            currentName = profile.displayName,
            isSaving = uiState.isSavingProfile,
            onDismiss = viewModel::cancelEditingProfile,
            onConfirm = viewModel::saveDisplayName,
        )
    }

    ProfileContent(
        profile = profile,
        stats = uiState.stats,
        appVersion = appVersion,
        onChangePhoto = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onResetPhoto = { viewModel.savePhotoUri(null) },
        onEditName = viewModel::startEditingProfile,
        onPushChange = viewModel::setPushEnabled,
        onLogout = onLogout,
        onDeleteAccount = onDeleteAccount,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
internal fun ProfileContent(
    profile: UserProfile,
    stats: WatchStats,
    appVersion: String,
    onChangePhoto: () -> Unit,
    onResetPhoto: () -> Unit,
    onEditName: () -> Unit,
    onPushChange: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AccountButtons(
                onLogout = onLogout,
                onDeleteAccount = onDeleteAccount,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 4.dp),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TitleRow(appVersion)
            ProfileHeader(
                profile = profile,
                onChangePhoto = onChangePhoto,
                onResetPhoto = onResetPhoto,
                onEditName = onEditName,
                modifier = Modifier.padding(vertical = 24.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(stats.seriesCount, stringResource(R.string.profile_series), modifier = Modifier.weight(1f))
                StatCard(stats.episodeCount, stringResource(R.string.profile_episodes), modifier = Modifier.weight(1f))
                StatCard(stats.totalHours, stringResource(R.string.profile_hours), modifier = Modifier.weight(1f))
            }
            Text(
                text = stringResource(R.string.profile_preferences),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.Start).padding(top = 24.dp, bottom = 12.dp),
            )
            PreferenceItem(
                title = stringResource(R.string.profile_push),
                subtitle = stringResource(R.string.profile_push_about),
                icon = Icons.Filled.Notifications,
                checked = profile.pushEnabled,
                onCheckedChange = onPushChange,
            )
        }
    }
}

@Composable
private fun TitleRow(appVersion: String) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.profile_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.Center),
        )
        Text(
            text = stringResource(R.string.profile_version, appVersion),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun AccountButtons(onLogout: () -> Unit, onDeleteAccount: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        PekOutlinedButton(
            text = stringResource(R.string.profile_log_out),
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.AutoMirrored.Filled.ExitToApp,
        )
        TextButton(
            onClick = onDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Text(stringResource(R.string.profile_delete_account))
        }
    }
}

@Preview
@Composable
internal fun ProfileContentPreview() = PekSeriesTheme {
    ProfileContent(
        profile = UserProfile(displayName = "Jane Doe", email = "jane@example.com", hasCustomPhoto = true),
        stats = WatchStats(seriesCount = 12, episodeCount = 340, totalMinutes = 15_000),
        appVersion = "1.0.0",
        onChangePhoto = {},
        onResetPhoto = {},
        onEditName = {},
        onPushChange = {},
        onLogout = {},
        onDeleteAccount = {},
    )
}
