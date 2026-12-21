package com.aila.quicktrack

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aila.quicktrack.ui.screens.HomeScreen
import com.aila.quicktrack.ui.screens.MenuScreen
import com.aila.quicktrack.ui.screens.PlaceholderScreen

private object Routes {
    const val HOME = "home"
    const val MENU = "menu"
    const val SETTING = "setting"
    const val INFO = "info"
}

@Composable
fun QuickTrackApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onMenuClick = { navController.navigate(Routes.MENU) }
            )
        }

        composable(
            route = Routes.MENU,
            enterTransition = {
                fadeIn(animationSpec = tween(200)) +
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Up,
                        animationSpec = tween(240),
                        initialOffset = { it / 12 }
                    )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(180))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(200))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(180)) +
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Down,
                        animationSpec = tween(220),
                        targetOffset = { it / 12 }
                    )
            }
        ) {
            MenuScreen(
                onCloseClick = { navController.popBackStack() },
                onSettingClick = {
                    navController.navigate(Routes.SETTING) {
                        popUpTo(Routes.HOME)
                    }
                },
                onInfoClick = {
                    navController.navigate(Routes.INFO) {
                        popUpTo(Routes.HOME)
                    }
                }
            )
        }

        composable(Routes.SETTING) {
            PlaceholderScreen(
                title = stringResource(R.string.menu_setting),
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Routes.INFO) {
            PlaceholderScreen(
                title = stringResource(R.string.menu_info),
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
