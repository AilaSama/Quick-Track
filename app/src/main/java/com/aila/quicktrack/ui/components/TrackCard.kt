package com.aila.quicktrack.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.aila.quicktrack.R
import com.aila.quicktrack.data.AnimationSpeedConfig
import com.aila.quicktrack.data.BarDensity
import com.aila.quicktrack.model.TimelineLayoutCalculator
import com.aila.quicktrack.model.TimelineTimeFormatter
import com.aila.quicktrack.model.TrackAnalysis
import com.aila.quicktrack.model.TrackAnalyzer
import com.aila.quicktrack.model.TrackColorPreset
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackPalette
import com.aila.quicktrack.model.TrackRecord
import com.aila.quicktrack.ui.i18n.LocalAppStrings
import com.aila.quicktrack.ui.theme.LocalAnimationSpeed
import com.aila.quicktrack.ui.theme.LocalIsDarkTheme
import com.aila.quicktrack.ui.theme.LocalTimelineConfig
import com.aila.quicktrack.ui.theme.TimelineDisplayConfig
import com.aila.quicktrack.ui.util.DeviceHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TrackCard(
    track: TrackItem,
    today: LocalDate,
    canRedoUndone: Boolean,
    onRespond: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onUndoLast: () -> Unit,
    onRedoUndone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val darkTheme = LocalIsDarkTheme.current
    val animSpeed = LocalAnimationSpeed.current
    val timelineConfig = LocalTimelineConfig.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val density = LocalDensity.current

    val palette = remember(track.colorKey, colorScheme, darkTheme) {
        TrackColorPreset.fromKey(track.colorKey).resolvePalette(colorScheme, darkTheme)
    }
    val analysis = remember(track.records, today) {
        TrackAnalyzer.analyze(track.records, today)
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var pressOffset by remember { mutableStateOf(Offset.Zero) }
    val cardInteractionSource = remember { MutableInteractionSource() }

    val statusText = when (val days = analysis.daysSinceLastResponse) {
        null -> strings.lastResponseNever
        0L -> strings.lastResponseToday
        else -> strings.lastResponseDaysAgo(days)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .indication(
                    interactionSource = cardInteractionSource,
                    indication = ripple(
                        bounded = true,
                        color = palette.title
                    )
                )
                .pointerInput(track.id) {
                    detectTapGestures(
                        onPress = { offset ->
                            val press = PressInteraction.Press(offset)
                            cardInteractionSource.emit(press)
                            val released = tryAwaitRelease()
                            cardInteractionSource.emit(
                                if (released) {
                                    PressInteraction.Release(press)
                                } else {
                                    PressInteraction.Cancel(press)
                                }
                            )
                        },
                        onLongPress = { offset ->
                            DeviceHaptics.vibrateLongPress(context)
                            pressOffset = offset
                            menuExpanded = true
                        }
                    )
                },
            shape = RoundedCornerShape(24.dp),
            color = palette.cardBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = track.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.subtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    if (track.isPinned) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pin),
                            contentDescription = strings.actionPin,
                            modifier = Modifier.size(16.dp),
                            tint = palette.barPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                if (track.isFavorite) R.drawable.ic_star_filled
                                else R.drawable.ic_star_outline
                            ),
                            contentDescription = strings.favoriteDesc,
                            modifier = Modifier.size(20.dp),
                            tint = if (track.isFavorite) palette.barPrimary else palette.subtitle
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TrackTimeline(
                    track = track,
                    analysis = analysis,
                    palette = palette,
                    animSpeed = animSpeed,
                    config = timelineConfig
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRespond,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.buttonContainer,
                            contentColor = palette.buttonContent
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = strings.actionRespond,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (menuExpanded) {
            val marginPx = with(density) { 10.dp.roundToPx() }
            val edgePaddingPx = with(density) { 12.dp.roundToPx() }
            var placedOnRight by remember(pressOffset) { mutableStateOf(true) }

            val positionProvider = remember(pressOffset, marginPx, edgePaddingPx) {
                TouchPointMenuPositionProvider(
                    pressOffset = pressOffset,
                    horizontalMarginPx = marginPx,
                    edgePaddingPx = edgePaddingPx,
                    onSideResolved = { onRight -> placedOnRight = onRight }
                )
            }

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { menuExpanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                val popupProgress = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    popupProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = AnimationSpeedConfig.scaledStiffness(
                                Spring.StiffnessMedium,
                                animSpeed
                            )
                        )
                    )
                }

                Surface(
                    modifier = Modifier
                        .widthIn(min = 176.dp)
                        .graphicsLayer {
                            val scale = lerp(0.86f, 1f, popupProgress.value)
                            scaleX = scale
                            scaleY = scale
                            alpha = popupProgress.value.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(
                                pivotFractionX = if (placedOnRight) 0f else 1f,
                                pivotFractionY = 0.25f
                            )
                        },
                    shape = RoundedCornerShape(22.dp),
                    color = colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                    ) {
                        TrackContextMenuItem(
                            iconRes = R.drawable.ic_pin,
                            label = if (track.isPinned) strings.actionUnpin else strings.actionPin,
                            tint = if (track.isPinned) colorScheme.primary else colorScheme.onSurface,
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            }
                        )
                        TrackContextMenuItem(
                            iconRes = R.drawable.ic_edit,
                            label = strings.actionEdit,
                            tint = colorScheme.onSurface,
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        if (track.records.isNotEmpty()) {
                            TrackContextMenuItem(
                                iconRes = R.drawable.ic_undo,
                                label = strings.actionUndoLast,
                                tint = colorScheme.onSurface,
                                onClick = {
                                    menuExpanded = false
                                    onUndoLast()
                                }
                            )
                        }
                        if (canRedoUndone) {
                            TrackContextMenuItem(
                                iconRes = R.drawable.ic_redo,
                                label = strings.actionRedoUndone,
                                tint = colorScheme.primary,
                                onClick = {
                                    menuExpanded = false
                                    onRedoUndone()
                                }
                            )
                        }
                        TrackContextMenuItem(
                            iconRes = R.drawable.ic_delete,
                            label = strings.actionDelete,
                            tint = colorScheme.error,
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

private class TouchPointMenuPositionProvider(
    private val pressOffset: Offset,
    private val horizontalMarginPx: Int,
    private val edgePaddingPx: Int,
    private val onSideResolved: (Boolean) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val touchX = anchorBounds.left + pressOffset.x.roundToInt()
        val touchY = anchorBounds.top + pressOffset.y.roundToInt()

        val spaceOnRight = windowSize.width - edgePaddingPx - (touchX + horizontalMarginPx)
        val fitsRight = spaceOnRight >= popupContentSize.width
        onSideResolved(fitsRight)

        val maxX = (windowSize.width - edgePaddingPx - popupContentSize.width)
            .coerceAtLeast(edgePaddingPx)
        val x = if (fitsRight) {
            (touchX + horizontalMarginPx).coerceIn(edgePaddingPx, maxX)
        } else {
            (touchX - horizontalMarginPx - popupContentSize.width).coerceIn(edgePaddingPx, maxX)
        }

        val maxY = (windowSize.height - edgePaddingPx - popupContentSize.height)
            .coerceAtLeast(edgePaddingPx)
        val preferredY = touchY - (popupContentSize.height / 3)
        val y = preferredY.coerceIn(edgePaddingPx, maxY)

        return IntOffset(x, y)
    }
}

@Composable
private fun TrackContextMenuItem(
    @DrawableRes iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

private data class RenderBarCandidate(
    val key: String,
    val xPx: Float,
    val topLabel: String,
    val bottomLabel: String?,
    val emphasis: Float,
    val scaleYFactor: Float,
    val baseAlpha: Float,
    val barHeightDp: Dp,
    val barWidthDp: Dp,
    val distRatio: Float,
    val blurDp: Dp,
    val edgeAlpha: Float,
    val priority: Float
)

private data class PlacedLabelBox(
    val leftPx: Float,
    val rightPx: Float,
    val topDp: Float,
    val bottomDp: Float
)

@Composable
private fun TrackTimeline(
    track: TrackItem,
    analysis: TrackAnalysis,
    palette: TrackPalette,
    animSpeed: Float,
    config: TimelineDisplayConfig
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val historyCount = track.records.size
    val futureCount = analysis.upcomingEpochDays.size
    val visibleCount = config.barDensity.visibleBarCount
    val showBottomTime = config.minTimeUnit.showsTimeBelowBar
    val timelineHeightDp = if (showBottomTime) 136.dp else 110.dp
    val lineCenterYDp = 64.dp

    val positions = remember(track.records, analysis.upcomingEpochDays) {
        TimelineLayoutCalculator.computePositions(
            records = track.records,
            upcomingEpochDays = analysis.upcomingEpochDays
        )
    }

    val scrollUnits = remember(track.id) { Animatable(0f) }
    val addShiftAnim = remember(track.id) { Animatable(0f) }
    val undoShiftAnim = remember(track.id) { Animatable(0f) }
    val newBarScale = remember(track.id) { Animatable(1f) }
    val futureReveal = remember(track.id) { Animatable(1f) }
    val vanishingFutureAlpha = remember(track.id) { Animatable(0f) }
    val vanishingRemovedProgress = remember(track.id) { Animatable(0f) }

    var prevRecords by remember(track.id) { mutableStateOf(track.records) }
    var prevHistoryPositions by remember(track.id) { mutableStateOf(positions.historyPositions) }
    var prevFirstUpcoming by remember(track.id) {
        mutableStateOf(analysis.upcomingEpochDays.firstOrNull())
    }
    var vanishingUpcomingDay by remember(track.id) { mutableStateOf<Long?>(null) }
    var vanishingRemovedRecord by remember(track.id) { mutableStateOf<TrackRecord?>(null) }
    var undoGapUnits by remember(track.id) { mutableFloatStateOf(1f) }

    LaunchedEffect(historyCount, track.records.lastOrNull()?.id) {
        val oldRecords = prevRecords
        val oldPositions = prevHistoryPositions
        val added = historyCount > oldRecords.size
        val removed = historyCount < oldRecords.size
        val previousFuture = prevFirstUpcoming

        prevRecords = track.records
        prevHistoryPositions = positions.historyPositions
        prevFirstUpcoming = analysis.upcomingEpochDays.firstOrNull()

        if (added) {
            vanishingRemovedRecord = null
            launch { undoShiftAnim.snapTo(0f) }
            launch {
                scrollUnits.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = AnimationSpeedConfig.scaledDuration(280, animSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            if (previousFuture != null) {
                vanishingUpcomingDay = previousFuture
                launch {
                    vanishingFutureAlpha.snapTo(1f)
                    vanishingFutureAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = AnimationSpeedConfig.scaledDuration(220, animSpeed),
                            easing = FastOutSlowInEasing
                        )
                    )
                    vanishingUpcomingDay = null
                }
            }
            launch {
                addShiftAnim.snapTo(1f)
                addShiftAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = AnimationSpeedConfig.scaledDuration(360, animSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            launch {
                newBarScale.snapTo(0f)
                newBarScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = AnimationSpeedConfig.scaledStiffness(
                            Spring.StiffnessMediumLow,
                            animSpeed
                        )
                    )
                )
            }
            if (analysis.upcomingEpochDays.isNotEmpty()) {
                launch {
                    futureReveal.snapTo(0f)
                    delay(AnimationSpeedConfig.scaledDuration(240, animSpeed).toLong())
                    futureReveal.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = AnimationSpeedConfig.scaledDuration(260, animSpeed),
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            }
        } else if (removed) {
            val removedRec = oldRecords.lastOrNull()
            val gap = if (oldPositions.size >= 2) {
                (-oldPositions[oldPositions.lastIndex - 1]).coerceAtLeast(0.68f)
            } else {
                1f
            }
            undoGapUnits = gap
            vanishingRemovedRecord = removedRec

            launch { addShiftAnim.snapTo(0f) }
            launch { newBarScale.snapTo(1f) }
            launch {
                scrollUnits.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = AnimationSpeedConfig.scaledDuration(300, animSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            if (removedRec != null) {
                launch {
                    vanishingRemovedProgress.snapTo(1f)
                    vanishingRemovedProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = AnimationSpeedConfig.scaledDuration(240, animSpeed),
                            easing = FastOutSlowInEasing
                        )
                    )
                    vanishingRemovedRecord = null
                }
            }
            // Slide remaining history bars RIGHT from their pre-undo positions back into place
            launch {
                undoShiftAnim.snapTo(-1f)
                undoShiftAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = AnimationSpeedConfig.scaledDuration(360, animSpeed),
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(timelineHeightDp)
            .clipToBounds()
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val unitSlotPx = (widthPx / visibleCount.toFloat()).coerceAtLeast(1f)

        // Keep visual focal center balanced so the focal bar stays crisp and tall
        // while bars moving toward either left or right edges taper down and soften.
        val centerX = when {
            historyCount <= 1 && futureCount == 0 -> widthPx * 0.50f
            historyCount == 2 && futureCount == 0 -> widthPx * 0.56f
            futureCount > 0 -> (widthPx - (1.5f * unitSlotPx)).coerceIn(widthPx * 0.56f, widthPx * 0.72f)
            else -> widthPx * 0.68f
        }
        val visualFocusX = widthPx * 0.54f

        val leftBoundUnits = -(centerX - 0.5f * unitSlotPx) / unitSlotPx
        val rightBoundUnits = (widthPx - centerX - 0.5f * unitSlotPx) / unitSlotPx

        val minPosUnits = positions.historyPositions.minOrNull() ?: 0f
        val maxPosUnits = positions.futurePositions.maxOrNull() ?: 0f

        val maxScrollUnits = (leftBoundUnits - minPosUnits).coerceAtLeast(0f)
        val minScrollUnits = (rightBoundUnits - maxPosUnits).coerceAtMost(0f)

        LaunchedEffect(minScrollUnits, maxScrollUnits) {
            val clamped = scrollUnits.value.coerceIn(minScrollUnits, maxScrollUnits)
            if (clamped != scrollUnits.value) {
                scrollUnits.animateTo(
                    clamped,
                    tween(AnimationSpeedConfig.scaledDuration(200, animSpeed))
                )
            }
        }

        val lineHeightDp = 8.dp
        val barContainerWidthDp = if (showBottomTime) 72.dp else 56.dp
        val halfBarContainerPx = with(density) { (barContainerWidthDp / 2).toPx() }

        // Thicker, substantial bar widths; non-focal width stays uniform (never tapers thinner)
        val focalBarWidthDp = when (config.barDensity) {
            BarDensity.SPARSE -> 19.dp
            BarDensity.DEFAULT -> 17.dp
            BarDensity.DENSE -> 15.dp
        }
        val secondaryBarWidthDp = when (config.barDensity) {
            BarDensity.SPARSE -> 13.5.dp
            BarDensity.DEFAULT -> 12.5.dp
            BarDensity.DENSE -> 11.dp
        }

        val currentMinScroll by rememberUpdatedState(minScrollUnits)
        val currentMaxScroll by rememberUpdatedState(maxScrollUnits)
        val currentUnitSlotPx by rememberUpdatedState(unitSlotPx)
        val currentAnimSpeed by rememberUpdatedState(animSpeed)

        val draggableState = rememberDraggableState { deltaPx ->
            val next = scrollUnits.value + (deltaPx / currentUnitSlotPx)
            val overscrollMin = currentMinScroll - 0.22f
            val overscrollMax = currentMaxScroll + 0.22f
            scope.launch {
                scrollUnits.snapTo(next.coerceIn(overscrollMin, overscrollMax))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = maxScrollUnits > 0f || minScrollUnits < 0f,
                    onDragStopped = {
                        val target = scrollUnits.value.coerceIn(currentMinScroll, currentMaxScroll)
                        scope.launch {
                            scrollUnits.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = AnimationSpeedConfig.scaledStiffness(
                                        Spring.StiffnessMedium,
                                        currentAnimSpeed
                                    )
                                )
                            )
                        }
                    }
                )
        ) {
            // Central horizontal track line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = lineCenterYDp - (lineHeightDp / 2))
                    .height(lineHeightDp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.trackLine)
            )

            val latestIndex = historyCount - 1
            val currentAddShift = addShiftAnim.value
            val currentUndoShift = undoShiftAnim.value
            val currentScroll = scrollUnits.value
            val latestGapUnits = if (positions.historyPositions.size >= 2) {
                -positions.historyPositions[latestIndex - 1]
            } else {
                1f
            }

            fun buildCandidate(
                key: String,
                xPx: Float,
                topLabel: String,
                bottomLabel: String?,
                emphasis: Float,
                scaleYFactor: Float,
                baseAlpha: Float
            ): RenderBarCandidate {
                val halfSpan = (widthPx * 0.54f).coerceAtLeast(1f)
                val distRatio = (abs(xPx - visualFocusX) / halfSpan).coerceIn(0f, 1f)

                // Height gradient: taller near visual center, progressively shorter toward sides
                val gradientHeight = lerp(52f, 24f, distRatio)
                val barHeightDp = lerp(gradientHeight, 66f, emphasis).dp
                // Thickness stays bold and constant for non-focal bars (no thinning toward edges)
                val barWidthDp = lerp(secondaryBarWidthDp.value, focalBarWidthDp.value, emphasis).dp

                // Edge blur & gradual fade toward both sides
                val edgeT = ((distRatio - 0.34f) / 0.66f).coerceIn(0f, 1f)
                val edgeCurve = edgeT * edgeT
                val blurDp = (edgeCurve * 3.6f).dp
                val edgeAlpha = lerp(1.0f, 0.24f, edgeCurve)

                // Focal bar gets highest label priority, followed by proximity to visual center
                val priority = emphasis * 10f + (1f - distRatio)
                return RenderBarCandidate(
                    key = key,
                    xPx = xPx,
                    topLabel = topLabel,
                    bottomLabel = bottomLabel,
                    emphasis = emphasis,
                    scaleYFactor = scaleYFactor,
                    baseAlpha = baseAlpha,
                    barHeightDp = barHeightDp,
                    barWidthDp = barWidthDp,
                    distRatio = distRatio,
                    blurDp = blurDp,
                    edgeAlpha = edgeAlpha,
                    priority = priority
                )
            }

            val candidates = mutableListOf<RenderBarCandidate>()

            // 1. History bars
            track.records.forEachIndexed { index, record ->
                val isLatest = index == latestIndex
                val isJustDemoted = index == latestIndex - 1 && currentAddShift > 0f
                val isJustRestoredLatest = isLatest && currentUndoShift < 0f

                val basePos = positions.historyPositions.getOrElse(index) { 0f }
                val undoOffset = undoGapUnits * currentUndoShift // negative -> glides right to 0
                val visualPos = if (isLatest) {
                    currentScroll + undoOffset
                } else {
                    basePos + (latestGapUnits * currentAddShift) + undoOffset + currentScroll
                }
                val xPx = centerX + visualPos * unitSlotPx

                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    val emphasis = when {
                        isJustRestoredLatest -> (1f + currentUndoShift).coerceIn(0f, 1f)
                        isLatest -> 1f
                        isJustDemoted -> currentAddShift
                        else -> 0f
                    }
                    val scale = if (isLatest && currentAddShift > 0f || (isLatest && newBarScale.value < 1f)) {
                        newBarScale.value
                    } else {
                        1f
                    }
                    candidates.add(
                        buildCandidate(
                            key = "hist-${record.id}",
                            xPx = xPx,
                            topLabel = TimelineTimeFormatter.formatTopLabel(
                                epochDay = record.epochDay,
                                unit = config.minTimeUnit
                            ),
                            bottomLabel = TimelineTimeFormatter.formatBottomLabel(
                                timestampMillis = record.timestampMillis,
                                unit = config.minTimeUnit,
                                timeFormatMode = config.timeFormatMode,
                                language = config.language
                            ),
                            emphasis = emphasis,
                            scaleYFactor = scale,
                            baseAlpha = scale.coerceIn(0f, 1f)
                        )
                    )
                }
            }

            // 2. Undone bar shrinking away at center during undo right-slide
            val removedRec = vanishingRemovedRecord
            if (removedRec != null && vanishingRemovedProgress.value > 0.01f) {
                val p = vanishingRemovedProgress.value
                val xPx = centerX + currentScroll * unitSlotPx
                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    candidates.add(
                        buildCandidate(
                            key = "undo-vanish-${removedRec.id}",
                            xPx = xPx,
                            topLabel = TimelineTimeFormatter.formatTopLabel(
                                epochDay = removedRec.epochDay,
                                unit = config.minTimeUnit
                            ),
                            bottomLabel = TimelineTimeFormatter.formatBottomLabel(
                                timestampMillis = removedRec.timestampMillis,
                                unit = config.minTimeUnit,
                                timeFormatMode = config.timeFormatMode,
                                language = config.language
                            ),
                            emphasis = p,
                            scaleYFactor = p,
                            baseAlpha = p
                        )
                    )
                }
            }

            // 3. Old future bar vanishing when responding
            val vanishingDay = vanishingUpcomingDay
            if (vanishingDay != null && vanishingFutureAlpha.value > 0.01f) {
                val vanishPos = (positions.futurePositions.firstOrNull() ?: 1f) + currentScroll
                val xPx = centerX + vanishPos * unitSlotPx
                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    val a = vanishingFutureAlpha.value
                    candidates.add(
                        buildCandidate(
                            key = "future-vanish-$vanishingDay",
                            xPx = xPx,
                            topLabel = TimelineTimeFormatter.formatTopLabel(
                                epochDay = vanishingDay,
                                unit = config.minTimeUnit
                            ),
                            bottomLabel = null,
                            emphasis = 0f,
                            scaleYFactor = a,
                            baseAlpha = a
                        )
                    )
                }
            }

            // 4. Upcoming predicted bars (up to 2)
            analysis.upcomingEpochDays.forEachIndexed { futureIdx, epochDay ->
                val basePos = positions.futurePositions.getOrElse(futureIdx) { (futureIdx + 1).toFloat() }
                val visualPos = basePos + currentScroll
                val xPx = centerX + visualPos * unitSlotPx
                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    val reveal = futureReveal.value
                    candidates.add(
                        buildCandidate(
                            key = "future-$futureIdx-$epochDay",
                            xPx = xPx,
                            topLabel = TimelineTimeFormatter.formatTopLabel(
                                epochDay = epochDay,
                                unit = config.minTimeUnit
                            ),
                            bottomLabel = null,
                            emphasis = 0f,
                            scaleYFactor = lerp(0.65f, 1f, reveal),
                            baseAlpha = reveal
                        )
                    )
                }
            }

            // Anti-overlap label lane resolver (highest priority bars claim natural positions first)
            val charWidthPx = with(density) { 6.2.dp.toPx() }
            val labelPadPx = with(density) { 4.dp.toPx() }
            val labelHeightDpVal = 14f
            val laneStepDpVal = 13.5f

            val placedTop = mutableListOf<PlacedLabelBox>()
            val placedBottom = mutableListOf<PlacedLabelBox>()
            val resolvedTopY = HashMap<String, Float?>(candidates.size)
            val resolvedBottomY = HashMap<String, Float?>(candidates.size)

            fun overlaps(a: PlacedLabelBox, b: PlacedLabelBox): Boolean =
                a.leftPx < b.rightPx && a.rightPx > b.leftPx &&
                    a.topDp < b.bottomDp && a.bottomDp > b.topDp

            fun estimateHalfWidthPx(text: String): Float {
                val weightedChars = text.sumOf { ch -> if (ch.code > 127) 1.7 else 1.0 }.toFloat()
                return (weightedChars * charWidthPx) / 2f + labelPadPx
            }

            candidates.sortedByDescending { it.priority }.forEach { bar ->
                val barTopDpVal = lineCenterYDp.value - (bar.barHeightDp.value / 2f)
                val barBottomDpVal = barTopDpVal + bar.barHeightDp.value

                // Resolve top label Y
                val topHalfW = estimateHalfWidthPx(bar.topLabel)
                val naturalTopY = (barTopDpVal - labelHeightDpVal - 3f).coerceAtLeast(0f)
                val topCandidates = listOf(
                    naturalTopY,
                    (naturalTopY - laneStepDpVal).coerceAtLeast(0f),
                    (naturalTopY - laneStepDpVal * 2f).coerceAtLeast(0f)
                ).distinct()

                var chosenTopY: Float? = null
                for (yTry in topCandidates) {
                    val box = PlacedLabelBox(
                        leftPx = bar.xPx - topHalfW,
                        rightPx = bar.xPx + topHalfW,
                        topDp = yTry,
                        bottomDp = yTry + labelHeightDpVal
                    )
                    if (placedTop.none { overlaps(it, box) }) {
                        placedTop.add(box)
                        chosenTopY = yTry
                        break
                    }
                }
                resolvedTopY[bar.key] = chosenTopY

                // Resolve bottom label Y (if present)
                val bottomText = bar.bottomLabel
                if (bottomText != null) {
                    val bottomHalfW = estimateHalfWidthPx(bottomText)
                    val maxBottomY = (timelineHeightDp.value - labelHeightDpVal).coerceAtLeast(0f)
                    val naturalBottomY = (barBottomDpVal + 3f).coerceAtMost(maxBottomY)
                    val bottomCandidates = listOf(
                        naturalBottomY,
                        (naturalBottomY + laneStepDpVal).coerceAtMost(maxBottomY),
                        (naturalBottomY + laneStepDpVal * 2f).coerceAtMost(maxBottomY)
                    ).distinct()

                    var chosenBottomY: Float? = null
                    for (yTry in bottomCandidates) {
                        val box = PlacedLabelBox(
                            leftPx = bar.xPx - bottomHalfW,
                            rightPx = bar.xPx + bottomHalfW,
                            topDp = yTry,
                            bottomDp = yTry + labelHeightDpVal
                        )
                        if (placedBottom.none { overlaps(it, box) }) {
                            placedBottom.add(box)
                            chosenBottomY = yTry
                            break
                        }
                    }
                    resolvedBottomY[bar.key] = chosenBottomY
                }
            }

            // Render lower-priority bars behind higher-priority bars
            candidates.sortedBy { it.priority }.forEach { bar ->
                TimelineBarNode(
                    topLabel = if (resolvedTopY[bar.key] != null) bar.topLabel else null,
                    topLabelYDp = (resolvedTopY[bar.key] ?: 0f).dp,
                    bottomLabel = if (resolvedBottomY[bar.key] != null) bar.bottomLabel else null,
                    bottomLabelYDp = (resolvedBottomY[bar.key] ?: 0f).dp,
                    emphasis = bar.emphasis,
                    scaleYFactor = bar.scaleYFactor,
                    alphaFactor = (bar.baseAlpha * bar.edgeAlpha).coerceIn(0f, 1f),
                    blurDp = bar.blurDp,
                    centerXPx = bar.xPx,
                    halfContainerPx = halfBarContainerPx,
                    containerWidthDp = barContainerWidthDp,
                    timelineHeightDp = timelineHeightDp,
                    lineCenterYDp = lineCenterYDp,
                    barWidthDp = bar.barWidthDp,
                    barHeightDp = bar.barHeightDp,
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun TimelineBarNode(
    topLabel: String?,
    topLabelYDp: Dp,
    bottomLabel: String?,
    bottomLabelYDp: Dp,
    emphasis: Float,
    scaleYFactor: Float,
    alphaFactor: Float,
    blurDp: Dp,
    centerXPx: Float,
    halfContainerPx: Float,
    containerWidthDp: Dp,
    timelineHeightDp: Dp,
    lineCenterYDp: Dp,
    barWidthDp: Dp,
    barHeightDp: Dp,
    palette: TrackPalette
) {
    val cornerDp = lerp(3.5.dp.value, 5.dp.value, emphasis).dp
    val barColor: Color = lerp(palette.barSecondary, palette.barPrimary, emphasis)
    val barTopDp = lineCenterYDp - (barHeightDp / 2)
    val labelHeightDp = 14.dp

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (centerXPx - halfContainerPx).roundToInt(),
                    y = 0
                )
            }
            .width(containerWidthDp)
            .height(timelineHeightDp)
            .then(
                if (blurDp > 0.1.dp) {
                    Modifier.blur(
                        radius = blurDp,
                        edgeTreatment = BlurredEdgeTreatment.Unbounded
                    )
                } else {
                    Modifier
                }
            )
            .alpha(alphaFactor)
    ) {
        if (topLabel != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = topLabelYDp)
                    .height(labelHeightDp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = topLabel,
                    fontSize = if (emphasis > 0.5f) 10.5.sp else 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (emphasis > 0.5f) FontWeight.Medium else FontWeight.Normal,
                    color = palette.dateLabel,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Opaque bold vertical bar intersecting the horizontal track line cleanly
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = barTopDp)
                .width(barWidthDp)
                .height(barHeightDp)
                .graphicsLayer {
                    scaleY = scaleYFactor.coerceAtLeast(0.01f)
                }
                .clip(RoundedCornerShape(cornerDp))
                .background(barColor)
        )

        if (bottomLabel != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = bottomLabelYDp)
                    .height(labelHeightDp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bottomLabel,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    fontWeight = if (emphasis > 0.5f) FontWeight.Medium else FontWeight.Normal,
                    color = palette.dateLabel,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
