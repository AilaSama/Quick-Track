package com.aila.quicktrack.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aila.quicktrack.R
import com.aila.quicktrack.data.AnimationSpeedConfig
import com.aila.quicktrack.model.DEFAULT_TRACK_LIST_ID
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackList
import com.aila.quicktrack.ui.components.ConfirmActionDialog
import com.aila.quicktrack.ui.components.TrackCard
import com.aila.quicktrack.ui.components.TrackEditorDialog
import com.aila.quicktrack.ui.i18n.LocalAppStrings
import com.aila.quicktrack.ui.theme.LocalAnimationSpeed
import com.aila.quicktrack.ui.util.DeviceHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val STARRED_TAB_ID = "__starred__"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    tracks: List<TrackItem>,
    customLists: List<TrackList>,
    today: LocalDate,
    nowMillis: Long,
    undoneRecordTrackIds: Set<String>,
    onCreateTrack: (name: String, colorKey: String, listId: String, favorite: Boolean) -> Unit,
    onUpdateTrack: (trackId: String, name: String, colorKey: String) -> Unit,
    onRespondTrack: (trackId: String) -> Unit,
    onToggleFavorite: (trackId: String) -> Unit,
    onTogglePin: (trackId: String) -> Unit,
    onUndoLastResponse: (trackId: String) -> Unit,
    onRedoUndoneResponse: (trackId: String) -> Unit,
    onDeleteTrack: (trackId: String) -> Unit,
    onRestoreTrack: (track: TrackItem, index: Int) -> Unit,
    onCreateList: (name: String) -> String,
    onRenameList: (listId: String, name: String) -> Unit,
    onDeleteList: (listId: String) -> Unit,
    onMenuClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val animSpeed = LocalAnimationSpeed.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTabId by remember { mutableStateOf(DEFAULT_TRACK_LIST_ID) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTrack by remember { mutableStateOf<TrackItem?>(null) }
    var pendingDeleteTrack by remember { mutableStateOf<TrackItem?>(null) }

    var showCreateListDialog by remember { mutableStateOf(false) }
    var renamingList by remember { mutableStateOf<TrackList?>(null) }
    var deletingList by remember { mutableStateOf<TrackList?>(null) }

    // Ensure selected tab stays valid if a custom list is removed
    LaunchedEffect(customLists, selectedTabId) {
        val valid = selectedTabId == STARRED_TAB_ID ||
            selectedTabId == DEFAULT_TRACK_LIST_ID ||
            customLists.any { it.id == selectedTabId }
        if (!valid) {
            selectedTabId = DEFAULT_TRACK_LIST_ID
        }
    }

    val isStarredTab = selectedTabId == STARRED_TAB_ID
    val visibleTracks = remember(tracks, selectedTabId) {
        val filtered = if (selectedTabId == STARRED_TAB_ID) {
            tracks.filter { it.isFavorite }
        } else {
            tracks.filter { it.listId == selectedTabId }
        }
        filtered.sortedWith(compareByDescending<TrackItem> { it.isPinned })
    }

    val knownTrackIds = remember { tracks.map { it.id }.toMutableSet() }
    var deletingTrackIds by remember { mutableStateOf(setOf<String>()) }

    val showFab = visibleTracks.isNotEmpty() || isStarredTab

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    actions = {
                        IconButton(onClick = onMenuClick) {
                            Icon(
                                painter = painterResource(R.drawable.ic_menu),
                                contentDescription = strings.menuDesc
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                TrackListTabBar(
                    selectedTabId = selectedTabId,
                    defaultListTitle = strings.defaultTrackListName,
                    customLists = customLists,
                    newListLabel = strings.newTrackListTab,
                    onSelectTab = { selectedTabId = it },
                    onNewListClick = { showCreateListDialog = true },
                    onRenameCustomList = { renamingList = it },
                    onDeleteCustomList = { deletingList = it }
                )
            }
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) { data ->
                ChromeStyleUndoBar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() }
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showFab,
                enter = scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = AnimationSpeedConfig.scaledStiffness(
                            Spring.StiffnessMedium,
                            animSpeed
                        )
                    )
                ) + fadeIn(tween(AnimationSpeedConfig.scaledDuration(200, animSpeed))),
                exit = scaleOut(
                    targetScale = 0.78f,
                    animationSpec = tween(AnimationSpeedConfig.scaledDuration(180, animSpeed))
                ) + fadeOut(tween(AnimationSpeedConfig.scaledDuration(160, animSpeed)))
            ) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    shape = CircleShape,
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = strings.createTrackFab,
                            fontWeight = FontWeight.Medium
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            AnimatedContent(
                targetState = Pair(selectedTabId, visibleTracks.isEmpty()),
                transitionSpec = {
                    val enterMs = AnimationSpeedConfig.scaledDuration(240, animSpeed)
                    val exitMs = AnimationSpeedConfig.scaledDuration(160, animSpeed)
                    (fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) +
                        scaleIn(
                            initialScale = 0.97f,
                            animationSpec = tween(enterMs, easing = FastOutSlowInEasing)
                        ))
                        .togetherWith(
                            fadeOut(tween(exitMs)) +
                                scaleOut(targetScale = 0.97f, animationSpec = tween(exitMs))
                        )
                },
                label = "home_tab_empty_transition"
            ) { (tabId, isEmpty) ->
                if (isEmpty) {
                    if (tabId == STARRED_TAB_ID) {
                        EmptyStarredView(
                            message = strings.emptyStarredMessage,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 28.dp,
                                    end = 28.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 72.dp
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 18.dp,
                                    end = 18.dp,
                                    top = 20.dp,
                                    bottom = innerPadding.calculateBottomPadding() + 18.dp
                                )
                        ) {
                            EmptyAddTrackCard(
                                onClick = { showCreateDialog = true }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 18.dp,
                            bottom = innerPadding.calculateBottomPadding() + 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = visibleTracks,
                            key = { it.id }
                        ) { track ->
                            val isDeleting = track.id in deletingTrackIds
                            val visibleState = remember(track.id) {
                                val alreadyKnown = knownTrackIds.contains(track.id)
                                knownTrackIds.add(track.id)
                                MutableTransitionState(initialState = alreadyKnown).apply {
                                    targetState = !isDeleting
                                }
                            }

                            LaunchedEffect(isDeleting) {
                                visibleState.targetState = !isDeleting
                            }

                            AnimatedVisibility(
                                visibleState = visibleState,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(
                                        AnimationSpeedConfig.scaledDuration(240, animSpeed)
                                    ),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = AnimationSpeedConfig.scaledStiffness(
                                            Spring.StiffnessMediumLow,
                                            animSpeed
                                        )
                                    ),
                                    fadeOutSpec = tween(
                                        AnimationSpeedConfig.scaledDuration(200, animSpeed)
                                    )
                                ),
                                enter = expandVertically(
                                    animationSpec = tween(
                                        AnimationSpeedConfig.scaledDuration(300, animSpeed),
                                        easing = FastOutSlowInEasing
                                    ),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(
                                    animationSpec = tween(
                                        AnimationSpeedConfig.scaledDuration(240, animSpeed)
                                    )
                                ) + scaleIn(
                                    initialScale = 0.92f,
                                    animationSpec = spring(
                                        dampingRatio = 0.76f,
                                        stiffness = AnimationSpeedConfig.scaledStiffness(
                                            Spring.StiffnessMediumLow,
                                            animSpeed
                                        )
                                    )
                                ),
                                exit = shrinkVertically(
                                    animationSpec = tween(
                                        AnimationSpeedConfig.scaledDuration(280, animSpeed),
                                        easing = FastOutSlowInEasing
                                    ),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(
                                    animationSpec = tween(
                                        AnimationSpeedConfig.scaledDuration(200, animSpeed)
                                    )
                                ) + scaleOut(
                                    targetScale = 0.90f,
                                    animationSpec = tween(
                                        AnimationSpeedConfig.scaledDuration(240, animSpeed)
                                    )
                                )
                            ) {
                                TrackCard(
                                    track = track,
                                    today = today,
                                    nowMillis = nowMillis,
                                    canRedoUndone = track.id in undoneRecordTrackIds,
                                    onRespond = { onRespondTrack(track.id) },
                                    onToggleFavorite = { onToggleFavorite(track.id) },
                                    onTogglePin = { onTogglePin(track.id) },
                                    onEdit = { editingTrack = track },
                                    onUndoLast = { onUndoLastResponse(track.id) },
                                    onRedoUndone = { onRedoUndoneResponse(track.id) },
                                    onDelete = { pendingDeleteTrack = track }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TrackEditorDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, colorKey ->
                DeviceHaptics.vibrateConfirm(context)
                val targetListId = if (isStarredTab) DEFAULT_TRACK_LIST_ID else selectedTabId
                onCreateTrack(name, colorKey, targetListId, isStarredTab)
                showCreateDialog = false
            }
        )
    }

    val trackToEdit = editingTrack
    if (trackToEdit != null) {
        TrackEditorDialog(
            initialName = trackToEdit.name,
            initialColorKey = trackToEdit.colorKey,
            isEditing = true,
            onDismiss = { editingTrack = null },
            onConfirm = { name, colorKey ->
                onUpdateTrack(trackToEdit.id, name, colorKey)
                editingTrack = null
            }
        )
    }

    val trackToDelete = pendingDeleteTrack
    if (trackToDelete != null) {
        ConfirmActionDialog(
            message = strings.deleteTrackConfirmMessage,
            isDestructive = true,
            onDismiss = { pendingDeleteTrack = null },
            onConfirm = {
                pendingDeleteTrack = null
                DeviceHaptics.vibrateConfirm(context)
                if (trackToDelete.id !in deletingTrackIds) {
                    val originalIndex = tracks
                        .indexOfFirst { it.id == trackToDelete.id }
                        .coerceAtLeast(0)
                    deletingTrackIds = deletingTrackIds + trackToDelete.id
                    val deleteDelayMs = AnimationSpeedConfig.scaledDuration(300, animSpeed).toLong()
                    val deletedMsg = strings.trackDeletedSnackbar(trackToDelete.name)
                    val undoLabel = strings.actionUndo
                    scope.launch {
                        delay(deleteDelayMs)
                        onDeleteTrack(trackToDelete.id)
                        knownTrackIds.remove(trackToDelete.id)
                        deletingTrackIds = deletingTrackIds - trackToDelete.id

                        snackbarHostState.currentSnackbarData?.dismiss()
                        val result = snackbarHostState.showSnackbar(
                            message = deletedMsg,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            onRestoreTrack(trackToDelete, originalIndex)
                        }
                    }
                }
            }
        )
    }

    if (showCreateListDialog) {
        TrackListNameDialog(
            title = strings.dialogNewTrackListTitle,
            initialName = "",
            onDismiss = { showCreateListDialog = false },
            onConfirm = { listName ->
                DeviceHaptics.vibrateConfirm(context)
                val createdId = onCreateList(listName)
                selectedTabId = createdId
                showCreateListDialog = false
            }
        )
    }

    val listToRename = renamingList
    if (listToRename != null) {
        TrackListNameDialog(
            title = strings.dialogRenameTrackListTitle,
            initialName = listToRename.name,
            onDismiss = { renamingList = null },
            onConfirm = { listName ->
                onRenameList(listToRename.id, listName)
                renamingList = null
            }
        )
    }

    val listToDelete = deletingList
    if (listToDelete != null) {
        ConfirmActionDialog(
            message = strings.deleteListConfirmMessage(listToDelete.name),
            isDestructive = true,
            onDismiss = { deletingList = null },
            onConfirm = {
                DeviceHaptics.vibrateConfirm(context)
                onDeleteList(listToDelete.id)
                deletingList = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackListTabBar(
    selectedTabId: String,
    defaultListTitle: String,
    customLists: List<TrackList>,
    newListLabel: String,
    onSelectTab: (String) -> Unit,
    onNewListClick: () -> Unit,
    onRenameCustomList: (TrackList) -> Unit,
    onDeleteCustomList: (TrackList) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val strings = LocalAppStrings.current

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 6.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Starred tab (far left, matching Google Tasks)
        item(key = STARRED_TAB_ID) {
            val selected = selectedTabId == STARRED_TAB_ID
            TabPillItem(
                selected = selected,
                onClick = { onSelectTab(STARRED_TAB_ID) }
            ) {
                Icon(
                    painter = painterResource(
                        if (selected) R.drawable.ic_star_filled else R.drawable.ic_star_outline
                    ),
                    contentDescription = strings.favoriteDesc,
                    modifier = Modifier.size(20.dp),
                    tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant
                )
            }
        }

        // Default list tab ("我的轨道")
        item(key = DEFAULT_TRACK_LIST_ID) {
            val selected = selectedTabId == DEFAULT_TRACK_LIST_ID
            TabPillItem(
                selected = selected,
                onClick = { onSelectTab(DEFAULT_TRACK_LIST_ID) }
            ) {
                Text(
                    text = defaultListTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        // User-created custom track lists
        items(
            items = customLists,
            key = { it.id }
        ) { list ->
            val selected = selectedTabId == list.id
            var tabMenuExpanded by remember(list.id) { mutableStateOf(false) }

            Box {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { onSelectTab(list.id) },
                            onLongClick = { tabMenuExpanded = true }
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = list.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) colorScheme.primary else colorScheme.surfaceContainerLow
                            )
                    )
                }

                DropdownMenu(
                    expanded = tabMenuExpanded,
                    onDismissRequest = { tabMenuExpanded = false },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = colorScheme.surfaceContainerHigh
                ) {
                    DropdownMenuItem(
                        text = { Text(text = strings.dialogRenameTrackListTitle) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = null
                            )
                        },
                        onClick = {
                            tabMenuExpanded = false
                            onRenameCustomList(list)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = strings.actionDeleteList,
                                color = colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = null,
                                tint = colorScheme.error
                            )
                        },
                        onClick = {
                            tabMenuExpanded = false
                            onDeleteCustomList(list)
                        }
                    )
                }
            }
        }

        // "+ 新建轨道列表" tab button
        item(key = "__add_list__") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onNewListClick)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = newListLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(9.dp))
            }
        }
    }
}

