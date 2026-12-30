package com.dedio.dailypulse.ui.main

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dedio.dailypulse.settings.AppSettings
import com.dedio.dailypulse.settings.WidgetOrderLogic
import com.dedio.dailypulse.ui.i18n.Strings
import kotlin.math.abs
import kotlinx.coroutines.delay

private val ReorderAccent = Color(0xFFB388FF)
private val ReorderBackground = Color(0xFF101626)
private val ReorderCardBackground = Color(0xFF1B2437)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetReorderScreen(
    initialOrder: List<String>,
    enabledWidgetIds: Set<String>,
    language: String,
    strings: Strings,
    onDone: (List<String>) -> Unit,
    onCancel: () -> Unit,
) {
    val normalizedOrder = remember(initialOrder) {
        WidgetOrderLogic.merge(initialOrder, AppSettings.DEFAULT_WIDGET_ORDER)
    }
    var order by remember(normalizedOrder) { mutableStateOf(normalizedOrder) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dropTargetId by remember { mutableStateOf<String?>(null) }
    var pointerY by remember { mutableFloatStateOf(0f) }
    var listTopY by remember { mutableFloatStateOf(0f) }
    var listBottomY by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val edgeSizePx = with(density) { 56.dp.toPx() }
    val haptic = LocalHapticFeedback.current

    fun moveAtPointer() {
        val activeId = draggingId ?: return
        val candidate = listState.layoutInfo.visibleItemsInfo
            .mapNotNull { item ->
                val candidateId = item.key as? String ?: return@mapNotNull null
                if (candidateId == activeId) return@mapNotNull null
                val centerY = listTopY + item.offset + item.size / 2f
                candidateId to abs(centerY - pointerY)
            }
            .minByOrNull { it.second }
            ?.first ?: return
        val targetIndex = order.indexOf(candidate)
        if (targetIndex >= 0) {
            val nextOrder = WidgetOrderLogic.move(order, activeId, targetIndex)
            if (nextOrder != order) {
                order = nextOrder
                dropTargetId = candidate
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            }
        }
    }

    val latestDraggingId by rememberUpdatedState(draggingId)
    val latestPointerY by rememberUpdatedState(pointerY)
    val latestListTopY by rememberUpdatedState(listTopY)
    val latestListBottomY by rememberUpdatedState(listBottomY)
    val latestMoveAtPointer by rememberUpdatedState { moveAtPointer() }

    LaunchedEffect(draggingId) {
        while (latestDraggingId != null) {
            val edge = when {
                latestPointerY < latestListTopY + edgeSizePx -> -18f
                latestPointerY > latestListBottomY - edgeSizePx -> 18f
                else -> 0f
            }
            if (edge != 0f) {
                listState.scrollBy(edge)
                latestMoveAtPointer()
            }
            delay(16)
        }
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(ReorderBackground),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.widgetReorderTitle,
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(strings.widgetReorderCancel, color = Color.White, fontSize = 16.sp)
                    }
                }
                Text(
                    text = strings.widgetReorderInstruction,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(bottom = 12.dp),
                )

                LazyColumn(
                    state = listState,
                    userScrollEnabled = draggingId == null,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            listTopY = coordinates.positionInRoot().y
                            listBottomY = listTopY + coordinates.size.height
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(order, key = { it }) { widgetId ->
                        val enabled = widgetId in enabledWidgetIds
                        val isDragging = widgetId == draggingId
                        val isDropTarget = widgetId == dropTargetId && draggingId != null
                        var handleTopY by remember(widgetId) { mutableFloatStateOf(0f) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(78.dp)
                                .shadow(if (isDragging) 14.dp else 2.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDropTarget) Color(0xFF302448) else ReorderCardBackground)
                                .border(
                                    width = if (isDragging || isDropTarget) 2.dp else 1.dp,
                                    color = if (isDragging || isDropTarget) ReorderAccent else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .animateItemPlacement(tween(160))
                                .alpha(if (enabled) 1f else 0.62f)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ReorderAccent.copy(alpha = if (isDragging) 0.34f else 0.16f))
                                    .onGloballyPositioned { handleTopY = it.positionInRoot().y }
                                    .pointerInput(widgetId) {
                                        detectDragGestures(
                                            onDragStart = { position ->
                                                draggingId = widgetId
                                                dropTargetId = widgetId
                                                pointerY = handleTopY + position.y
                                            },
                                            onDragEnd = {
                                                draggingId = null
                                                dropTargetId = null
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dropTargetId = null
                                            },
                                        ) { change, _ ->
                                            change.consume()
                                            pointerY = handleTopY + change.position.y
                                            moveAtPointer()
                                        }
                                    }
                                    .semantics { contentDescription = strings.widgetReorderInstruction },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("⠿", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                Text(
                                    text = widgetLabel(widgetId, language),
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (enabled) strings.widgetReorderActive else strings.widgetReorderInactive,
                                    color = if (enabled) Color(0xFF9BE7B0) else Color(0xFFFFCF85),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                if (isDropTarget) {
                                    Text(
                                        text = strings.widgetReorderDropTarget,
                                        color = Color(0xFFD8BFFF),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { order = WidgetOrderLogic.move(order, widgetId, order.indexOf(widgetId) - 1) },
                                enabled = order.indexOf(widgetId) > 0 && draggingId == null,
                                modifier = Modifier.size(48.dp).semantics { contentDescription = strings.dashboardMoveUpLabel },
                            ) { Text("↑", color = Color.White, fontSize = 20.sp) }
                            IconButton(
                                onClick = { order = WidgetOrderLogic.move(order, widgetId, order.indexOf(widgetId) + 1) },
                                enabled = order.indexOf(widgetId) < order.lastIndex && draggingId == null,
                                modifier = Modifier.size(48.dp).semantics { contentDescription = strings.dashboardMoveDownLabel },
                            ) { Text("↓", color = Color.White, fontSize = 20.sp) }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        Text(strings.widgetReorderCancel, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onDone(WidgetOrderLogic.merge(order, AppSettings.DEFAULT_WIDGET_ORDER)) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ReorderAccent, contentColor = Color(0xFF171020)),
                        enabled = draggingId == null,
                    ) {
                        Text(strings.widgetReorderDone, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun widgetLabel(widgetId: String, language: String): String {
    val english = language == "EN"
    return when (widgetId) {
        "WORLD_CLOCK" -> if (english) "World clock" else "Orologio mondiale"
        "STATS" -> if (english) "Device stats" else "Stato dispositivo"
        "WEATHER" -> if (english) "Weather" else "Meteo"
        "CALENDAR" -> if (english) "Calendar" else "Calendario"
        "CRYPTO" -> "Crypto"
        "MEDIA" -> if (english) "Media" else "Media"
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
