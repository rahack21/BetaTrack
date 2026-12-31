package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DateFormatters
import com.example.data.PackageInspector
import com.example.data.TrackedAppEntity
import com.example.ui.DashboardUiState
import com.example.ui.TrackerFilter
import com.example.ui.TrackerSort
import com.example.ui.components.AppIconBadge
import com.example.ui.components.ProgressRing
import com.example.ui.components.StatusPill
import com.example.ui.components.UninstallConfirmDialog
import com.example.ui.theme.LocalStatusColors

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    packageInspector: PackageInspector,
    onAddClick: () -> Unit,
    onFilterSelected: (TrackerFilter) -> Unit,
    onSortSelected: (TrackerSort) -> Unit,
    onSearchChanged: (String) -> Unit,
    onSyncClick: () -> Unit,
    onAppClick: (String) -> Unit,
    onCheckInClick: (String) -> Unit,
    onOpenAppClick: (TrackedAppEntity) -> Unit,
    onUninstallConfirmed: (String) -> Unit,
    onRemoveFromTracker: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var uninstallCandidate by remember { mutableStateOf<TrackedAppEntity?>(null) }

    uninstallCandidate?.let { candidate ->
        UninstallConfirmDialog(
            app = candidate,
            onDismiss = { uninstallCandidate = null },
            onConfirmUninstall = {
                val pkg = candidate.packageName
                uninstallCandidate = null
                onUninstallConfirmed(pkg)
            },
            onRemoveFromTracker = {
                val pkg = candidate.packageName
                val name = candidate.appName
                uninstallCandidate = null
                onRemoveFromTracker(pkg, name)
            }
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp
        val contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 104.dp
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Closed Beta Day Tracker",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded && uiState.searchQuery.isNotEmpty()) {
                            onSearchChanged("")
                        }
                    },
                    modifier = Modifier.testTag("toggle_search_button")
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchExpanded) "Close search" else "Search apps"
                    )
                }

                Box {
                    IconButton(
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.testTag("sort_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort tracked apps"
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        TrackerSort.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = sort.label,
                                        fontWeight = if (uiState.selectedSort == sort) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    if (uiState.selectedSort == sort) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSortSelected(sort)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSyncClick,
                    enabled = !uiState.isSyncing,
                    modifier = Modifier.testTag("sync_apps_button")
                ) {
                    if (uiState.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_sync)
                        )
                    }
                }
            }

            // Expandable Search Field
            AnimatedVisibility(
                visible = searchExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = { Text("Search name, package, or group...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChanged("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear_search)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("dashboard_search_input")
                )
            }

            if (isWide) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = contentPadding,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(2) }) {
                        HeroOverviewCard(
                            uiState = uiState,
                            onReadyClick = { onFilterSelected(TrackerFilter.READY) },
                            onDueClick = { onFilterSelected(TrackerFilter.DUE) }
                        )
                    }
                    item(span = { GridItemSpan(2) }) {
                        FilterChipRow(
                            uiState = uiState,
                            onFilterSelected = onFilterSelected
                        )
                    }
                    if (uiState.filteredApps.isEmpty()) {
                        item(span = { GridItemSpan(2) }) {
                            DashboardEmptyState(
                                hasAnyApps = uiState.allApps.isNotEmpty(),
                                onAddClick = onAddClick,
                                onClearFilter = {
                                    onFilterSelected(TrackerFilter.ALL)
                                    onSearchChanged("")
                                }
                            )
                        }
                    } else {
                        items(
                            items = uiState.filteredApps,
                            key = { it.packageName }
                        ) { app ->
                            TrackedAppCard(
                                app = app,
                                packageInspector = packageInspector,
                                onClick = { onAppClick(app.packageName) },
                                onCheckInClick = { onCheckInClick(app.packageName) },
                                onOpenClick = { onOpenAppClick(app) },
                                onUninstallClick = { uninstallCandidate = app },
                                onRemoveClick = { onRemoveFromTracker(app.packageName, app.appName) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        HeroOverviewCard(
                            uiState = uiState,
                            onReadyClick = { onFilterSelected(TrackerFilter.READY) },
                            onDueClick = { onFilterSelected(TrackerFilter.DUE) }
                        )
                    }
                    item {
                        FilterChipRow(
                            uiState = uiState,
                            onFilterSelected = onFilterSelected
                        )
                    }
                    if (uiState.filteredApps.isEmpty()) {
                        item {
                            DashboardEmptyState(
                                hasAnyApps = uiState.allApps.isNotEmpty(),
                                onAddClick = onAddClick,
                                onClearFilter = {
                                    onFilterSelected(TrackerFilter.ALL)
                                    onSearchChanged("")
                                }
                            )
                        }
                    } else {
                        items(
                            items = uiState.filteredApps,
                            key = { it.packageName }
                        ) { app ->
                            TrackedAppCard(
                                app = app,
                                packageInspector = packageInspector,
                                onClick = { onAppClick(app.packageName) },
                                onCheckInClick = { onCheckInClick(app.packageName) },
                                onOpenClick = { onOpenAppClick(app) },
                                onUninstallClick = { uninstallCandidate = app },
                                onRemoveClick = { onRemoveFromTracker(app.packageName, app.appName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroOverviewCard(
    uiState: DashboardUiState,
    onReadyClick: () -> Unit,
    onDueClick: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    val stats = uiState.stats
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_beta_banner)
    } else {
        null
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = statusColors.heroBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_beta_banner,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.75f)
            )
            // Subtle dark scrim on left side so hero figures stay razor-sharp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to statusColors.heroBackground.copy(alpha = 0.92f),
                            0.65f to statusColors.heroBackground.copy(alpha = 0.55f),
                            1f to statusColors.heroBackground.copy(alpha = 0.28f)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "INSTALLED ON PHONE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF34D399)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${stats.totalInstalled}",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (stats.totalInstalled == 1) "app tracked" else "apps tracked",
                                style = MaterialTheme.typography.bodyMedium,
                                color = statusColors.heroSubtle,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                    }

                    // Average progress pill ring
                    ProgressRing(
                        progress = stats.averageProgress,
                        daysText = "${(stats.averageProgress * 100).toInt()}%",
                        subText = "AVG",
                        ringColor = Color(0xFF10B981),
                        trackColor = Color.White.copy(alpha = 0.14f),
                        size = 64.dp,
                        strokeWidth = 6.dp,
                        valueFontSize = 15.sp,
                        subFontSize = 8.sp
                    )
                }

                // Bottom stat tiles inside hero
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMiniStat(
                        label = "Active",
                        value = "${stats.activeCount}",
                        accent = Color(0xFF60A5FA),
                        onClick = null,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMiniStat(
                        label = "Goal Met",
                        value = "${stats.readyCount}",
                        accent = Color(0xFF34D399),
                        onClick = onReadyClick,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMiniStat(
                        label = "Due Today",
                        value = "${stats.dueTodayCount}",
                        accent = Color(0xFFFBBF24),
                        onClick = onDueClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    accent: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFCBD5E1),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FilterChipRow(
    uiState: DashboardUiState,
    onFilterSelected: (TrackerFilter) -> Unit
) {
    val stats = uiState.stats
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(TrackerFilter.entries) { filter ->
            val count = when (filter) {
                TrackerFilter.ALL -> uiState.allApps.size
                TrackerFilter.ACTIVE -> stats.activeCount
                TrackerFilter.READY -> stats.readyCount
                TrackerFilter.DUE -> stats.dueTodayCount
                TrackerFilter.UNINSTALLED -> stats.uninstalledCount
            }
            val selected = uiState.selectedFilter == filter
            FilterChip(
                selected = selected,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        text = if (count > 0) "${filter.label} ($count)" else filter.label,
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                    selectedLabelColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
            )
        }
    }
}

@Composable
fun TrackedAppCard(
    app: TrackedAppEntity,
    packageInspector: PackageInspector,
    onClick: () -> Unit,
    onCheckInClick: () -> Unit,
    onOpenClick: () -> Unit,
    onUninstallClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColors = LocalStatusColors.current
    val haptic = LocalHapticFeedback.current
    val now = System.currentTimeMillis()
    val days = app.daysInstalled(now)
    val goalMet = app.isGoalMet(now)
    val checkedToday = app.isCheckedInToday(now)
    val streak = app.currentStreak(now)
    val remaining = app.remainingDays(now)

    val ringColor = when {
        !app.isCurrentlyInstalled -> statusColors.removed
        goalMet -> statusColors.ready
        else -> statusColors.active
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (goalMet && app.isCurrentlyInstalled) {
                statusColors.ready.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tracked_app_card_${app.packageName}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Icon + Title/Meta + Animated Progress Ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconBadge(
                    packageName = app.packageName,
                    appName = app.appName,
                    packageInspector = packageInspector,
                    size = 48.dp,
                    isInstalled = app.isCurrentlyInstalled
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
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
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when {
                            !app.isCurrentlyInstalled -> StatusPill(
                                label = "Uninstalled",
                                containerColor = statusColors.removedContainer,
                                contentColor = statusColors.onRemovedContainer,
                                dotColor = statusColors.removed
                            )
                            goalMet -> StatusPill(
                                label = "Ready to Uninstall",
                                containerColor = statusColors.readyContainer,
                                contentColor = statusColors.onReadyContainer,
                                dotColor = statusColors.ready
                            )
                            !checkedToday -> StatusPill(
                                label = "Check-in Due",
                                containerColor = statusColors.attentionContainer,
                                contentColor = statusColors.onAttentionContainer,
                                dotColor = statusColors.attention
                            )
                            else -> StatusPill(
                                label = "On Track",
                                containerColor = statusColors.activeContainer,
                                contentColor = statusColors.onActiveContainer,
                                dotColor = statusColors.active
                            )
                        }
                        if (streak > 0 && app.isCurrentlyInstalled) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = statusColors.attention,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${streak}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                ProgressRing(
                    progress = app.progressFraction(now),
                    daysText = "$days",
                    subText = "/${app.goalDays}d",
                    ringColor = ringColor,
                    size = 56.dp,
                    strokeWidth = 5.5.dp,
                    valueFontSize = 15.sp,
                    subFontSize = 9.sp
                )
            }

            // Linear duration bar & info
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (app.isCurrentlyInstalled) {
                            "Installed ${app.formatAgeCompact(now)} • Since ${DateFormatters.formatCompactDate(app.anchorTimeMillis)}"
                        } else {
                            "Removed ${app.uninstalledAt?.let { DateFormatters.formatCompactDate(it) } ?: ""} • Held $days/${app.goalDays}d"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (app.isCurrentlyInstalled) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (goalMet) "Complete" else "${remaining}d left",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ringColor
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { app.progressFraction(now) },
                    color = ringColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            // Action Row (if currently installed)
            if (app.isCurrentlyInstalled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Daily Check-in Toggle
                    Surface(
                        color = if (checkedToday) statusColors.readyContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (checkedToday) statusColors.ready.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCheckInClick()
                            }
                            .testTag("checkin_button_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (checkedToday) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                tint = if (checkedToday) statusColors.ready else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (checkedToday) stringResource(R.string.action_checked_today) else stringResource(R.string.action_check_in),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (checkedToday) statusColors.onReadyContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    // Open App Button
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenClick)
                            .testTag("open_button_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open ${app.appName}",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_open),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    // Quick Uninstall IconButton (highlighted green when ready!)
                    Surface(
                        color = if (goalMet) statusColors.ready else statusColors.removedContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onUninstallClick)
                            .testTag("uninstall_button_${app.packageName}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Uninstall ${app.appName}",
                                tint = if (goalMet) Color.White else statusColors.removed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = statusColors.removedContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onRemoveClick)
                        .testTag("remove_uninstalled_button_${app.packageName}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove ${app.appName} from tracker",
                            tint = statusColors.removed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Remove from BetaTrack",
                            style = MaterialTheme.typography.labelLarge,
                            color = statusColors.onRemovedContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardEmptyState(
    hasAnyApps: Boolean,
    onAddClick: () -> Unit,
    onClearFilter: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_apps)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasAnyApps) {
            AsyncImage(
                model = R.drawable.img_empty_apps,
                contentDescription = "Phone surrounded by beta app tiles",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(180.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_tracker_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.empty_tracker_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("empty_add_app_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Installed Apps", style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Spacer(modifier = Modifier.height(24.dp))
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = stringResource(R.string.empty_filtered_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.empty_filtered_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onClearFilter,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("clear_filters_button")
            ) {
                Text("Show All Apps")
            }
        }
    }
}
