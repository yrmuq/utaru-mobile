package io.github.yrmuq.utaru.mobile.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.UsageSnapshot
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * Persistent Utaru #topbar:
 * - Main screen: Chats/Projects switcher (no caret), filter menu, +, security shield with badge, and settings gear.
 * - Open chat on phone: back arrow button + account avatar and project name on the left, compact usage widget on the right.
 * - Open chat on tablet: sidebar controls on the left, active chat header + usage widget on the right.
 */
@Composable
fun UtaruTopBar(
    state: AppUiState,
    repo: UtaruRepository,
    sidebarMode: SidebarMode = SidebarMode.CHATS,
    wideLayout: Boolean = false,
    showArchived: Boolean = false,
    onModeChange: (SidebarMode) -> Unit = {},
    onSetArchived: (Boolean) -> Unit = {},
    onAddAccount: () -> Unit = {},
    onAddProject: () -> Unit = {},
    onAddList: () -> Unit = {},
    onCreateBot: () -> Unit = {},
    onOpenSecurityJournal: () -> Unit = {},
    onOpenSettings: (initialTab: String) -> Unit = {},
    focusedProfileId: String? = null,
    activeChatProfile: ProfileItem? = null,
    activeProjectName: String? = null,
    activeChatReadOnly: Boolean = false,
    onOpenChatHome: () -> Unit = {},
    githubIncludeArchived: Boolean = false,
    githubIncludeShared: Boolean = false,
    onSetGithubArchived: (Boolean) -> Unit = {},
    onSetGithubShared: (Boolean) -> Unit = {},
    onRefreshGithub: () -> Unit = {},
    inOpenGithub: Boolean = false,
    activeGithubTitle: String? = null,
    activeGithubRepoFull: String? = null,
    githubOverviewAllStatuses: Boolean = false,
    onToggleGithubOverviewStatuses: () -> Unit = {},
    onGithubBack: () -> Unit = {},
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val headerInk = p.headerInk
    val baseUrl = repo.currentBaseUrl()
    val context = LocalContext.current

    var showModeMenu by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showGithubFilterMenu by remember { mutableStateOf(false) }

    val inOpenChat = !activeProjectName.isNullOrBlank()
    val inPhoneGithubDetail = inOpenGithub && !wideLayout
    val showSidebarControls = (!inOpenChat && !inPhoneGithubDetail) || wideLayout
    val focusedProfile = if (inOpenChat && focusedProfileId != null) {
        state.state.profiles.firstOrNull { it.id == focusedProfileId && it.signedIn }
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.header)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(m.topBarHeight.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showSidebarControls) {
                // Chats / Projects mode switcher (no caret)
                Box {
                    Text(
                        text = if (sidebarMode == SidebarMode.CHATS) t(1178) else t(8),
                        fontSize = m.sidebarHeaderTitle.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = headerInk.fg,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { showModeMenu = true }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                    )
                    DropdownMenu(
                        expanded = showModeMenu,
                        onDismissRequest = { showModeMenu = false },
                        shape = RoundedCornerShape(24.dp),
                        containerColor = p.submenu,
                        border = BorderStroke(1.dp, p.border),
                        shadowElevation = 12.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf(
                                SidebarMode.CHATS to t(1178),
                                SidebarMode.PROJECTS to t(8),
                            ).forEach { (mode, label) ->
                                val active = sidebarMode == mode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(if (active) p.link else Color.Transparent)
                                        .clickable { showModeMenu = false; onModeChange(mode) }
                                        .padding(horizontal = 15.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (active) p.linkInk.fg else p.submenuInk.fg,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Direct filter toggle in Chats mode, or filter popover in Projects mode
                val filterIconSize = (m.sidebarHeaderIcon - 5).coerceAtLeast(15).dp
                if (sidebarMode == SidebarMode.CHATS) {
                    val filterActive = showArchived || state.showAllChats
                    UtaruIconBtn(
                        onClick = {
                            val next = !filterActive
                            repo.updateShowAllChats(next)
                            onSetArchived(next)
                        },
                        active = filterActive,
                    ) {
                        Icon(
                            Icons.Rounded.FilterAlt,
                            contentDescription = t(263),
                            tint = headerInk.fg,
                            modifier = Modifier.size(filterIconSize),
                        )
                    }
                } else {
                    val ghFilterActive = githubIncludeArchived || githubIncludeShared
                    Box {
                        UtaruIconBtn(
                            onClick = { showGithubFilterMenu = true },
                            active = ghFilterActive || showGithubFilterMenu,
                        ) {
                            Icon(
                                Icons.Rounded.FilterAlt,
                                contentDescription = t(263),
                                tint = if (ghFilterActive) p.link else headerInk.fg,
                                modifier = Modifier.size(filterIconSize),
                            )
                        }
                        DropdownMenu(
                            expanded = showGithubFilterMenu,
                            onDismissRequest = { showGithubFilterMenu = false },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.submenu,
                            border = BorderStroke(1.dp, p.border),
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(230.dp)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                UtaruSwitchRow(
                                    label = t(1207),
                                    checked = githubIncludeArchived,
                                    onCheckedChange = onSetGithubArchived,
                                    labelColor = p.submenuInk.fg,
                                    mutedColor = p.submenuInk.muted,
                                )
                                UtaruSwitchRow(
                                    label = t(1182),
                                    checked = githubIncludeShared,
                                    onCheckedChange = onSetGithubShared,
                                    labelColor = p.submenuInk.fg,
                                    mutedColor = p.submenuInk.muted,
                                )
                            }
                        }
                    }
                    UtaruIconBtn(onClick = onRefreshGithub) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = t(1061),
                            tint = headerInk.fg,
                            modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                        )
                    }
                }

                if (!inOpenChat && !inPhoneGithubDetail) {
                    Spacer(Modifier.weight(1f))
                }

                // Add menu (+) in Chats mode
                if (sidebarMode == SidebarMode.CHATS) {
                    Box {
                        UtaruIconBtn(
                            onClick = { showAddMenu = true },
                            active = showAddMenu,
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = t(1173),
                                tint = headerInk.fg,
                                modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.submenu,
                            border = BorderStroke(1.dp, p.border),
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.PersonAdd,
                                        contentDescription = null,
                                        tint = p.submenuInk.fg,
                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                    )
                                },
                                text = { Text(t(10), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                onClick = { showAddMenu = false; onAddAccount() },
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.CreateNewFolder,
                                        contentDescription = null,
                                        tint = p.submenuInk.fg,
                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                    )
                                },
                                text = { Text(t(9), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                onClick = { showAddMenu = false; onAddProject() },
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.PlaylistAdd,
                                        contentDescription = null,
                                        tint = p.submenuInk.fg,
                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                    )
                                },
                                text = { Text(t(1212), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                onClick = { showAddMenu = false; onAddList() },
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.SmartToy,
                                        contentDescription = null,
                                        tint = p.submenuInk.fg,
                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                    )
                                },
                                text = { Text(if (t.code == "ru") "Новый бот" else "New bot", style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                onClick = { showAddMenu = false; onCreateBot() },
                            )
                        }
                    }
                }

                // Security journal shield with unread badge
                val secUnread = state.state.securityUnread
                Box {
                    UtaruIconBtn(onClick = onOpenSecurityJournal) {
                        Icon(
                            Icons.Rounded.Security,
                            contentDescription = t(1113),
                            tint = if (secUnread > 0) p.warning else headerInk.fg,
                            modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                        )
                    }
                    if (secUnread > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.error)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = if (secUnread > 99) "99+" else "$secUnread",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.errorInk.fg,
                            )
                        }
                    }
                }

                // Settings gear icon
                UtaruIconBtn(onClick = { onOpenSettings("list") }) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = t(295),
                        tint = headerInk.fg,
                        modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                    )
                }
            }

            if (inOpenChat) {
                if (wideLayout) {
                    Spacer(Modifier.width(8.dp))
                }
                UtaruIconBtn(onClick = onOpenChatHome) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = t(27),
                        tint = headerInk.fg,
                        modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                    )
                }
                // Active chat identity: account avatar + project name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                ) {
                    if (activeChatProfile != null) {
                        UtaruAccountAvatar(
                            activeChatProfile.avatar,
                            activeChatProfile.provider,
                            baseUrl,
                            size = m.topBarLogo.dp,
                        )
                    }
                    Text(
                        text = activeProjectName.orEmpty(),
                        fontSize = m.topBarBrandText.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = headerInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (activeChatReadOnly) {
                        UtaruReadOnlyBadge()
                    }
                }

                // Right-aligned compact usage widget for the open chat's account
                if (focusedProfile != null) {
                    UsageQuotaWidget(
                        profile = focusedProfile,
                        usage = state.usages[focusedProfile.id],
                        repo = repo,
                    )
                }
            } else if (inPhoneGithubDetail) {
                UtaruIconBtn(onClick = onGithubBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = t(27),
                        tint = headerInk.fg,
                        modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                    )
                }
                Text(
                    text = activeGithubTitle.orEmpty().ifBlank { t(1179) },
                    fontSize = m.topBarBrandText.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = headerInk.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (activeGithubRepoFull == null) {
                    UtaruActionButton(
                        onClick = onToggleGithubOverviewStatuses,
                        selected = githubOverviewAllStatuses,
                        padding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (githubOverviewAllStatuses) t(1189) else t(1184),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                } else {
                    UtaruIconBtn(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/$activeGithubRepoFull".toUri()))
                            }
                        },
                    ) {
                        Icon(
                            Icons.Rounded.OpenInBrowser,
                            contentDescription = t(1185),
                            tint = p.link,
                            modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                        )
                    }
                }
                UtaruIconBtn(onClick = onRefreshGithub) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = t(1061),
                        tint = headerInk.fg,
                        modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                    )
                }
            }
        }
        UtaruDivider()
    }
}

