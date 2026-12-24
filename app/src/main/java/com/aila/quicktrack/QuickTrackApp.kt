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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.aila.quicktrack.data.AppUpdateState
import com.aila.quicktrack.data.GitHubReleaseUpdate
import com.aila.quicktrack.data.GitHubUpdater
import com.aila.quicktrack.data.MinTimeUnit
import com.aila.quicktrack.data.TrackCsvCodec
import com.aila.quicktrack.data.TrackCsvFileManager
import com.aila.quicktrack.data.TrackStorage
import com.aila.quicktrack.data.TrackWorkspaceData
import com.aila.quicktrack.data.UpdateChannel
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackList
import com.aila.quicktrack.model.TrackRecord
import com.aila.quicktrack.ui.i18n.LocalAppStrings
import com.aila.quicktrack.ui.i18n.stringsFor
import com.aila.quicktrack.ui.screens.AboutScreen
import com.aila.quicktrack.ui.screens.HomeScreen
import com.aila.quicktrack.ui.screens.MenuScreen
import com.aila.quicktrack.ui.screens.SettingsScreen
import com.aila.quicktrack.ui.theme.QuickTrackTheme
import com.aila.quicktrack.ui.theme.TimelineDisplayConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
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

    var workspace by remember { mutableStateOf(storage.loadWorkspace()) }
    var undoneRecordsByTrack by remember { mutableStateOf<Map<String, List<TrackRecord>>>(emptyMap()) }
    var preferences by remember { mutableStateOf(prefsStorage.load()) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var updateState by remember { mutableStateOf<AppUpdateState>(AppUpdateState.Idle) }
    var pendingUpdatePrompt by remember { mutableStateOf<GitHubReleaseUpdate?>(null) }

    val currentVersionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.1.0-stable" }
    }

    val strings = remember(preferences.language) { stringsFor(preferences.language) }
    val animSpeed = preferences.animationSpeed

    fun checkUpdates(
        channel: UpdateChannel = preferences.updateChannel,
        manual: Boolean = false
    ) {
        if (updateState is AppUpdateState.Downloading || updateState is AppUpdateState.Checking) {
            return
        }
        val activeStrings = strings
        if (manual) {
            Toast.makeText(context, activeStrings.updateCheckingToast, Toast.LENGTH_SHORT).show()
        }
        updateState = AppUpdateState.Checking
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                GitHubUpdater.checkForUpdate(
                    currentVersionName = currentVersionName,
                    selectedChannel = channel
                )
            }
            result.onSuccess { found ->
                if (found != null) {
                    updateState = AppUpdateState.Available(found)
                    if (manual) {
                        pendingUpdatePrompt = found
                    }
                } else {
                    updateState = AppUpdateState.Idle
                    if (manual) {
                        Toast.makeText(
                            context,
                            activeStrings.updateAlreadyLatestToast,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }.onFailure { error ->
                updateState = AppUpdateState.Idle
                if (manual) {
                    Toast.makeText(
                        context,
                        activeStrings.updateCheckFailedToast(
                            error.localizedMessage ?: activeStrings.unknownError
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun startUpdateDownload(release: GitHubReleaseUpdate) {
        val activeStrings = strings
        updateState = AppUpdateState.Downloading(release, 0)
        scope.launch {
            val downloadResult = withContext(Dispatchers.IO) {
                GitHubUpdater.downloadApk(
                    context = context.applicationContext,
                    release = release,
                    onProgress = { percent ->
                        scope.launch(Dispatchers.Main) {
                            updateState = AppUpdateState.Downloading(release, percent)
                        }
                    }
                )
            }
            downloadResult.onSuccess { apkFile ->
                updateState = AppUpdateState.Downloaded(release, apkFile.absolutePath)
                val launched = GitHubUpdater.launchApkInstaller(context, apkFile)
                if (!launched) {
                    Toast.makeText(
                        context,
                        activeStrings.updateInstallPermissionPrompt,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }.onFailure { error ->
                updateState = AppUpdateState.Available(release)
                Toast.makeText(
                    context,
                    activeStrings.updateDownloadFailed(
                        error.localizedMessage ?: activeStrings.unknownError
                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun reopenInstaller(release: GitHubReleaseUpdate, apkFilePath: String) {
        val activeStrings = strings
        val apkFile = File(apkFilePath)
        if (!apkFile.exists()) {
            startUpdateDownload(release)
            return
        }
        val launched = GitHubUpdater.launchApkInstaller(context, apkFile)
        if (!launched) {
            Toast.makeText(
                context,
                activeStrings.updateInstallPermissionPrompt,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Automatically check for updates on launch when enabled
    LaunchedEffect(preferences.autoCheckUpdates, preferences.updateChannel) {
        if (preferences.autoCheckUpdates) {
            checkUpdates(preferences.updateChannel, manual = false)
        } else if (updateState !is AppUpdateState.Downloading &&
            updateState !is AppUpdateState.Downloaded
        ) {
            updateState = AppUpdateState.Idle
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                today = LocalDate.now()
                nowMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(preferences.minTimeUnit) {
        val tickIntervalMs = when (preferences.minTimeUnit) {
            MinTimeUnit.SECOND -> 1_000L
            MinTimeUnit.MINUTE -> 15_000L
            MinTimeUnit.HOUR -> 60_000L
            else -> null
        }
        nowMillis = System.currentTimeMillis()
        if (tickIntervalMs != null) {
            while (true) {
                delay(tickIntervalMs)
                nowMillis = System.currentTimeMillis()
                today = LocalDate.now()
            }
        }
    }

    fun updateWorkspace(transform: (TrackWorkspaceData) -> TrackWorkspaceData) {
        val updated = transform(workspace)
        workspace = updated
        storage.saveWorkspace(updated)
    }

    fun updateTracks(transform: (List<TrackItem>) -> List<TrackItem>) {
        updateWorkspace { current -> current.copy(tracks = transform(current.tracks)) }
    }

    val navController = rememberNavController()

    fun performExport() {
        val snapshot = workspace.tracks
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
        animationSpeed = animSpeed,
        timelineConfig = TimelineDisplayConfig(
            minTimeUnit = preferences.minTimeUnit,
            timeFormatMode = preferences.timeFormatMode,
            barDensity = preferences.barDensity,
            language = preferences.language
        )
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
                        tracks = workspace.tracks,
                        customLists = workspace.customLists,
                        today = today,
                        nowMillis = nowMillis,
                        undoneRecordTrackIds = undoneRecordsByTrack
                            .filterValues { it.isNotEmpty() }
                            .keys,
                        onCreateTrack = { name, colorKey, listId, favorite ->
                            updateTracks { list ->
                                list + TrackItem(
                                    name = name,
                                    colorKey = colorKey,
                                    listId = listId,
                                    isFavorite = favorite
                                )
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
                            val currentNow = System.currentTimeMillis()
                            today = currentDay
                            nowMillis = currentNow
                            val newRecord = TrackRecord(
                                epochDay = currentDay.toEpochDay(),
                                timestampMillis = currentNow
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
                        onToggleFavorite = { trackId ->
                            updateTracks { list ->
                                list.map { item ->
                                    if (item.id == trackId) {
                                        item.copy(isFavorite = !item.isFavorite)
                                    } else {
                                        item
                                    }
                                }
                            }
                        },
                        onTogglePin = { trackId ->
                            updateTracks { list ->
                                val targetWasPinned = list.firstOrNull { it.id == trackId }?.isPinned == true
                                list.map { item ->
                                    if (item.id == trackId) {
                                        item.copy(isPinned = !targetWasPinned)
                                    } else if (!targetWasPinned && item.isPinned) {
                                        // At most one card can be pinned at any time
                                        item.copy(isPinned = false)
                                    } else {
                                        item
                                    }
                                }
                            }
                        },
                        onUndoLastResponse = { trackId ->
                            val target = workspace.tracks.firstOrNull { it.id == trackId }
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
                                    val restoredTrack = if (track.isPinned && list.any { it.isPinned }) {
                                        track.copy(isPinned = false)
                                    } else {
                                        track
                                    }
                                    mutable.add(originalIndex.coerceIn(0, mutable.size), restoredTrack)
                                    mutable.toList()
                                }
                            }
                        },
                        onCreateList = { listName ->
                            val newList = TrackList(name = listName)
                            updateWorkspace { current ->
                                current.copy(customLists = current.customLists + newList)
                            }
                            newList.id
                        },
                        onRenameList = { listId, newName ->
                            updateWorkspace { current ->
                                current.copy(
                                    customLists = current.customLists.map { list ->
                                        if (list.id == listId) list.copy(name = newName) else list
                                    }
                                )
                            }
                        },
                        onDeleteList = { listId ->
                            updateWorkspace { current ->
                                current.copy(
                                    customLists = current.customLists.filterNot { it.id == listId },
                                    tracks = current.tracks.filterNot { it.listId == listId }
                                )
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
                        minTimeUnit = preferences.minTimeUnit,
                        timeFormatMode = preferences.timeFormatMode,
                        barDensity = preferences.barDensity,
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
                        onMinTimeUnitChange = { unit ->
                            preferences = preferences.copy(minTimeUnit = unit)
                            prefsStorage.saveMinTimeUnit(unit)
                        },
                        onTimeFormatModeChange = { mode ->
                            preferences = preferences.copy(timeFormatMode = mode)
                            prefsStorage.saveTimeFormatMode(mode)
                        },
                        onBarDensityChange = { density ->
                            preferences = preferences.copy(barDensity = density)
                            prefsStorage.saveBarDensity(density)
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                }

                composable(Routes.ABOUT) {
                    AboutScreen(
                        autoCheckUpdates = preferences.autoCheckUpdates,
                        updateChannel = preferences.updateChannel,
                        updateState = updateState,
                        pendingUpdatePrompt = pendingUpdatePrompt,
                        onDismissUpdatePrompt = { pendingUpdatePrompt = null },
                        onAutoCheckUpdatesChange = { enabled ->
                            preferences = preferences.copy(autoCheckUpdates = enabled)
                            prefsStorage.saveAutoCheckUpdates(enabled)
                        },
                        onUpdateChannelChange = { channel ->
                            preferences = preferences.copy(updateChannel = channel)
                            prefsStorage.saveUpdateChannel(channel)
                            if (updateState !is AppUpdateState.Downloading) {
                                updateState = AppUpdateState.Idle
                            }
                        },
                        onSilentCheckUpdates = {
                            checkUpdates(preferences.updateChannel, manual = false)
                        },
                        onManualCheckUpdates = {
                            checkUpdates(preferences.updateChannel, manual = true)
                        },
                        onRequestUpdateDialog = { release ->
                            pendingUpdatePrompt = release
                        },
                        onStartUpdateDownload = { release ->
                            startUpdateDownload(release)
                        },
                        onReopenInstaller = { release, apkPath ->
                            reopenInstaller(release, apkPath)
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
