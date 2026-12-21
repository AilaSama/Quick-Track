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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aila.quicktrack.R
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.ui.components.TrackCard
import com.aila.quicktrack.ui.components.TrackEditorDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    tracks: List<TrackItem>,
    today: LocalDate,
    onCreateTrack: (name: String, colorKey: String) -> Unit,
    onUpdateTrack: (trackId: String, name: String, colorKey: String) -> Unit,
    onRespondTrack: (trackId: String) -> Unit,
    onUndoLastResponse: (trackId: String) -> Unit,
    onDeleteTrack: (trackId: String) -> Unit,
    onMenuClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTrack by remember { mutableStateOf<TrackItem?>(null) }

    // Track IDs that were present on initial load do not replay entrance animation;
    // newly created or imported tracks animate in smoothly.
    val knownTrackIds = remember { tracks.map { it.id }.toMutableSet() }
    var deletingTrackIds by remember { mutableStateOf(setOf<String>()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium
                    )
                },
                actions = {
                    IconButton(onClick = onMenuClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_menu),
                            contentDescription = stringResource(R.string.menu_content_description)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = tracks.isNotEmpty(),
                enter = scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(tween(200)),
                exit = scaleOut(
                    targetScale = 0.78f,
                    animationSpec = tween(180)
                ) + fadeOut(tween(160))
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
                            text = stringResource(R.string.create_track_fab),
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
                targetState = tracks.isEmpty(),
                transitionSpec = {
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ))
                        .togetherWith(
                            fadeOut(tween(180)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(180))
                        )
                },
                label = "home_empty_populated_transition"
            ) { isEmpty ->
                if (isEmpty) {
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
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 18.dp,
                            bottom = innerPadding.calculateBottomPadding() + 92.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = tracks,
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
                                    fadeInSpec = tween(240),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    fadeOutSpec = tween(200)
                                ),
                                enter = expandVertically(
                                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                                    expandFrom = Alignment.Top
                                ) + fadeIn(
                                    animationSpec = tween(240)
                                ) + scaleIn(
                                    initialScale = 0.92f,
                                    animationSpec = spring(
                                        dampingRatio = 0.76f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                                exit = shrinkVertically(
                                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                                    shrinkTowards = Alignment.Top
                                ) + fadeOut(
                                    animationSpec = tween(200)
                                ) + scaleOut(
                                    targetScale = 0.90f,
                                    animationSpec = tween(240)
                                )
                            ) {
                                TrackCard(
                                    track = track,
                                    today = today,
                                    onRespond = { onRespondTrack(track.id) },
                                    onEdit = { editingTrack = track },
                                    onUndoLast = { onUndoLastResponse(track.id) },
                                    onDelete = {
                                        if (track.id !in deletingTrackIds) {
                                            deletingTrackIds = deletingTrackIds + track.id
                                            scope.launch {
                                                delay(300L)
                                                onDeleteTrack(track.id)
                                                knownTrackIds.remove(track.id)
                                                deletingTrackIds = deletingTrackIds - track.id
                                            }
                                        }
                                    }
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
                onCreateTrack(name, colorKey)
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
                text = stringResource(R.string.create_first_track),
                style = MaterialTheme.typography.titleLarge,
                color = contentColor
            )
        }
    }
}
