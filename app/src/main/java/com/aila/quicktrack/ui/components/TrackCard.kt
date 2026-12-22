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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.aila.quicktrack.ui.i18n.LocalAppStrings
import com.aila.quicktrack.ui.theme.LocalAnimationSpeed
import com.aila.quicktrack.ui.theme.LocalIsDarkTheme
import com.aila.quicktrack.ui.theme.LocalTimelineConfig
import com.aila.quicktrack.ui.theme.TimelineDisplayConfig
import com.aila.quicktrack.ui.util.DeviceHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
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
    val timelineHeightDp = if (showBottomTime) 114.dp else 98.dp
    val lineCenterYDp = 58.dp

    val positions = remember(track.records, analysis.upcomingEpochDays) {
        TimelineLayoutCalculator.computePositions(
            records = track.records,
            upcomingEpochDays = analysis.upcomingEpochDays
        )
    }

    val scrollUnits = remember(track.id) { Animatable(0f) }
    val shiftAnim = remember(track.id) { Animatable(0f) }
    val newBarScale = remember(track.id) { Animatable(1f) }
    val futureReveal = remember(track.id) { Animatable(1f) }
    val vanishingFutureAlpha = remember(track.id) { Animatable(0f) }

    var prevRecordCount by remember(track.id) { mutableIntStateOf(historyCount) }
    var prevFirstUpcoming by remember(track.id) {
        mutableStateOf(analysis.upcomingEpochDays.firstOrNull())
    }
    var vanishingUpcomingDay by remember(track.id) { mutableStateOf<Long?>(null) }

    LaunchedEffect(historyCount, track.records.lastOrNull()?.id) {
        val added = historyCount > prevRecordCount
        val removed = historyCount < prevRecordCount
        val previousFuture = prevFirstUpcoming
        prevRecordCount = historyCount
        prevFirstUpcoming = analysis.upcomingEpochDays.firstOrNull()

        if (added) {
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
                shiftAnim.snapTo(1f)
                shiftAnim.animateTo(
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
            launch {
                scrollUnits.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = AnimationSpeedConfig.scaledDuration(260, animSpeed),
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

        // Anchor the latest response bar near center for brand-new tracks,
        // and position cleanly for 5 / 7 / 9 visible bars (leaving 1 future bar on right)
        // once history accumulates or predictions appear.
        val centerX = when {
            historyCount <= 1 && futureCount == 0 -> widthPx * 0.50f
            historyCount == 2 && futureCount == 0 -> widthPx * 0.58f
            futureCount > 0 -> widthPx - (1.5f * unitSlotPx)
            else -> widthPx - (0.85f * unitSlotPx)
        }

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
        val barContainerWidthDp = when {
            showBottomTime -> 66.dp
            config.barDensity == BarDensity.DENSE -> 46.dp
            else -> 54.dp
        }
        val halfBarContainerPx = with(density) { (barContainerWidthDp / 2).toPx() }

        val focalBarWidthDp = when (config.barDensity) {
            BarDensity.SPARSE -> 15.dp
            BarDensity.DEFAULT -> 13.dp
            BarDensity.DENSE -> 11.dp
        }
        val secondaryBarWidthDp = when (config.barDensity) {
            BarDensity.SPARSE -> 9.dp
            BarDensity.DEFAULT -> 8.dp
            BarDensity.DENSE -> 7.dp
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
            val currentShift = shiftAnim.value
            val currentScroll = scrollUnits.value
            val latestGapUnits = if (positions.historyPositions.size >= 2) {
                -positions.historyPositions[latestIndex - 1]
            } else {
                1f
            }

            // History bars (oldest -> newest)
            track.records.forEachIndexed { index, record ->
                val isLatest = index == latestIndex
                val isJustDemoted = index == latestIndex - 1 && currentShift > 0f

                val basePos = positions.historyPositions.getOrElse(index) { 0f }
                val visualPos = if (isLatest) {
                    currentScroll
                } else {
                    basePos + (latestGapUnits * currentShift) + currentScroll
                }
                val xPx = centerX + visualPos * unitSlotPx

                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    val emphasis = when {
                        isLatest -> 1f
                        isJustDemoted -> currentShift
                        else -> 0f
                    }
                    val scale = if (isLatest) newBarScale.value else 1f
                    val topLabel = TimelineTimeFormatter.formatTopLabel(
                        epochDay = record.epochDay,
                        unit = config.minTimeUnit
                    )
                    val bottomLabel = TimelineTimeFormatter.formatBottomLabel(
                        timestampMillis = record.timestampMillis,
                        unit = config.minTimeUnit,
                        timeFormatMode = config.timeFormatMode,
                        language = config.language
                    )

                    TimelineBarNode(
                        topLabel = topLabel,
                        bottomLabel = bottomLabel,
                        emphasis = emphasis,
                        scaleYFactor = scale,
                        alphaFactor = scale.coerceIn(0f, 1f),
                        centerXPx = xPx,
                        halfContainerPx = halfBarContainerPx,
                        containerWidthDp = barContainerWidthDp,
                        timelineHeightDp = timelineHeightDp,
                        lineCenterYDp = lineCenterYDp,
                        focalBarWidthDp = focalBarWidthDp,
                        secondaryBarWidthDp = secondaryBarWidthDp,
                        palette = palette
                    )
                }
            }

            // Old future bar vanishing when the user responds
            val vanishingDay = vanishingUpcomingDay
            if (vanishingDay != null && vanishingFutureAlpha.value > 0.01f) {
                val vanishPos = (positions.futurePositions.firstOrNull() ?: 1f) + currentScroll
                val xPx = centerX + vanishPos * unitSlotPx
                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    TimelineBarNode(
                        topLabel = TimelineTimeFormatter.formatTopLabel(
                            epochDay = vanishingDay,
                            unit = config.minTimeUnit
                        ),
                        bottomLabel = null,
                        emphasis = 0f,
                        scaleYFactor = vanishingFutureAlpha.value,
                        alphaFactor = vanishingFutureAlpha.value,
                        centerXPx = xPx,
                        halfContainerPx = halfBarContainerPx,
                        containerWidthDp = barContainerWidthDp,
                        timelineHeightDp = timelineHeightDp,
                        lineCenterYDp = lineCenterYDp,
                        focalBarWidthDp = focalBarWidthDp,
                        secondaryBarWidthDp = secondaryBarWidthDp,
                        palette = palette
                    )
                }
            }

            // Upcoming predicted bars (up to 2), opaque solid color matching past bars
            analysis.upcomingEpochDays.forEachIndexed { futureIdx, epochDay ->
                val basePos = positions.futurePositions.getOrElse(futureIdx) { (futureIdx + 1).toFloat() }
                val visualPos = basePos + currentScroll
                val xPx = centerX + visualPos * unitSlotPx
                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    val reveal = futureReveal.value
                    TimelineBarNode(
                        topLabel = TimelineTimeFormatter.formatTopLabel(
                            epochDay = epochDay,
                            unit = config.minTimeUnit
                        ),
                        bottomLabel = null,
                        emphasis = 0f,
                        scaleYFactor = lerp(0.65f, 1f, reveal),
                        alphaFactor = reveal,
                        centerXPx = xPx,
                        halfContainerPx = halfBarContainerPx,
                        containerWidthDp = barContainerWidthDp,
                        timelineHeightDp = timelineHeightDp,
                        lineCenterYDp = lineCenterYDp,
                        focalBarWidthDp = focalBarWidthDp,
                        secondaryBarWidthDp = secondaryBarWidthDp,
                        palette = palette
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineBarNode(
    topLabel: String,
    bottomLabel: String?,
    emphasis: Float,
    scaleYFactor: Float,
    alphaFactor: Float,
    centerXPx: Float,
    halfContainerPx: Float,
    containerWidthDp: Dp,
    timelineHeightDp: Dp,
    lineCenterYDp: Dp,
    focalBarWidthDp: Dp,
    secondaryBarWidthDp: Dp,
    palette: TrackPalette
) {
    val barWidthDp = lerp(secondaryBarWidthDp.value, focalBarWidthDp.value, emphasis).dp
    val barHeightDp = lerp(42.dp.value, 60.dp.value, emphasis).dp
    val cornerDp = lerp(3.dp.value, 4.dp.value, emphasis).dp
    val barColor: Color = lerp(palette.barSecondary, palette.barPrimary, emphasis)

    val barTopDp = lineCenterYDp - (barHeightDp / 2)
    val barBottomDp = barTopDp + barHeightDp
    val labelHeightDp = 16.dp
    val topLabelTopDp = (barTopDp - labelHeightDp - 3.dp).coerceAtLeast(0.dp)
    val bottomLabelTopDp = (barBottomDp + 3.dp).coerceAtMost(timelineHeightDp - labelHeightDp)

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
            .alpha(alphaFactor)
    ) {
        // Gray date/period label above the bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = topLabelTopDp)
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

        // Opaque vertical bar intersecting the horizontal track line cleanly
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

        // Optional gray time label below the bar (when MinTimeUnit < DAY)
        if (bottomLabel != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = bottomLabelTopDp)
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