@Composable
private fun TabPillItem(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        content()
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(
                    if (selected) colorScheme.primary else colorScheme.surfaceContainerLow
                )
        )
    }
}

@Composable
private fun EmptyStarredView(
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_star_outline),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TrackListNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var name by remember(initialName) { mutableStateOf(initialName) }
    val trimmed = name.trim()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = strings.dialogTrackListPlaceholder,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (trimmed.isNotEmpty()) {
                                onConfirm(trimmed)
                            }
                        }
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = strings.actionCancel)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (trimmed.isNotEmpty()) {
                                onConfirm(trimmed)
                            }
                        },
                        enabled = trimmed.isNotEmpty()
                    ) {
                        Text(
                            text = strings.actionDone,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChromeStyleUndoBar(
    message: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null) {
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onAction) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyAddTrackCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    val cornerRadiusDp = 24.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(cornerRadiusDp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidthPx = 2.5.dp.toPx()
            val halfStroke = strokeWidthPx / 2f
            val radiusPx = cornerRadiusDp.toPx()
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(size.width - strokeWidthPx, size.height - strokeWidthPx),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(
                    width = strokeWidthPx,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(12.dp.toPx(), 10.dp.toPx()),
                        phase = 0f
                    )
                )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = contentColor
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = LocalAppStrings.current.createFirstTrack,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor
            )
        }
    }
}
