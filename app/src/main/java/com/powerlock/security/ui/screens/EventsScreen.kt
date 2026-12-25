package com.powerlock.security.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.powerlock.security.R
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.SecurityEvent
import com.powerlock.security.ui.components.GlassCard
import com.powerlock.security.ui.components.StatusPill
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.util.eventCodeTitle
import com.powerlock.security.ui.util.eventSeverityColor
import com.powerlock.security.ui.util.formatTimestamp
import com.powerlock.security.ui.viewmodel.PowerLockUiState

private enum class EventFilter {
    ALL, AUTH, ALERTS, SYSTEM
}

@Composable
fun EventsScreen(
    state: PowerLockUiState,
    onClearLogAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(EventFilter.ALL) }

    val filteredEvents = remember(state.events, selectedFilter) {
        when (selectedFilter) {
            EventFilter.ALL -> state.events
            EventFilter.AUTH -> state.events.filter { it.category == EventCategory.AUTH }
            EventFilter.ALERTS -> state.events.filter {
                it.category == EventCategory.ALERT ||
                    it.severity == EventSeverity.WARNING ||
                    it.severity == EventSeverity.CRITICAL
            }
            EventFilter.SYSTEM -> state.events.filter {
                it.category == EventCategory.SYSTEM ||
                    it.category == EventCategory.PROTECTION ||
                    it.category == EventCategory.POLICY
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.events_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PowerLockColors.TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.events_subtitle, state.events.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = PowerLockColors.TextSecondary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = PowerLockColors.AlertRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PowerLockColors.AlertRed.copy(alpha = 0.4f))
                ) {
                    IconButton(onClick = onClearLogAuthenticated) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.action_clear_log),
                            tint = PowerLockColors.AlertRed
                        )
                    }
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipItem(
                    label = stringResource(R.string.filter_all),
                    selected = selectedFilter == EventFilter.ALL,
                    onClick = { selectedFilter = EventFilter.ALL }
                )
                FilterChipItem(
                    label = stringResource(R.string.filter_auth),
                    selected = selectedFilter == EventFilter.AUTH,
                    onClick = { selectedFilter = EventFilter.AUTH }
                )
                FilterChipItem(
                    label = stringResource(R.string.filter_alerts),
                    selected = selectedFilter == EventFilter.ALERTS,
                    onClick = { selectedFilter = EventFilter.ALERTS }
                )
                FilterChipItem(
                    label = stringResource(R.string.filter_system),
                    selected = selectedFilter == EventFilter.SYSTEM,
                    onClick = { selectedFilter = EventFilter.SYSTEM }
                )
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = PowerLockColors.TextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.events_empty),
                            style = MaterialTheme.typography.titleSmall,
                            color = PowerLockColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            items(filteredEvents, key = { it.id }) { event ->
                EventRowCard(event = event)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = PowerLockColors.SlateSurface.copy(alpha = 0.7f),
            labelColor = PowerLockColors.TextSecondary,
            selectedContainerColor = PowerLockColors.ElectricBlue.copy(alpha = 0.22f),
            selectedLabelColor = PowerLockColors.ElectricBlue
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = PowerLockColors.GlassBorderSubtle,
            selectedBorderColor = PowerLockColors.ElectricBlue.copy(alpha = 0.65f)
        )
    )
}

@Composable
private fun EventRowCard(event: SecurityEvent) {
    val color = eventSeverityColor(event.severity)
    val icon = when (event.severity) {
        EventSeverity.SUCCESS -> Icons.Rounded.CheckCircle
        EventSeverity.INFO -> Icons.Rounded.Info
        EventSeverity.WARNING -> Icons.Rounded.WarningAmber
        EventSeverity.CRITICAL -> Icons.Rounded.ErrorOutline
    }

    GlassCard(
        borderColor = color.copy(alpha = 0.35f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = eventCodeTitle(event.code),
                        style = MaterialTheme.typography.titleSmall,
                        color = PowerLockColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = event.category.name,
                        color = color
                    )
                }
                if (event.detail.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = event.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = PowerLockColors.TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatTimestamp(event.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = PowerLockColors.TextMuted
                )
            }
        }
    }
}
