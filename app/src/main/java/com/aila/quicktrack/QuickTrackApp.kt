package com.aila.quicktrack

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aila.quicktrack.data.TrackCsvCodec
import com.aila.quicktrack.data.TrackCsvFileManager
import com.aila.quicktrack.data.TrackStorage
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackRecord
import com.aila.quicktrack.ui.screens.HomeScreen
import com.aila.quicktrack.ui.screens.MenuScreen
import com.aila.quicktrack.ui.screens.PlaceholderScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val scope = rememberCoroutineScope()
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

    fun performExport() {
        val snapshot = tracks
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                TrackCsvFileManager.exportToDownloads(context.applicationContext, snapshot)
            }
            result.onSuccess { fileName ->
                Toast.makeText(
                    context,
                    context.getString(R.string.export_success, fileName),
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { error ->
                Toast.makeText(
                    context,
                    context.getString(R.string.export_failed, error.localizedMessage ?: "未知错误"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val legacyWritePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            performExport()
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.export_failed, "未授予存储写入权限"),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                TrackCsvFileManager.importFromUri(context.applicationContext, uri)
            }
            result.onSuccess { imported ->
                val recordCount = imported.sumOf { it.records.size }
                updateTracks { current -> TrackCsvCodec.mergeTracks(current, imported) }
                Toast.makeText(
                    context,
                    context.getString(R.string.import_success, imported.size, recordCount),
                    Toast.LENGTH_LONG
                ).show()
                navController.popBackStack(Routes.HOME, inclusive = false)
            }.onFailure { error ->
                Toast.makeText(
                    context,
                    context.getString(R.string.import_failed, error.localizedMessage ?: "格式无效"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun triggerExport() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                legacyWritePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                return
            }
        }
        performExport()
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                targetOffset = { it / 6 }
            ) + fadeOut(
                animationSpec = tween(durationMillis = 300),
                targetAlpha = 0.88f
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffset = { it / 6 }
            ) + fadeIn(
                animationSpec = tween(durationMillis = 280),
                initialAlpha = 0.88f
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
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

        composable(Routes.MENU) {
            MenuScreen(
                onCloseClick = { navController.popBackStack() },
                onSettingClick = { navController.navigate(Routes.SETTING) },
                onExportClick = { triggerExport() },
                onImportClick = { importCsvLauncher.launch(arrayOf("*/*")) },
                onInfoClick = { navController.navigate(Routes.INFO) }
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
