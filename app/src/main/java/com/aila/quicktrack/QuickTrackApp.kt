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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aila.quicktrack.data.AnimationSpeedConfig
import com.aila.quicktrack.data.AppPreferencesStorage
import com.aila.quicktrack.data.TrackCsvCodec
import com.aila.quicktrack.data.TrackCsvFileManager
import com.aila.quicktrack.data.TrackStorage
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackRecord
import com.aila.quicktrack.ui.i18n.LocalAppStrings
import com.aila.quicktrack.ui.i18n.stringsFor
import com.aila.quicktrack.ui.screens.AboutScreen
import com.aila.quicktrack.ui.screens.HomeScreen
import com.aila.quicktrack.ui.screens.MenuScreen
import com.aila.quicktrack.ui.screens.SettingsScreen
import com.aila.quicktrack.ui.theme.QuickTrackTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private object Routes {
    const val HOME = "home"
    const val MENU = "menu"
    const val SETTING = "setting"
    const val ABOUT = "about"
}

@Composable
fun QuickTrackApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val storage = remember(context) { TrackStorage(context.applicationContext) }
    val prefsStorage = remember(context) { AppPreferencesStorage(context.applicationContext) }

    var tracks by remember { mutableStateOf(storage.loadTracks()) }
    var undoneRecordsByTrack by remember { mutableStateOf<Map<String, List<TrackRecord>>>(emptyMap()) }
    var preferences by remember { mutableStateOf(prefsStorage.load()) }
    var today by remember { mutableStateOf(LocalDate.now()) }

    val strings = remember(preferences.language) { stringsFor(preferences.language) }
    val animSpeed = preferences.animationSpeed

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
        val activeStrings = strings
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                TrackCsvFileManager.exportToDownloads(context.applicationContext, snapshot)
            }
            result.onSuccess { fileName ->
                Toast.makeText(
                    context,
                    activeStrings.exportSuccess(fileName),
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { error ->
                Toast.makeText(
                    context,
                    activeStrings.exportFailed(error.localizedMessage ?: activeStrings.unknownError),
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
                strings.exportFailed(strings.storagePermissionDenied),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val activeStrings = strings
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                TrackCsvFileManager.importFromUri(context.applicationContext, uri)
            }
            result.onSuccess { imported ->
                val recordCount = imported.sumOf { it.records.size }
                updateTracks { current -> TrackCsvCodec.mergeTracks(current, imported) }
                Toast.makeText(
                    context,
                    activeStrings.importSuccess(imported.size, recordCount),
                    Toast.LENGTH_LONG
                ).show()
                navController.popBackStack(Routes.HOME, inclusive = false)
            }.onFailure { error ->
                Toast.makeText(
                    context,
                    activeStrings.importFailed(
                        error.localizedMessage ?: activeStrings.invalidCsvFormat
                    ),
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

    QuickTrackTheme(
        themeMode = preferences.themeMode,
        appColorScheme = preferences.colorScheme,
        animationSpeed = animSpeed
    ) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            val enterDuration = AnimationSpeedConfig.scaledDuration(300, animSpeed)
            val popDuration = AnimationSpeedConfig.scaledDuration(280, animSpeed)

            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(
                            durationMillis = enterDuration,
                            easing = FastOutSlowInEasing
                        )
                    )
                },
                exitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Left,
                        animationSpec = tween(
                            durationMillis = enterDuration,
                            easing = FastOutSlowInEasing
                        ),
                        targetOffset = { it / 6 }
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = enterDuration),
                        targetAlpha = 0.88f
                    )
                },
                popEnterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(
                            durationMillis = popDuration,
                            easing = FastOutSlowInEasing
                        ),
                        initialOffset = { it / 6 }
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = popDuration),
                        initialAlpha = 0.88f
                    )
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Right,
                        animationSpec = tween(
                            durationMillis = popDuration,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        tracks = tracks,
                        today = today,
                        undoneRecordTrackIds = undoneRecordsByTrack
                            .filterValues { it.isNotEmpty() }
                            .keys,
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
                            undoneRecordsByTrack = undoneRecordsByTrack - trackId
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
                            val target = tracks.firstOrNull { it.id == trackId }
                            val removed = target?.records?.lastOrNull() ?: return@HomeScreen
                            val prevStack = undoneRecordsByTrack[trackId].orEmpty()
                            undoneRecordsByTrack = undoneRecordsByTrack + (trackId to (prevStack + removed))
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
                        onRedoUndoneResponse = { trackId ->
                            val stack = undoneRecordsByTrack[trackId].orEmpty()
                            val toRestore = stack.lastOrNull() ?: return@HomeScreen
                            val remaining = stack.dropLast(1)
                            undoneRecordsByTrack = if (remaining.isEmpty()) {
                                undoneRecordsByTrack - trackId
                            } else {
                                undoneRecordsByTrack + (trackId to remaining)
                            }
                            updateTracks { list ->
                                list.map { item ->
                                    if (item.id == trackId) {
                                        val restored = (item.records + toRestore).sortedWith(
                                            compareBy<TrackRecord> { it.epochDay }
                                                .thenBy { it.timestampMillis }
                                        )
                                        item.copy(records = restored)
                                    } else {
                                        item
                                    }
                                }
                            }
                        },
                        onDeleteTrack = { trackId ->
                            updateTracks { list -> list.filterNot { it.id == trackId } }
                        },
                        onRestoreTrack = { track, originalIndex ->
                            updateTracks { list ->
                                if (list.any { it.id == track.id }) {
                                    list
                                } else {
                                    val mutable = list.toMutableList()
                                    mutable.add(originalIndex.coerceIn(0, mutable.size), track)
                                    mutable.toList()
                                }
                            }
                        },
                        onMenuClick = { navController.navigate(Routes.MENU) }
                    )
                }

                composable(Routes.MENU) {
                    MenuScreen(
                        onCloseClick = { navController.popBackStack() },
                        onSettingClick = { navController.navigate(Routes.SETTING) },
                        onExportClick = { triggerExport() },
                        onImportClick = {
                            Toast.makeText(
                                context,
                                strings.importPickerHint,
                                Toast.LENGTH_LONG
                            ).show()
                            importCsvLauncher.launch(arrayOf("*/*"))
                        },
                        onAboutClick = { navController.navigate(Routes.ABOUT) }
                    )
                }

                composable(Routes.SETTING) {
                    SettingsScreen(
                        themeMode = preferences.themeMode,
                        colorSchemePreset = preferences.colorScheme,
                        language = preferences.language,
                        animationSpeed = preferences.animationSpeed,
                        onThemeModeChange = { mode ->
                            preferences = preferences.copy(themeMode = mode)
                            prefsStorage.saveThemeMode(mode)
                        },
                        onColorSchemeChange = { scheme ->
                            preferences = preferences.copy(colorScheme = scheme)
                            prefsStorage.saveColorScheme(scheme)
                        },
                        onLanguageChange = { lang ->
                            preferences = preferences.copy(language = lang)
                            prefsStorage.saveLanguage(lang)
                        },
                        onAnimationSpeedChange = { speed ->
                            val snapped = AnimationSpeedConfig.snap(speed)
                            preferences = preferences.copy(animationSpeed = snapped)
                            prefsStorage.saveAnimationSpeed(snapped)
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                }

                composable(Routes.ABOUT) {
                    AboutScreen(
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
