package com.aila.quicktrack.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.aila.quicktrack.R
import com.aila.quicktrack.model.TrackAnalysis
import com.aila.quicktrack.model.TrackAnalyzer
import com.aila.quicktrack.model.TrackColorPreset
import com.aila.quicktrack.model.TrackItem
import com.aila.quicktrack.model.TrackPalette
import com.aila.quicktrack.model.resolvePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackCard(
    track: TrackItem,
    today: LocalDate,
    onRespond: () -> Unit,
    onEdit: () -> Unit,
    onUndoLast: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val palette = remember(track.colorKey, colorScheme) {
        TrackColorPreset.fromKey(track.colorKey).resolvePalette(colorScheme)
    }
    val analysis = remember(track.records, today) {
        TrackAnalyzer.analyze(track.records, today)
    }

    var menuExpanded by remember { mutableStateOf(false) }

    val statusText = when (val days = analysis.daysSinceLastResponse) {
        null -> stringResource(R.string.last_response_never)
        0L -> stringResource(R.string.last_response_today)
        else -> stringResource(R.string.last_response_days_ago, days)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = { menuExpanded = true }
                ),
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

                Spacer(modifier = Modifier.height(6.dp))

                TrackTimeline(
                    track = track,
                    analysis = analysis,
                    palette = palette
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
                            text = stringResource(R.string.action_respond),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.action_edit)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = null
                    )
                },
                onClick = {
                    menuExpanded = false
                    onEdit()
                }
            )
            if (track.records.isNotEmpty()) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.action_undo_last)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_undo),
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onUndoLast()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.action_delete)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = null
                    )
                },
                onClick = {
                    menuExpanded = false
                    onDelete()
                }
            )
        }
    }
}

private const val CENTER_X_FRACTION = 0.54f
private const val SLOT_SPACING_FRACTION = 0.23f

