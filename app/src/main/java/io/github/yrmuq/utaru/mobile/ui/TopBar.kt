package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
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
 * Persistent Utaru #topbar with brand logo (or active chat avatar + project name inside a chat)
 * and horizontally scrollable #usage-strip of per-account quota cards.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UtaruTopBar(
    state: AppUiState,
    repo: UtaruRepository,
    focusedProfileId: String? = null,
    activeChatProfile: ProfileItem? = null,
    activeProjectName: String? = null,
    activeChatReadOnly: Boolean = false,
    onBrandDevTap: () -> Unit = {},
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val headerInk = p.headerInk
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val baseUrl = repo.currentBaseUrl()

    var brandTapCount by remember { mutableIntStateOf(0) }
    var issueDialog by remember { mutableStateOf<Pair<ProfileItem, UsageSnapshot>?>(null) }
    var resetDialog by remember { mutableStateOf<Pair<ProfileItem, UsageSnapshot>?>(null) }
    var resetPendingKey by remember { mutableStateOf<String?>(null) }
    var resetBusy by remember { mutableStateOf(false) }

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
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val inOpenChat = !activeProjectName.isNullOrBlank()

            if (inOpenChat) {
                // Active chat identity: account avatar + project name (replaces Utaru logo)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.widthIn(max = 180.dp),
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
                    )
                    if (activeChatReadOnly) {
                        Text(t(31), style = MaterialTheme.typography.labelSmall, color = headerInk.muted)
                    }
                }
            } else {
                // Brand logo + Utaru
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable {
                        brandTapCount += 1
                        if (brandTapCount >= 5) {
                            brandTapCount = 0
                            onBrandDevTap()
                        }
                    },
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_utaru_logo),
                        contentDescription = "Utaru",
                        modifier = Modifier.size(m.topBarLogo.dp).clip(RoundedCornerShape(6.dp)),
                    )
                    Text(
                        text = "Utaru",
                        fontSize = m.topBarBrandText.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = headerInk.fg,
                    )
                }
            }

            // #usage-strip (inside an active chat, show only that chat's account limits without avatar)
            val signedInProfiles = state.state.profiles.filter {
                it.signedIn && (focusedProfileId == null || it.id == focusedProfileId)
            }
            if (signedInProfiles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    signedInProfiles.forEach { profile ->
                        val usage = state.usages[profile.id]
                        val providerColor = resolveAccountAccent(profile.accent, profile.provider)
                        val isStale = usage?.stale == true
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(min = if (inOpenChat) 124.dp else 156.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.header)
                                .drawBehind {
                                    // Top/bottom 1dp border (dashed if stale) + 2dp left/right provider stripe
                                    val strokeW = 1.dp.toPx()
                                    val sideW = 2.dp.toPx()
                                    val effect = if (isStale) PathEffect.dashPathEffect(floatArrayOf(6f, 4f)) else null
                                    drawRoundRect(
                                        color = p.border,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                                        style = Stroke(width = strokeW, pathEffect = effect),
                                    )
                                    drawLine(providerColor, Offset(sideW / 2f, 4.dp.toPx()), Offset(sideW / 2f, size.height - 4.dp.toPx()), strokeWidth = sideW)
                                    drawLine(providerColor, Offset(size.width - sideW / 2f, 4.dp.toPx()), Offset(size.width - sideW / 2f, size.height - 4.dp.toPx()), strokeWidth = sideW)
                                }
                                .combinedClickable(
                                    onClick = { scope.launch { repo.refreshUsage(profile.id, force = true) } },
                                    onLongClick = {
                                        if (profile.provider == "codex" && usage != null) {
                                            resetPendingKey = UUID.randomUUID().toString()
                                            resetDialog = profile to usage
                                        }
                                    },
                                )
                                .padding(horizontal = 9.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (!inOpenChat) {
                                    UtaruAccountAvatar(profile.avatar, profile.provider, baseUrl, size = m.topBarQuotaAvatar.dp)
                                }
                                Text(
                                    text = profile.label,
                                    fontSize = m.topBarQuotaName.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = headerInk.fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 96.dp),
                                )
                            }

                            if (usage != null && usage.windows.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    usage.windows.forEach { w ->
                                        Column(
                                            modifier = Modifier.widthIn(min = 52.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = localizeWindowLabel(w.label, t),
                                                    fontSize = m.topBarQuotaText.sp,
                                                    color = headerInk.muted,
                                                    lineHeight = (m.topBarQuotaText + 2).sp,
                                                )
                                                Text(
                                                    text = "${w.remaining}%",
                                                    fontSize = m.topBarQuotaText.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = headerInk.fg,
                                                    lineHeight = (m.topBarQuotaText + 2).sp,
                                                )
                                                w.resetAt?.let { ra ->
                                                    if (ra > System.currentTimeMillis()) {
                                                        Text(
                                                            text = t.formatResetCountdown(ra),
                                                            fontSize = (m.topBarQuotaText - 1).coerceAtLeast(8).sp,
                                                            color = headerInk.muted,
                                                            lineHeight = (m.topBarQuotaText + 1).sp,
                                                        )
                                                    }
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(56.dp)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(p.buttons),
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
                                }
                            } else if (usage?.unavailable == true) {
                                Text(t(52), fontSize = m.topBarQuotaText.sp, color = headerInk.muted)
                            }

                            if (!usage?.issue.isNullOrBlank()) {
                                val sevColor = if (usage?.stale == true) p.warning else p.error
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, sevColor, CircleShape)
                                        .clickable { issueDialog = profile to usage!! },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("!", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = sevColor)
                                }
                            } else {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = t(54),
                                    tint = headerInk.muted,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        UtaruDivider()
    }

    // #usage-issue-popover dialog
    issueDialog?.let { (profile, usage) ->
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { issueDialog = null },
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
                    issueDialog = null
                    scope.launch { repo.refreshUsage(profile.id, force = true) }
                }) { Text(t(54), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = {
                UtaruActionButton(onClick = { issueDialog = null }) { Text(t(27), style = MaterialTheme.typography.bodySmall) }
            },
        )
    }

    // Codex usage reset redemption dialog (with explicit confirmation + persisted idempotency key)
    resetDialog?.let { (profile, usage) ->
        val winInk = p.windowInk
        val resets = usage.availableResets ?: 0
        AlertDialog(
            onDismissRequest = { if (!resetBusy) resetDialog = null },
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
                                    resetDialog = null
                                } else {
                                    repo.setNotice(t(282))
                                }
                            }
                        },
                    ) { Text(t(285), style = MaterialTheme.typography.bodySmall) }
                }
            },
            dismissButton = {
                UtaruActionButton(enabled = !resetBusy, onClick = { resetDialog = null }) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
            },
        )
    }
}

private fun localizeWindowLabel(raw: String, t: io.github.yrmuq.utaru.mobile.data.I18n): String {
    val clean = raw.trim().lowercase()
    val hMatch = Regex("^(\\d+)h$").matchEntire(clean)
    if (hMatch != null) return t(382, "count" to hMatch.groupValues[1])
    val dMatch = Regex("^(\\d+)d$").matchEntire(clean)
    if (dMatch != null) {
        val d = dMatch.groupValues[1].toIntOrNull() ?: 0
        return if (d == 7) t(383, "count" to 1) else t(394, "count" to d)
    }
    val wMatch = Regex("^(\\d+)w$").matchEntire(clean)
    if (wMatch != null) return t(383, "count" to wMatch.groupValues[1])
    return raw
}
