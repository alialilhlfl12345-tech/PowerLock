package com.powerlock.security.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.powerlock.security.R
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.IntruderPhoto
import com.powerlock.security.model.SecurityEvent
import com.powerlock.security.ui.components.GlassCard
import com.powerlock.security.ui.components.StatusPill
import com.powerlock.security.ui.theme.PowerLockColors
import com.powerlock.security.ui.util.eventCodeTitle
import com.powerlock.security.ui.util.eventSeverityColor
import com.powerlock.security.ui.util.formatTimestamp
import com.powerlock.security.ui.viewmodel.PowerLockUiState

private enum class SecurityLogSection {
    ALL, FAILED_ATTEMPTS, FACE_GALLERY, PROTECTION_EVENTS
}

@Composable
fun EventsScreen(
    state: PowerLockUiState,
    loadDecryptedBitmap: suspend (IntruderPhoto) -> Bitmap?,
    onDeletePhoto: (String) -> Unit,
    onDeleteAllPhotos: () -> Unit,
    onClearLogAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableStateOf(SecurityLogSection.ALL) }
    var viewingPhoto by remember { mutableStateOf<IntruderPhoto?>(null) }
    var pendingDeletePhoto by remember { mutableStateOf<IntruderPhoto?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    val failedAttemptCodes = remember {
        setOf(
            SecurityRepository.EventCodes.AUTH_FAILED,
            SecurityRepository.EventCodes.AUTH_LOCKOUT,
            SecurityRepository.EventCodes.GUARD_UNLOCK_FAILED,
            SecurityRepository.EventCodes.SYSTEM_LOGIN_FAILED,
            SecurityRepository.EventCodes.INTRUDER_PHOTO_CAPTURED,
            SecurityRepository.EventCodes.INTRUDER_PHOTO_NO_FACE,
            SecurityRepository.EventCodes.INTRUDER_CAPTURE_SKIPPED,
            SecurityRepository.EventCodes.ALARM_TRIGGERED
        )
    }

    val protectionCodes = remember {
        setOf(
            SecurityRepository.EventCodes.PROTECTION_ENABLED,
            SecurityRepository.EventCodes.PROTECTION_DISABLED,
            SecurityRepository.EventCodes.SERVICE_STARTED,
            SecurityRepository.EventCodes.SERVICE_STOPPED
        )
    }

    val filteredEvents = remember(state.events, selectedSection) {
        when (selectedSection) {
            SecurityLogSection.ALL -> state.events
            SecurityLogSection.FAILED_ATTEMPTS -> state.events.filter {
                it.code in failedAttemptCodes || it.category == EventCategory.ALERT
            }
            SecurityLogSection.PROTECTION_EVENTS -> state.events.filter {
                it.code in protectionCodes || it.category == EventCategory.PROTECTION
            }
            SecurityLogSection.FACE_GALLERY -> emptyList()
        }
    }

    val photosById = remember(state.photos) { state.photos.associateBy { it.id } }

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
                        text = if (selectedSection == SecurityLogSection.FACE_GALLERY) {
                            stringResource(R.string.gallery_subtitle, state.photos.size)
                        } else {
                            stringResource(R.string.events_subtitle, state.events.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PowerLockColors.TextSecondary
                    )
                }

                if (selectedSection == SecurityLogSection.FACE_GALLERY) {
                    if (state.photos.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = PowerLockColors.AlertRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PowerLockColors.AlertRed.copy(alpha = 0.4f))
                        ) {
                            IconButton(onClick = { confirmDeleteAll = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = stringResource(R.string.action_delete_all_photos),
                                    tint = PowerLockColors.AlertRed
                                )
                            }
                        }
                    }
                } else {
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
        }

        // 4 Security Log Sections
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LogSectionChip(
                    label = stringResource(R.string.filter_all),
                    selected = selectedSection == SecurityLogSection.ALL,
                    onClick = { selectedSection = SecurityLogSection.ALL }
                )
                LogSectionChip(
                    label = stringResource(R.string.filter_failed_attempts),
                    selected = selectedSection == SecurityLogSection.FAILED_ATTEMPTS,
                    onClick = { selectedSection = SecurityLogSection.FAILED_ATTEMPTS }
                )
                LogSectionChip(
                    label = stringResource(R.string.filter_face_gallery, state.photos.size),
                    selected = selectedSection == SecurityLogSection.FACE_GALLERY,
                    icon = Icons.Rounded.CameraAlt,
                    onClick = { selectedSection = SecurityLogSection.FACE_GALLERY }
                )
                LogSectionChip(
                    label = stringResource(R.string.filter_protection_events),
                    selected = selectedSection == SecurityLogSection.PROTECTION_EVENTS,
                    onClick = { selectedSection = SecurityLogSection.PROTECTION_EVENTS }
                )
            }
        }

        if (selectedSection == SecurityLogSection.FACE_GALLERY) {
            if (state.photos.isEmpty()) {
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
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = PowerLockColors.TextMuted,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.gallery_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = PowerLockColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.gallery_empty_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = PowerLockColors.TextSecondary
                            )
                        }
                    }
                }
            } else {
                item {
                    GlassCard(
                        borderColor = PowerLockColors.ElectricBlue.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = PowerLockColors.VerifiedMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.gallery_encrypted_local_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = PowerLockColors.TextSecondary
                            )
                        }
                    }
                }

                // 2-column gallery grid using chunked rows inside LazyColumn
                items(state.photos.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { rowPhotos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowPhotos.forEach { photo ->
                            GalleryPhotoCard(
                                photo = photo,
                                loadDecryptedBitmap = loadDecryptedBitmap,
                                onOpen = { viewingPhoto = photo },
                                onDelete = { pendingDeletePhoto = photo },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowPhotos.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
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
                    val linkedPhoto = photosById[event.linkedPhotoId]
                    EventRowCard(
                        event = event,
                        hasLinkedPhoto = linkedPhoto != null,
                        onOpenLinkedPhoto = {
                            linkedPhoto?.let { viewingPhoto = it }
                        }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    // Full-screen encrypted photo viewer with ML Kit face bounding box overlay
    viewingPhoto?.let { photo ->
        FullScreenPhotoDialog(
            photo = photo,
            loadDecryptedBitmap = loadDecryptedBitmap,
            onDelete = {
                viewingPhoto = null
                pendingDeletePhoto = photo
            },
            onDismiss = { viewingPhoto = null }
        )
    }

    // Confirm single delete
    pendingDeletePhoto?.let { photo ->
        AlertDialog(
            onDismissRequest = { pendingDeletePhoto = null },
            containerColor = PowerLockColors.DeepNavy,
            title = {
                Text(
                    text = stringResource(R.string.confirm_delete_photo_title),
                    color = PowerLockColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.confirm_delete_photo_body),
                    color = PowerLockColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePhoto(photo.id)
                        pendingDeletePhoto = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = PowerLockColors.AlertRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePhoto = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = PowerLockColors.TextSecondary
                    )
                }
            }
        )
    }

    // Confirm delete ALL photos
    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = PowerLockColors.DeepNavy,
            title = {
                Text(
                    text = stringResource(R.string.confirm_delete_all_title),
                    color = PowerLockColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.confirm_delete_all_body, state.photos.size),
                    color = PowerLockColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAllPhotos()
                        confirmDeleteAll = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete_all_photos),
                        color = PowerLockColors.AlertRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = PowerLockColors.TextSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun LogSectionChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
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
            iconColor = PowerLockColors.TextSecondary,
            selectedContainerColor = PowerLockColors.ElectricBlue.copy(alpha = 0.22f),
            selectedLabelColor = PowerLockColors.ElectricBlue,
            selectedLeadingIconColor = PowerLockColors.ElectricBlue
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
private fun GalleryPhotoCard(
    photo: IntruderPhoto,
    loadDecryptedBitmap: suspend (IntruderPhoto) -> Bitmap?,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photo.id) {
        bitmap = loadDecryptedBitmap(photo)
    }

    GlassCard(
        borderColor = if (photo.faceDetected) {
            PowerLockColors.AlertRed.copy(alpha = 0.45f)
        } else {
            PowerLockColors.GlassBorderSubtle
        },
        contentPadding = PaddingValues(8.dp),
        onClick = onOpen,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .clip(RoundedCornerShape(14.dp))
                .background(PowerLockColors.Obsidian),
            contentAlignment = Alignment.Center
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Subtle ML Kit face bounding box overlay
                photo.faceBox?.let { box ->
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            color = PowerLockColors.AlertRed,
                            topLeft = Offset(box.left * size.width, box.top * size.height),
                            size = Size(
                                (box.right - box.left) * size.width,
                                (box.bottom - box.top) * size.height
                            ),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = PowerLockColors.TextMuted,
                    modifier = Modifier.size(30.dp)
                )
            }

            // Face badge top-start
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Face,
                        contentDescription = null,
                        tint = if (photo.faceDetected) PowerLockColors.AlertRed else PowerLockColors.TextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (photo.faceDetected) "${photo.faceCount}" else "0",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            // Delete button top-end
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(28.dp)
                    .clickable(onClick = onDelete),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = PowerLockColors.AlertRed,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.gallery_attempt_label, photo.failedAttemptNumber),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = PowerLockColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = formatTimestamp(photo.timestamp),
            style = MaterialTheme.typography.labelSmall,
            color = PowerLockColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FullScreenPhotoDialog(
    photo: IntruderPhoto,
    loadDecryptedBitmap: suspend (IntruderPhoto) -> Bitmap?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var bitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photo.id) {
        bitmap = loadDecryptedBitmap(photo)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = PowerLockColors.DeepNavy,
            border = BorderStroke(1.dp, PowerLockColors.GlassBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.gallery_attempt_label, photo.failedAttemptNumber),
                            style = MaterialTheme.typography.titleMedium,
                            color = PowerLockColors.TextPrimary
                        )
                        Text(
                            text = formatTimestamp(photo.timestamp),
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerLockColors.TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = PowerLockColors.TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.75f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(PowerLockColors.Obsidian),
                    contentAlignment = Alignment.Center
                ) {
                    val loaded = bitmap
                    if (loaded != null) {
                        Image(
                            bitmap = loaded.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        photo.faceBox?.let { box ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(
                                    color = PowerLockColors.AlertRed,
                                    topLeft = Offset(box.left * size.width, box.top * size.height),
                                    size = Size(
                                        (box.right - box.left) * size.width,
                                        (box.bottom - box.top) * size.height
                                    ),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = PowerLockColors.TextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (photo.faceDetected) {
                            stringResource(R.string.gallery_face_detected_badge, photo.faceCount)
                        } else {
                            stringResource(R.string.gallery_no_face_badge)
                        },
                        color = if (photo.faceDetected) PowerLockColors.AlertRed else PowerLockColors.WarningAmber
                    )
                    TextButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = PowerLockColors.AlertRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = PowerLockColors.AlertRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventRowCard(
    event: SecurityEvent,
    hasLinkedPhoto: Boolean,
    onOpenLinkedPhoto: () -> Unit
) {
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
        onClick = if (hasLinkedPhoto) onOpenLinkedPhoto else null,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatTimestamp(event.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = PowerLockColors.TextMuted
                    )
                    if (hasLinkedPhoto) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = PowerLockColors.ElectricBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_view_photo),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PowerLockColors.ElectricBlue
                            )
                        }
                    }
                }
            }
        }
    }
}
