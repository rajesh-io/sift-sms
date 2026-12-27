package com.sift.sms.ui.screens.travel

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sift.sms.R
import com.sift.sms.data.repository.SmsRepository
import com.sift.sms.domain.travel.TravelParser
import com.sift.sms.domain.travel.TravelReminder
import com.sift.sms.domain.travel.TravelType
import com.sift.sms.ui.components.EmptyStateView
import com.sift.sms.ui.components.SettingsSectionHeader
import com.sift.sms.ui.theme.SiftSpacing
import com.sift.sms.ui.theme.SiftTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TravelUiState(
    val upcoming: List<TravelReminder> = emptyList(),
    val past: List<TravelReminder> = emptyList()
)

@HiltViewModel
class TravelRemindersViewModel @Inject constructor(
    repository: SmsRepository
) : ViewModel() {

    val uiState: StateFlow<TravelUiState> = repository.observeAllActiveMessages()
        .map { messages ->
            val now = System.currentTimeMillis() - (6 * 60 * 60 * 1000L) // Keep ongoing trips in Upcoming
            val reminders = messages.mapNotNull { msg ->
                TravelParser.parse(
                    messageId = msg.id,
                    threadId = msg.threadId,
                    body = msg.body,
                    messageTimestamp = msg.timestamp
                )
            }
            val (upcoming, past) = reminders.partition { (it.departureTimestamp ?: it.messageTimestamp) >= now }
            TravelUiState(
                upcoming = upcoming.sortedBy { it.departureTimestamp ?: it.messageTimestamp },
                past = past.sortedByDescending { it.departureTimestamp ?: it.messageTimestamp }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TravelUiState())
}

@Composable
fun TravelRemindersScreen(
    onBack: () -> Unit,
    onOpenConversation: (Long) -> Unit,
    viewModel: TravelRemindersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.travel_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = stringResource(R.string.travel_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = SiftTheme.colors.mutedText
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = SiftTheme.colors.hairline)

        if (state.upcoming.isEmpty() && state.past.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Luggage,
                title = stringResource(R.string.travel_empty_title),
                subtitle = stringResource(R.string.travel_empty_subtitle)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                if (state.upcoming.isNotEmpty()) {
                    item {
                        SettingsSectionHeader(
                            title = stringResource(R.string.travel_section_upcoming, state.upcoming.size)
                        )
                    }
                    items(state.upcoming, key = { "u_${it.messageId}" }) { reminder ->
                        TravelCard(
                            reminder = reminder,
                            onOpenSms = { onOpenConversation(reminder.threadId) },
                            onCopyPnr = { pnr -> clipboard.setText(AnnotatedString(pnr)) },
                            onAddToCalendar = {
                                val start = reminder.departureTimestamp ?: reminder.messageTimestamp
                                val intent = Intent(Intent.ACTION_INSERT).apply {
                                    data = CalendarContract.Events.CONTENT_URI
                                    putExtra(
                                        CalendarContract.Events.TITLE,
                                        buildString {
                                            append(reminder.title)
                                            if (reminder.route != null) append(" · ${reminder.route}")
                                        }
                                    )
                                    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                                    putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 2 * 60 * 60 * 1000L)
                                    putExtra(
                                        CalendarContract.Events.DESCRIPTION,
                                        buildString {
                                            if (reminder.pnr != null) append("PNR: ${reminder.pnr}\n\n")
                                            append(reminder.rawSnippet)
                                        }
                                    )
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }

                if (state.past.isNotEmpty()) {
                    item {
                        SettingsSectionHeader(
                            title = stringResource(R.string.travel_section_past, state.past.size)
                        )
                    }
                    items(state.past, key = { "p_${it.messageId}" }) { reminder ->
                        TravelCard(
                            reminder = reminder,
                            onOpenSms = { onOpenConversation(reminder.threadId) },
                            onCopyPnr = { pnr -> clipboard.setText(AnnotatedString(pnr)) },
                            onAddToCalendar = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TravelCard(
    reminder: TravelReminder,
    onOpenSms: () -> Unit,
    onCopyPnr: (String) -> Unit,
    onAddToCalendar: (() -> Unit)?
) {
    val icon = when (reminder.type) {
        TravelType.FLIGHT -> Icons.Rounded.Flight
        TravelType.TRAIN -> Icons.Rounded.Train
        TravelType.BUS -> Icons.Rounded.DirectionsBus
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SiftSpacing.md, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(0.8.dp, SiftTheme.colors.hairline, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenSms),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(SiftSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = reminder.type.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(SiftSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminder.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!reminder.route.isNullOrBlank()) {
                        Text(
                            text = reminder.route,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (reminder.departureTimestamp != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = TravelParser.formatDeparture(reminder.departureTimestamp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!reminder.pnr.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.clickable { onCopyPnr(reminder.pnr) },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(12.dp))
                            Text(
                                text = stringResource(R.string.travel_pnr_label, reminder.pnr),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                }
                if (onAddToCalendar != null && reminder.departureTimestamp != null) {
                    Surface(
                        modifier = Modifier.clickable(onClick = onAddToCalendar),
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.travel_add_to_calendar),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
