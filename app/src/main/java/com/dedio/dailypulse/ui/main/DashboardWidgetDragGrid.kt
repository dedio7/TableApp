package com.dedio.dailypulse.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.dailypulse.settings.WidgetOrderLogic
import com.dedio.dailypulse.settings.WidgetReorderDraft
import com.dedio.dailypulse.ui.i18n.Strings
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.math.roundToInt

private val DragAccent = Color(0xFFB388FF)
private val DragCard = Color(0xFF111827)
private val HeaderBackground = Color(0xEE121827)
private val EnabledStatus = Color(0xFF9BE7B0)
private val DisabledStatus = Color(0xFFFFCF85)
private val HeaderHeight = 56.dp

@Composable
internal fun DashboardWidgetDragGrid(
    modifier: Modifier,
    draft: WidgetReorderDraft,
    language: String,
    columns: Int,
    strings: Strings,
    onOrderChanged: (List<String>) -> Unit,
    onToggleWidget: (String) -> Unit,
    renderWidget: @Composable (String) -> Unit,
) {
    // Order changes only on drop: keeping the grid layout fixed avoids scroll re-anchoring during drag.
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dropTargetId by remember { mutableStateOf<String?>(null) }
    var targetIndex by remember { mutableIntStateOf(0) }
    var pointerRoot by remember { mutableStateOf(Offset.Zero) }
    var gridRoot by remember { mutableStateOf(Offset.Zero) }
    var gridWidthPx by remember { mutableFloatStateOf(0f) }
    var gridHeightPx by remember { mutableFloatStateOf(0f) }
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val edgePx = with(density) { 64.dp.toPx() }
    val handleCenterPx = with(density) { 24.dp.toPx() }
    val haptics = LocalHapticFeedback.current

    val latestDragging by rememberUpdatedState(draggingId)
    val latestPointer by rememberUpdatedState(pointerRoot)
    val latestGridRoot by rememberUpdatedState(gridRoot)
    val latestGridHeight by rememberUpdatedState(gridHeightPx)

    fun updateTarget(pointer: Offset) {
        val activeId = draggingId ?: return
        val activeHeightPx = with(density) { widgetSlotHeight(activeId).toPx() }
        val cellWidthPx = with(density) {
            (gridWidthPx - 16.dp.toPx() - 10.dp.toPx() * (columns.coerceAtLeast(1) - 1)) / columns.coerceAtLeast(1)
        }
        // Pointer sits on the handle; compare the dragged card's center against visible card centers.
        val cardCenter = pointer + Offset(
            (cellWidthPx / 2f) - handleCenterPx,
            (activeHeightPx / 2f) - handleCenterPx,
        )
        val local = cardCenter - gridRoot
        val remainingIds = draft.order.filterNot { it == activeId }
        val nearest = gridState.layoutInfo.visibleItemsInfo
            .filter { (it.key as? String)?.removePrefix("widget:") != activeId }
            .minByOrNull { item ->
                val dx = (item.offset.x + item.size.width / 2f) - local.x
                val dy = (item.offset.y + item.size.height / 2f) - local.y
                dx * dx + dy * dy
            } ?: return
        val widgetId = (nearest.key as? String)?.removePrefix("widget:") ?: return
        val indexInRemaining = remainingIds.indexOf(widgetId)
        if (indexInRemaining < 0) return
        val targetCenterY = nearest.offset.y + nearest.size.height / 2f
        val targetCenterX = nearest.offset.x + nearest.size.width / 2f
        val insertAfter = local.y > targetCenterY ||
            (kotlin.math.abs(local.y - targetCenterY) < nearest.size.height / 2f && local.x > targetCenterX)
        val nextIndex = (indexInRemaining + if (insertAfter) 1 else 0).coerceIn(0, remainingIds.size)
        if (nextIndex != targetIndex || widgetId != dropTargetId) {
            targetIndex = nextIndex
            dropTargetId = widgetId
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    BoxWithConstraints(
        modifier = modifier.onGloballyPositioned { coordinates ->
            gridRoot = coordinates.positionInRoot()
            gridWidthPx = coordinates.size.width.toFloat()
            gridHeightPx = coordinates.size.height.toFloat()
        },
    ) {
        val cellSpacing = 10.dp
        val horizontalPadding = 8.dp
        val maxGridWidth = this@BoxWithConstraints.maxWidth
        val cellWidth = (maxGridWidth - horizontalPadding * 2 - cellSpacing * (columns - 1)) / columns
        val latestUpdateTarget by rememberUpdatedState { updateTarget(latestPointer) }

        // Autoscroll while dragging near the grid edges so off-screen cards stay reachable.
        LaunchedEffect(draggingId) {
            while (latestDragging != null) {
                val localY = latestPointer.y - latestGridRoot.y
                val scrollStep = when {
                    localY < edgePx -> -22f
                    localY > latestGridHeight - edgePx -> 22f
                    else -> 0f
                }
                if (scrollStep != 0f) {
                    gridState.scrollBy(scrollStep)
                    latestUpdateTarget()
                }
                delay(16.milliseconds)
            }
        }

        if (draft.allDisabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x33FFFFFF))
                    .border(1.dp, DragAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.widgetReorderAllOff,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns.coerceAtLeast(1)),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = if (draft.allDisabled) 64.dp else 8.dp,
                bottom = 8.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(cellSpacing),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = draft.order,
                key = { widgetId -> "widget:$widgetId" },
            ) { widgetId ->
                DragWidgetTile(
                    widgetId = widgetId,
                    enabled = widgetId in draft.enabledIds,
                    isDragging = widgetId == draggingId,
                    isDropTarget = widgetId == dropTargetId && widgetId != draggingId,
                    height = widgetSlotHeight(widgetId),
                    language = language,
                    strings = strings,
                    onStart = { point ->
                        draggingId = widgetId
                        targetIndex = draft.order.indexOf(widgetId).coerceAtLeast(0)
                        dropTargetId = null
                        pointerRoot = point
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onMove = { point ->
                        pointerRoot = point
                        updateTarget(point)
                    },
                    onEnd = { commit ->
                        if (commit) {
                            val activeId = draggingId
                            if (activeId != null) {
                                val moved = WidgetOrderLogic.move(draft.order, activeId, targetIndex)
                                if (moved != draft.order) onOrderChanged(moved)
                            }
                        }
                        draggingId = null
                        dropTargetId = null
                    },
                    onToggle = { onToggleWidget(widgetId) },
                    renderWidget = renderWidget,
                )
            }
        }

        draggingId?.let { activeId ->
            val pointer = pointerRoot - gridRoot
            val activeHeight = widgetSlotHeight(activeId)
            val activeEnabled = activeId in draft.enabledIds
            val activeLabel = widgetLabel(activeId, language)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (pointer.x - handleCenterPx).roundToInt(),
                            y = (pointer.y - handleCenterPx).roundToInt(),
                        )
                    }
                    .width(cellWidth)
                    .height(activeHeight)
                    .scale(1.035f)
                    .shadow(18.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (activeEnabled) DragCard else DragCard.copy(alpha = 0.8f))
                    .border(3.dp, DragAccent, RoundedCornerShape(16.dp)),
            ) {
                Box(Modifier.fillMaxSize().padding(top = HeaderHeight).clip(RoundedCornerShape(12.dp))) {
                    if (activeEnabled) {
                        renderWidget(activeId)
                    } else {
                        GhostWidgetBody(activeLabel, strings.widgetReorderInactive)
                    }
                }
                DragCardHeader(
                    label = activeLabel,
                    enabled = activeEnabled,
                    strings = strings,
                    modifier = Modifier.size(48.dp),
                    onToggle = null,
                )
            }
        }
    }
}

