package az.pekstudios.pekseries

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.feature.auth.DeleteAccountDialog
import az.pekstudios.pekseries.feature.auth.DeleteAccountViewModel
import az.pekstudios.pekseries.feature.auth.LoginScreen
import az.pekstudios.pekseries.feature.auth.LoginViewModel
import az.pekstudios.pekseries.feature.home.HomeScreen
import az.pekstudios.pekseries.feature.profile.ProfileScreen
import az.pekstudios.pekseries.feature.search.SearchScreen
import az.pekstudios.pekseries.feature.watchlist.WatchListScreen
import kotlinx.coroutines.flow.StateFlow

@Composable
fun PekSeriesApp(pendingShowId: StateFlow<ShowId?>, onShowIdHandled: () -> Unit) {
    val loginViewModel: LoginViewModel = hiltViewModel()
    val deleteAccountViewModel: DeleteAccountViewModel = hiltViewModel()
    val isLoggedIn by loginViewModel.isUserLoggedIn.collectAsStateWithLifecycle()
    val showId by pendingShowId.collectAsStateWithLifecycle()

    if (isLoggedIn) {
        val navController = rememberNavController()

        // Held rather than dropped while signed out: a push tapped on the login
        // screen still lands on the right show once the user gets in.
        LaunchedEffect(showId) {
            showId?.let { id ->
                navController.openShowFromLink(id)
                onShowIdHandled()
            }
        }

        NavHost(navController = navController, startDestination = MainRoute) {
            pekSeriesScreens(
                navController,
                onLogout = loginViewModel::logout,
                onDeleteAccount = deleteAccountViewModel::open,
            )
        }
    } else {
        LoginScreen(loginViewModel = loginViewModel)
    }

    DeleteAccountDialog(deleteAccountViewModel)
}

/** Index of the Profile entry in the bottom navigation bar. */
private const val PROFILE_TAB_INDEX = 3

@Composable
fun PekSeriesMainContent(
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onNavigateToDetail: (ShowId) -> Unit,
    onNavigateToNotifications: () -> Unit,
) {
    var selectedScreen by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = selectedScreen != 0) {
        selectedScreen = 0
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                val items = listOf(
                    R.string.tab_home to Icons.Filled.Home,
                    R.string.tab_search to Icons.Filled.Search,
                    R.string.tab_watchlist to Icons.Filled.CalendarMonth,
                    R.string.tab_profile to Icons.Filled.Person,
                )
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        icon = { Icon(item.second, contentDescription = stringResource(item.first)) },
                        label = { Text(stringResource(item.first)) },
                        selected = selectedScreen == index,
                        onClick = { selectedScreen = index },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.background,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // Or a screen with its own Scaffold would leave place for the status bar again.
                .consumeWindowInsets(padding),
        ) {
            when (selectedScreen) {
                0 -> HomeScreen(
                    onNavigateToDetail = onNavigateToDetail,
                    onNavigateToNotifications = onNavigateToNotifications,
                    // The avatar already had a click handler, but nothing was
                    // passed in, so it silently did nothing.
                    onNavigateToProfile = { selectedScreen = PROFILE_TAB_INDEX },
                )

                1 -> SearchScreen(
                    onNavigateToDetail = onNavigateToDetail,
                )

                2 -> WatchListScreen(
                    onNavigateToDetail = onNavigateToDetail,
                )

                3 -> ProfileScreen(onLogout = onLogout, onDeleteAccount = onDeleteAccount)
            }
        }
    }
}
