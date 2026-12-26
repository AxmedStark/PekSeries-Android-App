package az.pekstudios.pekseries

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.feature.detail.DetailScreen
import az.pekstudios.pekseries.feature.notifications.NotificationsScreen
import kotlinx.serialization.Serializable

@Serializable
internal data object MainRoute

@Serializable
internal data object NotificationsRoute

/** Holds the id as text, because the navigation library can only save simple values. */
@Serializable
internal class DetailRoute private constructor(private val showKey: String) {
    constructor(id: ShowId) : this(id.key)

    val showId: ShowId get() = ShowId.fromKey(showKey)
}

/** The screens that open on top of each other. The tabs are inside the main one. */
internal fun NavGraphBuilder.pekSeriesScreens(
    navController: NavController,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    composable<MainRoute> {
        PekSeriesMainContent(
            onLogout = onLogout,
            onDeleteAccount = onDeleteAccount,
            onNavigateToDetail = navController::openShow,
            onNavigateToNotifications = { navController.navigate(NotificationsRoute) },
        )
    }

    composable<NotificationsRoute> {
        NotificationsScreen(
            onBack = { navController.popBackStack() },
        )
    }

    composable<DetailRoute> { backStackEntry ->
        DetailScreen(
            showId = backStackEntry.openShowId(),
            onBackClick = { navController.popBackStack() },
        )
    }
}

internal fun NavController.openShow(id: ShowId) {
    navigate(DetailRoute(id))
}

/** A second link replaces the show on the screen instead of opening on top of it. */
internal fun NavController.openShowFromLink(id: ShowId) {
    navigate(DetailRoute(id)) {
        launchSingleTop = true
    }
}

internal fun NavBackStackEntry.openShowId(): ShowId = toRoute<DetailRoute>().showId
