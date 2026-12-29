package com.dedio.dailypulse.calendar

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.dailypulse.settings.DisplayDensity
import com.dedio.dailypulse.ui.i18n.LocalStrings
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.minutes

@Composable
fun CalendarWidget(
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    language: String = "IT",
    density: DisplayDensity = DisplayDensity.COMFORTABLE,
) {
    val strings = LocalStrings.current
    var refreshKey by remember { mutableIntStateOf(0) }
    val state = rememberCalendarEvents(refreshKey = refreshKey)
    var detailsOpen by remember { mutableStateOf(value = false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val readPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) refreshKey++
    }

    LaunchedEffect(state.status) {
        if (state.status == CalendarStatus.HAS_EVENTS) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1.minutes)
            }
        }
    }

    val scale = density.scaleFactor
    val cardBg = Color.Black.copy(alpha = 0.35f)

    if (state.status == CalendarStatus.PERMISSION_DENIED) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(1.dp, textColor.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = strings.agendaPermissionExplanation,
                color = textColor.copy(alpha = 0.78f),
                fontSize = (12 * scale).sp,
                textAlign = TextAlign.Center,
                lineHeight = (17 * scale).sp,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(textColor.copy(alpha = 0.14f))
                    .clickable { readPermissionLauncher.launch(Manifest.permission.READ_CALENDAR) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.agendaGrantReadPermission,
                    color = textColor,
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        return
    }

    Box {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .clickable { detailsOpen = true }
                .padding(if (density == DisplayDensity.LARGE) 16.dp else 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.todayLabel.uppercase(),
                    color = textColor.copy(alpha = 0.65f),
                    fontSize = (11 * scale).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (state.status) {
                CalendarStatus.NO_CALENDARS -> {
                    Text(
                        text = strings.agendaNoCalendars,
                        color = textColor.copy(alpha = 0.7f),
                        fontSize = (13 * scale).sp,
                    )
                }
                CalendarStatus.EMPTY_CALENDAR -> {
                    Text(
                        text = strings.agendaEmptyCalendar,
                        color = textColor.copy(alpha = 0.7f),
                        fontSize = (13 * scale).sp,
                    )
                }
                CalendarStatus.NO_EVENTS_TODAY -> {
                    Text(
                        text = strings.agendaNoEventsToday,
                        color = textColor.copy(alpha = 0.75f),
                        fontSize = (13 * scale).sp,
                    )
                }
                CalendarStatus.HAS_EVENTS -> {
                    val summary = remember(state.events, nowMs) {
                        CalendarAgendaLogic.selectAgendaSummary(state.events, nowMs)
                    }
                    val next = summary.nextEvent
                    if (next == null) {
                        Text(
                            text = strings.agendaNoEventsToday,
                            color = textColor.copy(alpha = 0.75f),
                            fontSize = (13 * scale).sp,
                        )
                    } else {
                        val countdown = CalendarAgendaLogic.formatEventCountdown(
                            startMillis = next.startTime,
                            endMillis = next.endTime,
                            nowMillis = nowMs,
                            isAllDay = next.isAllDay,
                            language = language,
                        )
                        // Prominent Next Event hero card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(next.color.copy(alpha = 0.14f))
                                .border(1.dp, next.color.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(next.color)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = strings.agendaNextLabel,
                                        color = next.color,
                                        fontSize = (10 * scale).sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp,
                                    )
                                    Text(
                                        text = countdown,
                                        color = textColor,
                                        fontSize = (11 * scale).sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(textColor.copy(alpha = 0.12f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = next.title,
                                    color = textColor,
                                    fontSize = (16 * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (next.isAllDay) countdown else next.time,
                                    color = textColor.copy(alpha = 0.7f),
                                    fontSize = (12 * scale).sp,
                                )
                            }
                        }

                        if (summary.upcomingEvents.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.agendaLaterLabel,
                                color = textColor.copy(alpha = 0.5f),
                                fontSize = (10 * scale).sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            summary.upcomingEvents.forEach { event ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 3.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp, 16.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(event.color)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (event.isAllDay) "—" else event.time.substringBefore(" "),
                                        color = textColor.copy(alpha = 0.65f),
                                        fontSize = (12 * scale).sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = event.title,
                                        color = textColor.copy(alpha = 0.9f),
                                        fontSize = (13 * scale).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        CalendarDetailsPanel(
            visible = detailsOpen,
            onDismiss = { detailsOpen = false },
        )
    }
}