@Composable
private fun DragWidgetTile(
    widgetId: String,
    enabled: Boolean,
    isDragging: Boolean,
    isDropTarget: Boolean,
    height: Dp,
    language: String,
    strings: Strings,
    onStart: (Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onEnd: (Boolean) -> Unit,
    onToggle: () -> Unit,
    renderWidget: @Composable (String) -> Unit,
) {
    var handleRoot by remember(widgetId) { mutableStateOf(Offset.Zero) }
    val noInteraction = remember { MutableInteractionSource() }
    val label = widgetLabel(widgetId, language)
    val latestStart by rememberUpdatedState(onStart)
    val latestMove by rememberUpdatedState(onMove)
    val latestEnd by rememberUpdatedState(onEnd)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    isDragging -> DragAccent.copy(alpha = 0.13f)
                    enabled -> DragCard
                    else -> DragCard.copy(alpha = 0.62f)
                },
            )
            .border(
                if (isDragging || isDropTarget) 3.dp else 2.dp,
                when {
                    isDragging || isDropTarget -> DragAccent
                    enabled -> DragAccent.copy(alpha = 0.82f)
                    else -> Color.White.copy(alpha = 0.22f)
                },
                RoundedCornerShape(16.dp),
            ),
    ) {
        Box(Modifier.fillMaxSize().padding(top = HeaderHeight).clip(RoundedCornerShape(12.dp))) {
            if (isDragging) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.widgetReorderDropTarget,
                        color = Color.White,
                        fontSize = 17.sp,
                    )
                }
            } else if (enabled) {
                renderWidget(widgetId)
            } else {
                GhostWidgetBody(label, strings.widgetReorderInactive)
            }
        }
        if (!isDragging) {
            // Consume taps inside widget content while editing so underlying widgets do not react.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = noInteraction, indication = null) {},
            )
        }
        DragCardHeader(
            label = label,
            enabled = enabled,
            strings = strings,
            modifier = Modifier
                .size(48.dp)
                .onGloballyPositioned { handleRoot = it.positionInRoot() }
                .pointerInput(widgetId) {
                    detectDragGestures(
                        onDragStart = { local -> latestStart(handleRoot + local) },
                        onDragEnd = { latestEnd(true) },
                        onDragCancel = { latestEnd(false) },
                    ) { change, _ ->
                        change.consume()
                        latestMove(handleRoot + change.position)
                    }
                },
            onToggle = if (isDragging) null else onToggle,
        )
    }
}

