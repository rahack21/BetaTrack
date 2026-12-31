package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BetaCategories
import com.example.data.DateFormatters
import com.example.data.PackageInspector
import com.example.data.TrackedAppEntity
import com.example.ui.components.AppIconBadge
import com.example.ui.components.ProgressRing
import com.example.ui.components.StatusPill
import com.example.ui.components.UninstallConfirmDialog
import com.example.ui.theme.LocalStatusColors
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    app: TrackedAppEntity?,
    packageInspector: PackageInspector,
    onBack: () -> Unit,
    onToggleDateCheckIn: (String, String) -> Unit,
    onOpenApp: (TrackedAppEntity) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onOpenBetaLink: (String) -> Unit,
    onUninstallConfirmed: (String) -> Unit,
    onUpdateApp: (TrackedAppEntity) -> Unit,
    onRemoveFromTracker: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)

    if (app == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
        return
    }

    val statusColors = LocalStatusColors.current
    val haptic = LocalHapticFeedback.current
    val now = System.currentTimeMillis()
    val days = app.daysInstalled(now)
    val goalMet = app.isGoalMet(now)
    val remaining = app.remainingDays(now)
    val checkedToday = app.isCheckedInToday(now)
    val streak = app.currentStreak(now)
    val ringColor = when {
        !app.isCurrentlyInstalled -> statusColors.removed
        goalMet -> statusColors.ready
        else -> statusColors.active
    }

    var notesText by remember(app.packageName, app.testerNotes) { mutableStateOf(app.testerNotes) }
    var betaLinkText by remember(app.packageName, app.betaLink) { mutableStateOf(app.betaLink) }
    var showUninstallDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showUninstallDialog) {
        UninstallConfirmDialog(
            app = app,
            onDismiss = { showUninstallDialog = false },
            onConfirmUninstall = {
                showUninstallDialog = false
                onUninstallConfirmed(app.packageName)
            }
        )
    }

    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text("Remove from Tracker?") },
            text = {
                Text(
                    "This removes ${app.appName} and its check-in notes from BetaTrack. The app itself stays installed on your phone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveDialog = false
                        onRemoveFromTracker(app.packageName, app.appName)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = statusColors.removed)
                ) {
                    Text("Remove Entry")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = app.anchorTimeMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = datePickerState.selectedDateMillis
                    if (selected != null) {
                        onUpdateApp(
                            app.copy(
                                useInstallTime = false,
                                trackingStartTime = selected
                            )
                        )
                    }
                    showDatePicker = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = app.appName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showRemoveDialog = true },
                        modifier = Modifier.testTag("detail_remove_tracker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RemoveCircleOutline,
                            contentDescription = "Remove from tracker"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (app.isCurrentlyInstalled) {
                        OutlinedButton(
                            onClick = { onOpenApp(app) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_open_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open App")
                        }
                        Button(
                            onClick = { showUninstallDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (goalMet) statusColors.ready else statusColors.removed
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_uninstall_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (goalMet) "Uninstall" else "Uninstall")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showRemoveDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete History Record")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity & Big Progress Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconBadge(
                            packageName = app.packageName,
                            appName = app.appName,
                            packageInspector = packageInspector,
                            size = 56.dp,
                            isInstalled = app.isCurrentlyInstalled
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "v${app.versionName} (build ${app.versionCode})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (app.isCurrentlyInstalled) {
                            IconButton(
                                onClick = { onOpenAppInfo(app.packageName) },
                                modifier = Modifier.testTag("detail_app_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = stringResource(R.string.action_app_info)
                                )
                            }
                        }
                    }

                    ProgressRing(
                        progress = app.progressFraction(now),
                        daysText = "$days",
                        subText = "of ${app.goalDays} days",
                        ringColor = ringColor,
                        size = 148.dp,
                        strokeWidth = 12.dp,
                        valueFontSize = 40.sp,
                        subFontSize = 11.sp
                    )

                    StatusPill(
                        label = when {
                            !app.isCurrentlyInstalled -> "Uninstalled"
                            goalMet -> "Goal Met • Safe to Uninstall"
                            else -> "$remaining day${if (remaining == 1) "" else "s"} remaining"
                        },
                        containerColor = when {
                            !app.isCurrentlyInstalled -> statusColors.removedContainer
                            goalMet -> statusColors.readyContainer
                            else -> statusColors.activeContainer
                        },
                        contentColor = when {
                            !app.isCurrentlyInstalled -> statusColors.onRemovedContainer
                            goalMet -> statusColors.onReadyContainer
                            else -> statusColors.onActiveContainer
                        },
                        dotColor = ringColor
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DetailMetricColumn(
                            label = "Exact Age",
                            value = app.formatAgeCompact(now)
                        )
                        DetailMetricColumn(
                            label = if (app.useInstallTime) "Installed" else "Count From",
                            value = DateFormatters.formatCompactDate(app.anchorTimeMillis)
                        )
                        DetailMetricColumn(
                            label = "Goal Date",
                            value = DateFormatters.formatCompactDate(app.readyDateMillis())
                        )
                    }
                }
            }

            // Daily Test Check-in Grid
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Daily Test Log",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${app.checkInDatesSet.size} total check-ins",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (streak > 0) {
                            Surface(
                                color = statusColors.attentionContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = statusColors.attention,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$streak-day streak",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = statusColors.onAttentionContainer
                                    )
                                }
                            }
                        }
                    }

                    // Show up to 30 day tiles starting from anchor date
                    val displayDays = app.goalDays.coerceIn(7, 30)
                    val checkedSet = app.checkInDatesSet
                    val todayKey = DateFormatters.toDayKey(now)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (i in 0 until displayDays) {
                            val dayMillis = app.anchorTimeMillis + TimeUnit.DAYS.toMillis(i.toLong())
                            val dayKey = DateFormatters.toDayKey(dayMillis)
                            val isChecked = dayKey in checkedSet
                            val isToday = dayKey == todayKey
                            val isFuture = dayMillis > now + TimeUnit.HOURS.toMillis(12)

                            Surface(
                                color = when {
                                    isChecked -> statusColors.ready
                                    isToday -> statusColors.attentionContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isToday) 1.5.dp else 1.dp,
                                    color = when {
                                        isChecked -> statusColors.ready
                                        isToday -> statusColors.attention
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isFuture) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleDateCheckIn(app.packageName, dayKey)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Day ${i + 1} tested",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${i + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isFuture) {
                                                MaterialTheme.colorScheme.outline
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (app.isCurrentlyInstalled) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleDateCheckIn(app.packageName, todayKey)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (checkedToday) statusColors.readyContainer else MaterialTheme.colorScheme.primary,
                                contentColor = if (checkedToday) statusColors.onReadyContainer else MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_checkin_today_button")
                        ) {
                            Icon(
                                imageVector = if (checkedToday) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (checkedToday) "Tested Today ✓ (Tap to Undo)" else "Mark Today as Tested")
                        }
                    }
                }
            }

            // Beta Settings & Metadata Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Closed Beta Setup",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "Target Days",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 14, 20, 30).forEach { preset ->
                            FilterChip(
                                selected = app.goalDays == preset,
                                onClick = { onUpdateApp(app.copy(goalDays = preset)) },
                                label = { Text("${preset}d") }
                            )
                        }
                    }

                    Text(
                        text = "Count Start Date",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = app.useInstallTime,
                            onClick = { onUpdateApp(app.copy(useInstallTime = true)) },
                            label = { Text("Phone Install (${DateFormatters.formatCompactDate(app.firstInstallTime)})") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Pick custom start date",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Custom")
                        }
                    }

                    Text(
                        text = "Group",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BetaCategories.all.forEach { cat ->
                            FilterChip(
                                selected = app.category == cat,
                                onClick = { onUpdateApp(app.copy(category = cat)) },
                                label = { Text(cat) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = betaLinkText,
                        onValueChange = { betaLinkText = it },
                        label = { Text("Play Testing Link / Feedback URL") },
                        placeholder = { Text("play.google.com/apps/testing/...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        trailingIcon = {
                            if (betaLinkText.isNotBlank()) {
                                IconButton(onClick = { onOpenBetaLink(betaLinkText) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = stringResource(R.string.action_open_link)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Tester Notes / Bug Observations") },
                        placeholder = { Text("Add build bugs, developer contact, or feedback notes...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (notesText != app.testerNotes || betaLinkText != app.betaLink) {
                        Button(
                            onClick = {
                                onUpdateApp(
                                    app.copy(
                                        testerNotes = notesText.trim(),
                                        betaLink = betaLinkText.trim()
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_notes_button")
                        ) {
                            Text("Save Notes & Link")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailMetricColumn(
    label: String,
    value: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
