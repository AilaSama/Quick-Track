package com.aila.quicktrack

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aila.quicktrack.data.TrackStorage
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackRecord
import com.aila.quicktrack.ui.screens.HomeScreen
import com.aila.quicktrack.ui.screens.MenuScreen
import com.aila.quicktrack.ui.screens.PlaceholderScreen
import java.time.LocalDate

private object Routes {
    const val HOME = "home"
    const val MENU = "menu"
    const val SETTING = "setting"
    const val INFO = "info"
}

@Composable
fun QuickTrackApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val storage = remember(context) { TrackStorage(context.applicationContext) }

    var tracks by remember { mutableStateOf(storage.loadTracks()) }
    var today by remember { mutableStateOf(LocalDate.now()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                today = LocalDate.now()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun updateTracks(transform: (List<TrackItem>) -> List<TrackItem>) {
        val updated = transform(tracks)
        tracks = updated
        storage.saveTracks(updated)
    }

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                tracks = tracks,
                today = today,
                onCreateTrack = { name, colorKey ->
                    updateTracks { list ->
                        list + TrackItem(name = name, colorKey = colorKey)
                    }
                },
                onUpdateTrack = { trackId, name, colorKey ->
                    updateTracks { list ->
                        list.map { item ->
                            if (item.id == trackId) {
                                item.copy(name = name, colorKey = colorKey)
                            } else {
                                item
                            }
                        }
                    }
                },
                onRespondTrack = { trackId ->
                    val currentDay = LocalDate.now()
                    today = currentDay
                    val newRecord = TrackRecord(
                        epochDay = currentDay.toEpochDay(),
                        timestampMillis = System.currentTimeMillis()
                    )
                    updateTracks { list ->
                        list.map { item ->
                            if (item.id == trackId) {
                                item.copy(records = item.records + newRecord)
                            } else {
                                item
                            }
                        }
                    }
                },
                onUndoLastResponse = { trackId ->
                    updateTracks { list ->
                        list.map { item ->
                            if (item.id == trackId && item.records.isNotEmpty()) {
                                item.copy(records = item.records.dropLast(1))
                            } else {
                                item
                            }
                        }
                    }
                },
                onDeleteTrack = { trackId ->
                    updateTracks { list -> list.filterNot { it.id == trackId } }
                },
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