@Composable
private fun TrackTimeline(
    track: TrackItem,
    analysis: TrackAnalysis,
    palette: TrackPalette
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val historyCount = track.records.size
    val futureCount = analysis.upcomingEpochDays.size

    // Positive scrollSlots moves older history rightwards into view;
    // negative scrollSlots moves the 2nd upcoming bar leftwards into view.
    // Initial scrollSlots = 0f shows at most 4 bars: 3 history (-2, -1, 0) and 1 future (+1).
    val maxScrollSlots = (historyCount - 3).coerceAtLeast(0).toFloat()
    val minScrollSlots = -(futureCount - 1).coerceAtLeast(0).toFloat()

    val scrollSlots = remember(track.id) { Animatable(0f) }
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
        val previousFuture = prevFirstUpcoming
        prevRecordCount = historyCount
        prevFirstUpcoming = analysis.upcomingEpochDays.firstOrNull()

        if (added) {
            launch {
                scrollSlots.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                )
            }
            if (previousFuture != null) {
                vanishingUpcomingDay = previousFuture
                launch {
                    vanishingFutureAlpha.snapTo(1f)
                    vanishingFutureAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
                    vanishingUpcomingDay = null
                }
            }
            launch {
                shiftAnim.snapTo(1f)
                shiftAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                )
            }
            launch {
                newBarScale.snapTo(0f)
                newBarScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            if (analysis.upcomingEpochDays.isNotEmpty()) {
                launch {
                    futureReveal.snapTo(0f)
                    delay(240L)
                    futureReveal.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                    )
                }
            }
        } else {
            val clamped = scrollSlots.value.coerceIn(minScrollSlots, maxScrollSlots)
            if (clamped != scrollSlots.value) {
                scrollSlots.animateTo(clamped, tween(200))
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
            .clipToBounds()
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val centerX = widthPx * CENTER_X_FRACTION
        val slotSpacingPx = (widthPx * SLOT_SPACING_FRACTION).coerceAtLeast(1f)
        val lineCenterYDp = 58.dp
        val lineHeightDp = 8.dp
        val barContainerWidthDp = 56.dp
        val halfBarContainerPx = with(density) { (barContainerWidthDp / 2).toPx() }

        val currentMinScroll by rememberUpdatedState(minScrollSlots)
        val currentMaxScroll by rememberUpdatedState(maxScrollSlots)
        val currentSlotSpacing by rememberUpdatedState(slotSpacingPx)

        val draggableState = rememberDraggableState { deltaPx ->
            val next = scrollSlots.value + (deltaPx / currentSlotSpacing)
            val overscrollMin = currentMinScroll - 0.18f
            val overscrollMax = currentMaxScroll + 0.18f
            scope.launch {
                scrollSlots.snapTo(next.coerceIn(overscrollMin, overscrollMax))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = maxScrollSlots > 0f || minScrollSlots < 0f,
                    onDragStopped = {
                        val target = scrollSlots.value.coerceIn(minScrollSlots, maxScrollSlots)
                        scope.launch {
                            scrollSlots.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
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
            val currentScroll = scrollSlots.value

            // History bars (oldest -> newest)
            track.records.forEachIndexed { index, record ->
                val isLatest = index == latestIndex
                val isJustDemoted = index == latestIndex - 1 && currentShift > 0f

                val baseSlot = (index - latestIndex).toFloat()
                val visualSlot = if (isLatest) {
                    currentScroll
                } else {
                    baseSlot + currentShift + currentScroll
                }
                val xPx = centerX + visualSlot * slotSpacingPx

                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    val emphasis = when {
                        isLatest -> 1f
                        isJustDemoted -> currentShift
                        else -> 0f
                    }
                    val scale = if (isLatest) newBarScale.value else 1f

                    TimelineBarNode(
                        dateText = TrackAnalyzer.formatShortDate(record.epochDay),
                        emphasis = emphasis,
                        scaleYFactor = scale,
                        alphaFactor = scale.coerceIn(0f, 1f),
                        centerXPx = xPx,
                        halfContainerPx = halfBarContainerPx,
                        containerWidthDp = barContainerWidthDp,
                        lineCenterYDp = lineCenterYDp,
                        palette = palette
                    )
                }
            }

            // Old future bar vanishing when the user responds
            val vanishingDay = vanishingUpcomingDay
            if (vanishingDay != null && vanishingFutureAlpha.value > 0.01f) {
                val vanishSlot = 1f + currentScroll
                val xPx = centerX + vanishSlot * slotSpacingPx
                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    TimelineBarNode(
                        dateText = TrackAnalyzer.formatShortDate(vanishingDay),
                        emphasis = 0f,
                        scaleYFactor = vanishingFutureAlpha.value,
                        alphaFactor = vanishingFutureAlpha.value,
                        centerXPx = xPx,
                        halfContainerPx = halfBarContainerPx,
                        containerWidthDp = barContainerWidthDp,
                        lineCenterYDp = lineCenterYDp,
                        palette = palette
                    )
                }
            }

            // Upcoming predicted bars (up to 2), same size & lighter color as left history bars
            analysis.upcomingEpochDays.forEachIndexed { futureIdx, epochDay ->
                val visualSlot = (futureIdx + 1).toFloat() + currentScroll
                val xPx = centerX + visualSlot * slotSpacingPx
                if (xPx >= -halfBarContainerPx && xPx <= widthPx + halfBarContainerPx) {
                    val reveal = futureReveal.value
                    TimelineBarNode(
                        dateText = TrackAnalyzer.formatShortDate(epochDay),
                        emphasis = 0f,
                        scaleYFactor = lerp(0.65f, 1f, reveal),
                        alphaFactor = reveal,
                        centerXPx = xPx,
                        halfContainerPx = halfBarContainerPx,
                        containerWidthDp = barContainerWidthDp,
                        lineCenterYDp = lineCenterYDp,
                        palette = palette
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineBarNode(
    dateText: String,
    emphasis: Float,
    scaleYFactor: Float,
    alphaFactor: Float,
    centerXPx: Float,
    halfContainerPx: Float,
    containerWidthDp: androidx.compose.ui.unit.Dp,
    lineCenterYDp: androidx.compose.ui.unit.Dp,
    palette: TrackPalette
) {
    val barWidthDp = lerp(9.dp.value, 16.dp.value, emphasis).dp
    val barHeightDp = lerp(42.dp.value, 62.dp.value, emphasis).dp
    val cornerDp = lerp(3.dp.value, 4.dp.value, emphasis).dp
    val barColor: Color = lerp(palette.barSecondary, palette.barPrimary, emphasis)

    val barTopDp = lineCenterYDp - (barHeightDp / 2)
    val labelHeightDp = 16.dp
    val labelTopDp = (barTopDp - labelHeightDp - 3.dp).coerceAtLeast(0.dp)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (centerXPx - halfContainerPx).roundToInt(),
                    y = 0
                )
            }
            .width(containerWidthDp)
            .height(98.dp)
            .alpha(alphaFactor)
    ) {
        // Gray date label above the bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = labelTopDp)
                .height(labelHeightDp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = dateText,
                fontSize = if (emphasis > 0.5f) 11.sp else 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (emphasis > 0.5f) FontWeight.Medium else FontWeight.Normal,
                color = palette.dateLabel,
                maxLines = 1
            )
        }

        // Vertical bar intersecting the horizontal track line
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
    }
}
