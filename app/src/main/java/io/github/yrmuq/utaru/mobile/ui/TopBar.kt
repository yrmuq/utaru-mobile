package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.R
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.UsageSnapshot
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Persistent Utaru #topbar:
 * - Main screen: brand logo (5-tap Dev trigger, no app title), Chats/Projects switcher (no caret),
 *   filter menu, +, security shield with badge, and settings gear.
 * - Open chat on phone: clickable account avatar + project name on the left, compact usage widget on the right.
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
    onToggleArchived: () -> Unit = {},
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
    onBrandDevTap: () -> Unit = {},
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val headerInk = p.headerInk
    val baseUrl = repo.currentBaseUrl()

    var brandTapCount by remember { mutableIntStateOf(0) }
    var showModeMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }

    val inOpenChat = !activeProjectName.isNullOrBlank()
    val showSidebarControls = !inOpenChat || wideLayout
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
                // Brand sheep icon only (5-tap Dev trigger)
                Image(
                    painter = painterResource(R.drawable.ic_utaru_logo),
                    contentDescription = "Utaru",
                    modifier = Modifier
                        .size(m.topBarLogo.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            brandTapCount += 1
                            if (brandTapCount >= 5) {
                                brandTapCount = 0
                                onBrandDevTap()
                            }
                        },
                )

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
                        modifier = Modifier.background(p.submenu),
                    ) {
                        DropdownMenuItem(
                            text = { Text(t(1178), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showModeMenu = false; onModeChange(SidebarMode.CHATS) },
                        )
                        DropdownMenuItem(
                            text = { Text(t(8), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showModeMenu = false; onModeChange(SidebarMode.PROJECTS) },
                        )
                    }
                }

                // Filter menu (Chats mode only)
                if (sidebarMode == SidebarMode.CHATS) {
                    Box {
                        UtaruIconBtn(
                            onClick = { showFilterMenu = true },
                            active = showArchived || state.showAllChats,
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = t(263),
                                tint = headerInk.fg,
                                modifier = Modifier.size(m.sidebarHeaderIcon.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showFilterMenu,
                            onDismissRequest = { showFilterMenu = false },
                            modifier = Modifier.background(p.submenu),
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Checkbox(checked = state.showAllChats, onCheckedChange = null)
                                        Text(t(2006), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg)
                                    }
                                },
                                onClick = { repo.updateShowAllChats(!state.showAllChats) },
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Checkbox(checked = showArchived, onCheckedChange = null)
                                        Text(t(1139), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg)
                                    }
                                },
                                onClick = { onToggleArchived() },
                            )
                        }
                    }
                }

                if (!inOpenChat) {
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
                            modifier = Modifier.background(p.submenu),
                        ) {
                            DropdownMenuItem(
                                text = { Text(t(10), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                onClick = { showAddMenu = false; onAddAccount() },
                            )
                            DropdownMenuItem(
                                text = { Text(t(9), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                onClick = { showAddMenu = false; onAddProject() },
                            )
                            DropdownMenuItem(
                                text = { Text(t(1212), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                onClick = { showAddMenu = false; onAddList() },
                            )
                            DropdownMenuItem(
                                text = { Text(t(804), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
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
                // Active chat identity: clickable account avatar + project name returns to main screen
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenChatHome)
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
                        Text(t(31), style = MaterialTheme.typography.labelSmall, color = headerInk.muted)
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

    var issueDialog by remember { mutableStateOf(false) }
    var resetDialog by remember { mutableStateOf(false) }
    var resetPendingKey by remember { mutableStateOf<String?>(null) }
    var resetBusy by remember { mutableStateOf(false) }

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

    if (usage == null || (sortedWindows.isEmpty() && !usage.unavailable && usage.issue.isNullOrBlank())) {
        return
    }

    val providerColor = resolveAccountAccent(profile.accent, profile.provider)
    val isStale = usage.stale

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
                onClick = { scope.launch { repo.refreshUsage(profile.id, force = true) } },
                onLongClick = {
                    if (profile.provider == "codex") {
                        resetPendingKey = UUID.randomUUID().toString()
                        resetDialog = true
                    }
                },
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when {
            sortedWindows.size >= 2 -> {
                // Two stacked rows: 5h on top, weekly on bottom; bar on left, % + countdown on right
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    sortedWindows.take(2).forEach { w ->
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
                                        .fillMaxWidth((w.remaining / 100f).coerceIn(0f, 1f))
                                        .background(providerColor),
                                )
                            }
                            Text(
                                text = "${w.remaining}%",
                                fontSize = m.topBarQuotaText.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ink.fg,
                                lineHeight = (m.topBarQuotaText + 1).sp,
                                maxLines = 1,
                            )
                            w.resetAt?.let { ra ->
                                if (ra > System.currentTimeMillis()) {
                                    Text(
                                        text = t.formatResetCountdown(ra),
                                        fontSize = (m.topBarQuotaText - 1).coerceAtLeast(8).sp,
                                        color = ink.muted,
                                        lineHeight = (m.topBarQuotaText + 1).sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            sortedWindows.size == 1 -> {
                // Single window (no 5h): % + countdown above bar
                val w = sortedWindows.first()
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${w.remaining}%",
                            fontSize = m.topBarQuotaText.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink.fg,
                            lineHeight = (m.topBarQuotaText + 1).sp,
                            maxLines = 1,
                        )
                        w.resetAt?.let { ra ->
                            if (ra > System.currentTimeMillis()) {
                                Text(
                                    text = t.formatResetCountdown(ra),
                                    fontSize = (m.topBarQuotaText - 1).coerceAtLeast(8).sp,
                                    color = ink.muted,
                                    lineHeight = (m.topBarQuotaText + 1).sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(68.dp)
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

        if (!usage.issue.isNullOrBlank()) {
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
    if (issueDialog) {
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { issueDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text("${profile.label} · ${t(53)}", style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(usage.issue.orEmpty(), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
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
                UtaruActionButton(onClick = {
                    issueDialog = false
                    scope.launch { repo.refreshUsage(profile.id, force = true) }
                }) { Text(t(54), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = {
                UtaruActionButton(onClick = { issueDialog = false }) { Text(t(27), style = MaterialTheme.typography.bodySmall) }
            },
        )
    }

    // Codex usage reset redemption dialog (with explicit confirmation + persisted idempotency key)
    if (resetDialog) {
        val winInk = p.windowInk
        val resets = usage.availableResets ?: 0
        AlertDialog(
            onDismissRequest = { if (!resetBusy) resetDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(283, "name" to profile.label), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(284, "count" to resets), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                    if (resets > 0) {
                        Text(t(286, "name" to profile.label), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    } else {
                        Text(t(290), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    }
                }
            },
            confirmButton = {
                if (resets > 0) {
                    UtaruActionButton(
                        enabled = !resetBusy,
                        accent = true,
                        onClick = {
                            val key = resetPendingKey ?: UUID.randomUUID().toString().also { resetPendingKey = it }
                            resetBusy = true
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.resetUsage(b, tok, profile.id, key) }
                                resetBusy = false
                                if (res != null) {
                                    val outcome = res.optString("outcome")
                                    val msg = when (outcome) {
                                        "redeemed" -> t(288)
                                        "noCredit" -> t(290)
                                        "nothingToReset" -> t(291)
                                        else -> t(288)
                                    }
                                    repo.setNotice(msg)
                                    repo.refreshUsage(profile.id, force = true)
                                    resetDialog = false
                                } else {
                                    repo.setNotice(t(282))
                                }
                            }
                        },
                    ) { Text(t(285), style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = {
                UtaruActionButton(enabled = !resetBusy, onClick = { resetDialog = false }) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
            },
        )
    }
}