@Composable
private fun BoxScope.DragCardHeader(
    label: String,
    enabled: Boolean,
    strings: Strings,
    modifier: Modifier,
    onToggle: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(HeaderHeight)
            .background(HeaderBackground)
            .padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = modifier.semantics { contentDescription = strings.widgetReorderInstruction },
            contentAlignment = Alignment.Center,
        ) {
            Text("⠿", color = Color.White, fontSize = 30.sp)
        }
        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = if (enabled) strings.widgetReorderActive else strings.widgetReorderInactive,
                color = if (enabled) EnabledStatus else DisabledStatus,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        val toggleDescription = (if (enabled) strings.widgetReorderToggleDisable else strings.widgetReorderToggleEnable)
            .format(label)
        val toggleModifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) Color(0x339BE7B0) else Color(0x33FFFFFF))
            .semantics { contentDescription = toggleDescription }
        if (onToggle != null) {
            IconButton(onClick = onToggle, modifier = toggleModifier) {
                EyeIcon(enabled = enabled)
            }
        } else {
            Box(modifier = toggleModifier, contentAlignment = Alignment.Center) {
                EyeIcon(enabled = enabled)
            }
        }
    }
}

@Composable
private fun GhostWidgetBody(label: String, status: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Text(
            text = status,
            color = DisabledStatus.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun EyeIcon(enabled: Boolean) {
    val strokeColor = if (enabled) EnabledStatus else DisabledStatus
    Canvas(modifier = Modifier.size(28.dp)) {
        val stroke = 2.dp.toPx()
        val style = Stroke(width = stroke, cap = StrokeCap.Round)
        drawArc(color = strokeColor, startAngle = 180f, sweepAngle = 180f, useCenter = false, size = size, style = style)
        drawArc(color = strokeColor, startAngle = 0f, sweepAngle = 180f, useCenter = false, size = size, style = style)
        drawCircle(color = strokeColor, radius = size.minDimension * 0.14f)
        if (!enabled) {
            drawLine(
                color = strokeColor,
                start = Offset(size.width * 0.12f, size.height * 0.88f),
                end = Offset(size.width * 0.88f, size.height * 0.12f),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

private fun widgetSlotHeight(widgetId: String): Dp = when (widgetId) {
    "WEATHER", "CALENDAR", "VISUAL_NEWS" -> 236.dp
    "DISCOVERY", "CRYPTO", "INSPIRATION", "ON_THIS_DAY" -> 210.dp
    "WORLD_CLOCK", "RADIO", "LYRICS" -> 180.dp
    else -> 164.dp
}

private fun widgetLabel(widgetId: String, language: String): String {
    val english = language == "EN"
    return when (widgetId) {
        "WORLD_CLOCK" -> if (english) "World clock" else "Orologio mondiale"
        "STATS" -> if (english) "Device stats" else "Stato dispositivo"
        "WEATHER" -> if (english) "Weather" else "Meteo"
        "CALENDAR" -> if (english) "Calendar" else "Calendario"
        "CRYPTO" -> "Crypto"
        "MEDIA" -> "Media"
        "TIMER" -> if (english) "Quick timer" else "Timer rapido"
        "INSPIRATION" -> if (english) "Daily quote" else "Citazione del giorno"
        "DISCOVERY" -> "Discovery"
        "ON_THIS_DAY" -> if (english) "On this day" else "Accadde oggi"
        "VISUAL_NEWS" -> if (english) "Visual news" else "Notizie visive"
        "COUNTDOWN" -> if (english) "Countdown" else "Conto alla rovescia"
        "RADIO" -> if (english) "Web radio" else "Web radio"
        "LYRICS" -> if (english) "Lyrics" else "Testi brani"
        else -> if (english) "Other widget" else "Altro widget"
    }
}