/**
 * Compact quota banner widget shared between open-chat TopBar and main-screen account rows:
 * - Distinct banner fill (`p.buttons`) with thin outer border (dashed when stale) and no side accent bars.
 * - No avatar, no account name, no refresh icon (tapping refreshes; long-press Codex opens reset dialog).
 * - Single window (e.g. weekly only): `% + countdown` above bar.
 * - Two windows (5h + weekly): 2 stacked rows (5h on top, weekly on bottom) with `[bar] % countdown`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UsageQuotaWidget(
    profile: ProfileItem,
    usage: UsageSnapshot?,
    repo: UtaruRepository,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val cardBg = p.buttons
    val ink = p.inkFor(cardBg)
    val trackBg = ink.fg.copy(alpha = 0.14f)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val server = repo.ui.value.activeServer ?: return
    val epoch = repo.ui.value.serverEpoch
    val slot = usageResetSlot(server.id, profile.id)
    var issueDialog by remember(slot, usage?.issue) { mutableStateOf(false) }
    var resetDialog by remember(slot) { mutableStateOf(false) }
    var refreshing by remember(slot) { mutableStateOf(false) }

    val sortedWindows = remember(usage?.windows) {
        val ws = usage?.windows.orEmpty()
        ws.sortedBy { w ->
            val l = w.label.trim().lowercase()
            when {
                l.endsWith("h") || l.endsWith("m") -> 0
                l.endsWith("w") || l.endsWith("d") || l == "weekly" -> 1
                else -> 2
            }
        }
    }
    val weeklyEmpty = remember(sortedWindows) {
        sortedWindows.any { w ->
            val l = w.label.trim().lowercase()
            (l.endsWith("w") || l.endsWith("d") || l == "weekly") && w.remaining <= 0
        }
    }

    if (usage == null || (sortedWindows.isEmpty() && !usage.unavailable && usage.issue.isNullOrBlank())) {
        return
    }

    val providerColor = resolveAccountAccent(profile.accent, profile.provider)
    val isStale = usage.stale
    val hasIssue = usage.unavailable || isStale || !usage.issue.isNullOrBlank()
    var retryAllowed by remember(slot, usage.retryAt, usage.unavailable) {
        mutableStateOf(usage.canRefreshAt(System.currentTimeMillis()))
    }
    LaunchedEffect(slot, usage.retryAt, usage.unavailable) {
        val deadline = usage.retryAt ?: return@LaunchedEffect
        while (!retryAllowed) {
            delay((deadline - System.currentTimeMillis()).coerceIn(1L, 60_000L))
            retryAllowed = usage.canRefreshAt(System.currentTimeMillis())
        }
    }

    fun refresh() {
        if (refreshing || !retryAllowed) return
        refreshing = true
        scope.launch {
            repo.refreshUsage(profile.id, force = true)
            refreshing = false
        }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(cardBg)
            .drawBehind {
                val strokeW = 1.dp.toPx()
                val effect = if (isStale) PathEffect.dashPathEffect(floatArrayOf(6f, 4f)) else null
                drawRoundRect(
                    color = p.border,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                    style = Stroke(width = strokeW, pathEffect = effect),
                )
            }
            .combinedClickable(
                onClick = { if (hasIssue) issueDialog = true else refresh() },
                onLongClick = {
                    if (hasIssue) issueDialog = true
                    else if (profile.provider == "codex" && !refreshing) resetDialog = true
                },
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val resetFontSize = (m.topBarQuotaText - 1).coerceAtLeast(8)
        val pctMeasureStyle = remember(m.topBarQuotaText) {
            TextStyle(
                fontSize = m.topBarQuotaText.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            )
        }
        val resetMeasureStyle = remember(resetFontSize) {
            TextStyle(
                fontSize = resetFontSize.sp,
                fontFeatureSettings = "tnum",
            )
        }
        val pctWidth = remember(textMeasurer, density, pctMeasureStyle) {
            with(density) { textMeasurer.measure("100%", style = pctMeasureStyle).size.width.toDp() + 1.dp }
        }
        val resetSampleDays = t(71, "days" to 6, "hours" to 23)
        val resetSampleHours = t(72, "hours" to 23, "minutes" to 59)
        val resetWidth = remember(textMeasurer, density, resetMeasureStyle, resetSampleDays, resetSampleHours) {
            with(density) {
                maxOf(
                    textMeasurer.measure(resetSampleDays, style = resetMeasureStyle).size.width,
                    textMeasurer.measure(resetSampleHours, style = resetMeasureStyle).size.width,
                ).toDp() + 1.dp
            }
        }

        when {
            sortedWindows.size >= 2 -> {
                // Two stacked rows: 5h on top, weekly on bottom; exact measured widths keep cards tight & steady
                val nowMs = System.currentTimeMillis()
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    sortedWindows.take(2).forEach { w ->
                        val label = w.label.trim().lowercase()
                        val mutedByWeekly = weeklyEmpty && (label.endsWith("h") || label.endsWith("m"))
                        val fillFraction = if (mutedByWeekly) 0f else (w.remaining / 100f).coerceIn(0f, 1f)
                        val countdown = w.resetAt?.takeIf { it > nowMs }?.let { t.formatResetCountdown(it) }.orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(2.5.dp))
                                    .background(trackBg),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fillFraction)
                                        .background(providerColor),
                                )
                            }
                            Text(
                                text = "${w.remaining}%",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = m.topBarQuotaText.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ink.fg,
                                lineHeight = (m.topBarQuotaText + 1).sp,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.width(pctWidth),
                            )
                            Text(
                                text = if (isStale) t(2427) else countdown,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = resetFontSize.sp,
                                color = ink.muted,
                                lineHeight = (m.topBarQuotaText + 1).sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(resetWidth),
                            )
                        }
                    }
                }
            }

            sortedWindows.size == 1 -> {
                // Single window (no 5h): % + countdown above bar with exact measured width
                val w = sortedWindows.first()
                val singleWidth = maxOf(68.dp, pctWidth + resetWidth + 5.dp)
                val countdown = w.resetAt?.takeIf { it > System.currentTimeMillis() }?.let { t.formatResetCountdown(it) }.orEmpty()
                Column(
                    modifier = Modifier.width(singleWidth),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${w.remaining}%",
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = m.topBarQuotaText.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink.fg,
                            lineHeight = (m.topBarQuotaText + 1).sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = if (isStale) t(2427) else countdown,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            fontSize = resetFontSize.sp,
                            color = ink.muted,
                            lineHeight = (m.topBarQuotaText + 1).sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(trackBg),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((w.remaining / 100f).coerceIn(0f, 1f))
                                .background(providerColor),
                        )
                    }
                }
            }

            usage.unavailable -> {
                Text(t(52), fontSize = m.topBarQuotaText.sp, color = ink.muted)
            }
        }

        if (hasIssue) {
            val sevColor = if (usage.stale) p.warning else p.error
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .border(1.dp, sevColor, CircleShape)
                    .clickable { issueDialog = true },
                contentAlignment = Alignment.Center,
            ) {
                Text("!", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = sevColor)
            }
        }
    }

    // #usage-issue-popover dialog
    if (issueDialog && hasIssue) {
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { issueDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${profile.label} · ${t(53)}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    UtaruIconBtn(size = 44.dp, onClick = {
                        copyTextToClipboard(context, t(264), t.usageErrorText(usage), t(43))
                    }) {
                        Icon(Icons.Rounded.ContentCopy, t(264), tint = winInk.fg, modifier = Modifier.size(19.dp))
                    }
                }
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isStale) {
                        val last = usage.lastSuccessAt?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
                        Text(if (last == null) t(2428) else t(2429, "time" to last), style = MaterialTheme.typography.bodySmall, color = p.warning)
                    }
                    Text(t.usageReason(usage.issue.orEmpty()), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    if (!retryAllowed) {
                        val next = usage.retryAt?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
                        Text(if (next == null) t(2430) else t(2431, "time" to next), style = MaterialTheme.typography.bodySmall, color = p.warning)
                    }
                    if (usage.manualOnly) Text(t(2432), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    if (!usage.detail.isNullOrBlank()) {
                        Text(usage.detail, style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.muted)
                    }
                    Text(
                        text = t(266),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.link,
                        modifier = Modifier.clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/yrmuq/utaru/issues".toUri())) }
                        },
                    )
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = retryAllowed && !refreshing, onClick = ::refresh) {
                    Text(t(if (refreshing) 378 else 54), style = MaterialTheme.typography.bodySmall)
                }
            },
            dismissButton = {
                UtaruActionButton(onClick = { issueDialog = false }) { Text(t(27), style = MaterialTheme.typography.bodySmall) }
            },
        )
    }

    // Codex usage reset redemption dialog (unified rounded modal with Reset + Cancel)
    if (resetDialog) {
        val winInk = p.windowInk
        val store = remember(context) { context.getSharedPreferences("usage_resets", Context.MODE_PRIVATE) }
        var pending by remember(slot) { mutableStateOf(false) }
        var resetBusy by remember(slot) { mutableStateOf(false) }
        var resetError by remember(slot) { mutableStateOf<String?>(null) }
        var verifiedCount by remember(slot) { mutableStateOf<Int?>(null) }

        suspend fun checkResets() {
            resetBusy = true
            resetError = null
            pending = withContext(Dispatchers.IO) { store.contains(slot) }
            val fresh = repo.refreshUsage(profile.id, force = true)
            verifiedCount = fresh?.takeUnless { it.unavailable || it.stale }?.availableResets
            if (verifiedCount == null) resetError = repo.ui.value.error ?: t(2433)
            resetBusy = false
        }

        LaunchedEffect(slot) { checkResets() }
        val resets = verifiedCount ?: 0
        val isRu = t.code == "ru"
        Dialog(
            onDismissRequest = { if (!resetBusy) resetDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.88f),
                shape = RoundedCornerShape(16.dp),
                color = p.windows,
                border = BorderStroke(1.dp, p.border),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = t(283, "name" to profile.label),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = winInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(p.input)
                            .border(1.dp, p.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isRu) "Доступно сбросов" else "Available resets",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.inputInk.muted,
                        )
                        Text(
                            text = verifiedCount?.toString() ?: "—",
                            style = UtaruMonoStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                            color = if (resets > 0) p.inputInk.fg else p.inputInk.muted,
                        )
                    }
                    Text(
                        text = when {
                            resetBusy -> t(378)
                            resetError != null -> resetError.orEmpty()
                            pending -> t(282)
                            resets > 0 -> t(286, "name" to profile.label)
                            else -> t(290)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = winInk.muted,
                    )
                    UtaruDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruActionButton(
                            enabled = !resetBusy && retryAllowed && (verifiedCount == null || resets > 0 || pending),
                            accent = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (resetBusy) return@UtaruActionButton
                                resetBusy = true
                                scope.launch {
                                    if (verifiedCount == null) {
                                        checkResets()
                                        return@launch
                                    }
                                    val key = persistResetKey(store, slot)
                                    if (key == null || repo.ui.value.serverEpoch != epoch) {
                                        resetError = t(2434)
                                        verifiedCount = null
                                        resetBusy = false
                                        return@launch
                                    }
                                    val res = repo.runAuthed { b, tok -> repo.api.resetUsage(b, tok, profile.id, key) }
                                    val outcome = resetOutcomeLabel(res?.optString("outcome"))
                                    if (outcome != null) {
                                        withContext(Dispatchers.IO) {
                                            synchronized(store) {
                                                if (store.getString(slot, null) == key) store.edit().remove(slot).commit()
                                            }
                                        }
                                        if (repo.ui.value.serverEpoch != epoch) return@launch
                                        repo.setNotice(t(outcome))
                                        resetDialog = false
                                        repo.refreshUsage(profile.id, force = true)
                                    } else {
                                        // An absent or unknown outcome cannot retire this confirmation.
                                        pending = true
                                        verifiedCount = null
                                        resetError = t(282)
                                    }
                                    resetBusy = false
                                }
                            },
                        ) {
                            Text(
                                text = when {
                                    verifiedCount == null -> t(54)
                                    pending -> t(2400)
                                    else -> if (isRu) "Сбросить" else "Reset"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        UtaruActionButton(
                            enabled = !resetBusy,
                            modifier = Modifier.weight(1f),
                            onClick = { resetDialog = false },
                        ) {
                            Text(
                                text = if (isRu) "Отменить" else t(12),
                                style = MaterialTheme.typography.bodySmall,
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

internal fun UsageSnapshot.canRefreshAt(now: Long) =
    if (retryAt != null) now >= retryAt else !unavailable

internal fun usageResetSlot(serverId: String, profileId: String) = "${serverId.length}:$serverId:$profileId"

internal fun resetOutcomeLabel(outcome: String?) = when (outcome) {
    "reset", "alreadyRedeemed", "redeemed" -> 288
    "noCredit" -> 290
    "nothingToReset" -> 291
    else -> null
}

// A reset consumes credit. Persist its identity before sending, even if the dialog or process is lost.
private suspend fun persistResetKey(store: SharedPreferences, slot: String): String? = withContext(Dispatchers.IO) {
    synchronized(store) {
        persistResetConfirmation(store.getString(slot, null)) { store.edit().putString(slot, it).commit() }
    }
}

internal fun persistResetConfirmation(previous: String?, save: (String) -> Boolean): String? =
    (previous ?: UUID.randomUUID().toString()).takeIf(save)
