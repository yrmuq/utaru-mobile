package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.BotSummary
import io.github.yrmuq.utaru.mobile.data.ChatItem
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.ProjectItem
import io.github.yrmuq.utaru.mobile.data.ProjectListItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class SidebarMode { CHATS, PROJECTS }

@Composable
fun SidebarContent(
    state: AppUiState,
    repo: UtaruRepository,
    mode: SidebarMode,
    wideLayout: Boolean,
    devUnlocked: Boolean,
    selectedBotId: String?,
    selectedGithubRepo: String?,
    onModeChange: (SidebarMode) -> Unit,
    onOpenChat: (profileId: String, projectName: String, chatId: String?) -> Unit,
    onOpenSplitChat: (profileId: String, projectName: String, chatId: String?) -> Unit,
    onOpenBot: (botId: String) -> Unit,
    onCreateBot: () -> Unit,
    onSelectGithubRepo: (String?) -> Unit,
    onOpenSettings: (initialTab: String) -> Unit,
    onOpenAccountLogin: (ProfileItem) -> Unit,
    onOpenAccountStorage: (ProfileItem) -> Unit,
    onOpenOrchestrator: (ProfileItem) -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenDiff: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val sbInk = p.sidebarInk
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val baseUrl = repo.currentBaseUrl()

    var showModeMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var showSubagents by remember { mutableStateOf(false) }
    var showDevDialog by remember { mutableStateOf(false) }

    // Persisted collapse/expand maps seeded from ServerStore
    val collapsedAccounts = remember {
        mutableStateMapOf<String, Boolean>().apply {
            repo.store.collapsedAccounts.forEach { put(it, true) }
        }
    }
    val collapsedLists = remember {
        mutableStateMapOf<String, Boolean>().apply {
            repo.store.collapsedLists.forEach { put(it, true) }
        }
    }
    val expandedProjects = remember {
        mutableStateMapOf<String, Boolean>().apply {
            repo.store.expandedProjects.forEach { put(it, true) }
        }
    }
    val expandedArchives = remember { mutableStateMapOf<String, Boolean>() }
    var expandedChatRowId by remember { mutableStateOf<String?>(null) }

    // Modals opened directly from sidebar
    var accountEditorTarget by remember { mutableStateOf<Pair<Boolean, ProfileItem?>?>(null) }
    var deleteAccountTarget by remember { mutableStateOf<ProfileItem?>(null) }
    var logoutAccountTarget by remember { mutableStateOf<ProfileItem?>(null) }
    var newProjectTarget by remember { mutableStateOf<Pair<String?, String?>?>(null) } // (profileId, listId)
    var newProjectName by remember { mutableStateOf("") }
    var projectSettingsTarget by remember { mutableStateOf<ProjectItem?>(null) }
    var showNewListDialog by remember { mutableStateOf(false) }
    var listDialogName by remember { mutableStateOf("") }
    var renameListTarget by remember { mutableStateOf<ProjectListItem?>(null) }
    var deleteListTarget by remember { mutableStateOf<ProjectListItem?>(null) }
    var renameChatTarget by remember { mutableStateOf<Triple<String, String, ChatItem>?>(null) }
    var renameChatText by remember { mutableStateOf("") }
    var deleteChatTarget by remember { mutableStateOf<Triple<String, String, ChatItem>?>(null) }

    val profiles = state.state.profiles
    val profileById = remember(profiles) { profiles.associateBy { it.id } }
    val lists = remember(state.state.projectLists) { state.state.projectLists.sortedBy { it.position } }
    val validListIds = remember(lists) { lists.map { it.id }.toSet() }
    val validProfileIds = remember(profiles) { profiles.map { it.id }.toSet() }
    val query = searchQuery.trim().lowercase()

    fun toggleAccount(id: String) {
        val next = !(collapsedAccounts[id] ?: false)
        collapsedAccounts[id] = next
        repo.store.collapsedAccounts = collapsedAccounts.filterValues { it }.keys.toSet()
    }

    fun toggleList(id: String) {
        val next = !(collapsedLists[id] ?: false)
        collapsedLists[id] = next
        repo.store.collapsedLists = collapsedLists.filterValues { it }.keys.toSet()
    }

    fun toggleProject(name: String) {
        val next = !(expandedProjects[name] ?: false)
        expandedProjects[name] = next
        repo.store.expandedProjects = expandedProjects.filterValues { it }.keys.toSet()
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(p.sidebar)
            .navigationBarsPadding(),
    ) {
        // #sidebar-header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showModeMenu = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (mode == SidebarMode.CHATS) t(1178) else t(8),
                        style = MaterialTheme.typography.titleSmall,
                        color = sbInk.fg,
                    )
                    Text("▾", fontSize = 11.sp, color = sbInk.muted)
                }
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

            if (mode == SidebarMode.CHATS) {
                Box {
                    UtaruIconBtn(
                        onClick = { showFilterMenu = true },
                        active = showArchived || showSubagents || state.showAllChats,
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = t(263), tint = sbInk.fg, modifier = Modifier.size(15.dp))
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
                            onClick = { showArchived = !showArchived },
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Checkbox(checked = showSubagents, onCheckedChange = null)
                                    Text(t(2025), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg)
                                }
                            },
                            onClick = { showSubagents = !showSubagents },
                        )
                    }
                }

                UtaruIconBtn(onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }, active = showSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = t(1234), tint = sbInk.fg, modifier = Modifier.size(15.dp))
                }
            }

            Spacer(Modifier.weight(1f))

            if (mode == SidebarMode.CHATS) {
                Box {
                    UtaruActionButton(
                        onClick = { showAddMenu = true },
                        padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(t(1173), style = MaterialTheme.typography.bodySmall)
                    }
                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false },
                        modifier = Modifier.background(p.submenu),
                    ) {
                        DropdownMenuItem(
                            text = { Text(t(10), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showAddMenu = false; accountEditorTarget = true to null },
                        )
                        DropdownMenuItem(
                            text = { Text(t(9), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showAddMenu = false; newProjectName = ""; newProjectTarget = null to null },
                        )
                        DropdownMenuItem(
                            text = { Text(t(1212), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showAddMenu = false; listDialogName = ""; showNewListDialog = true },
                        )
                        DropdownMenuItem(
                            text = { Text(t(804), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showAddMenu = false; onCreateBot() },
                        )
                    }
                }
            }
        }
        UtaruDivider()

        // Search bar
        AnimatedVisibility(visible = showSearch && mode == SidebarMode.CHATS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                UtaruInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = t(1235),
                    modifier = Modifier.weight(1f),
                    trailing = if (searchQuery.isNotEmpty()) {
                        {
                            UtaruIconBtn(onClick = { searchQuery = "" }, size = 20.dp) {
                                Icon(Icons.Rounded.Close, t(27), tint = p.inputInk.muted, modifier = Modifier.size(13.dp))
                            }
                        }
                    } else null,
                )
            }
        }

        // Main sidebar scroll content
        if (mode == SidebarMode.PROJECTS) {
            GitHubSidebarList(
                repo = repo,
                selectedRepo = selectedGithubRepo,
                onSelectRepo = onSelectGithubRepo,
                onOpenVault = { onOpenSettings("vault") },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Recovery prompt banner if hidden chats detected
                if (state.state.recoveryCount > 0) {
                    item(key = "recovery-banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(p.warning.copy(alpha = 0.14f))
                                .border(1.dp, p.warning, RoundedCornerShape(7.dp))
                                .clickable { onOpenRecovery() }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${t(701)} (${state.state.recoveryCount})",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = p.warning,
                            )
                            Text("→", color = p.warning)
                        }
                    }
                }

                // Bots section (above accounts, matching web lore.md!)
                if (state.state.bots.isNotEmpty()) {
                    item(key = "bots-section") {
                        SidebarBotsBlock(
                            bots = state.state.bots,
                            layout = state.botLayout,
                            selectedBotId = selectedBotId,
                            onOpenBot = onOpenBot,
                            t = t,
                        )
                    }
                }

                // Account cards
                profiles.forEachIndexed { idx, profile ->
                    item(key = "acc_${profile.id}") {
                        val isCollapsed = collapsedAccounts[profile.id] == true && query.isEmpty()
                        val accountProjects = state.state.projects.filter {
                            it.profile == profile.id && (it.list == null || it.list !in validListIds)
                        }
                        val outlineColor = resolveAccountAccent(profile.accent, profile.provider)
                        var showAccMenu by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .drawBehind {
                                    val sideW = 2.dp.toPx()
                                    drawRoundRect(
                                        color = p.border,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                                    )
                                    drawLine(outlineColor, Offset(sideW / 2f, 4.dp.toPx()), Offset(sideW / 2f, size.height - 4.dp.toPx()), strokeWidth = sideW)
                                    drawLine(outlineColor, Offset(size.width - sideW / 2f, 4.dp.toPx()), Offset(size.width - sideW / 2f, size.height - 4.dp.toPx()), strokeWidth = sideW)
                                }
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                UtaruIconBtn(onClick = { toggleAccount(profile.id) }, size = 22.dp) {
                                    UtaruTreeCaret(expanded = !isCollapsed, color = sbInk.muted)
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { showAccMenu = true }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        UtaruAccountAvatar(profile.avatar, profile.provider, baseUrl, size = 20.dp)
                                        Text(
                                            text = profile.label,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = sbInk.fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (profile.deleting) {
                                            Text(t(78), style = MaterialTheme.typography.labelSmall, color = p.warning)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showAccMenu,
                                        onDismissRequest = { showAccMenu = false },
                                        modifier = Modifier.background(p.submenu),
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(t(9), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                            onClick = { showAccMenu = false; newProjectName = ""; newProjectTarget = profile.id to null },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(t(275), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                            onClick = { showAccMenu = false; accountEditorTarget = false to profile },
                                        )
                                        if (profile.provider == "antigravity") {
                                            DropdownMenuItem(
                                                text = { Text(t(1237), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                                onClick = { showAccMenu = false; onOpenAccountStorage(profile) },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t(1273), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                                onClick = { showAccMenu = false; onOpenOrchestrator(profile) },
                                            )
                                        }
                                        if (idx > 0) {
                                            DropdownMenuItem(
                                                text = { Text(t(257), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                                onClick = {
                                                    showAccMenu = false
                                                    scope.launch {
                                                        repo.runAuthed { b, tok ->
                                                            repo.api.post(b, "profiles/reorder", tok, JSONObject().put("profile", profile.id).put("before", profiles[idx - 1].id))
                                                        }
                                                        repo.refreshState()
                                                    }
                                                },
                                            )
                                        }
                                        if (idx < profiles.lastIndex) {
                                            DropdownMenuItem(
                                                text = { Text(t(258), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                                onClick = {
                                                    showAccMenu = false
                                                    val beforeId = if (idx + 2 < profiles.size) profiles[idx + 2].id else null
                                                    scope.launch {
                                                        repo.runAuthed { b, tok ->
                                                            repo.api.post(b, "profiles/reorder", tok, JSONObject().put("profile", profile.id).put("before", beforeId ?: JSONObject.NULL))
                                                        }
                                                        repo.refreshState()
                                                    }
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(if (profile.signedIn) t(1241) else t(37), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                            onClick = {
                                                showAccMenu = false
                                                if (profile.signedIn) logoutAccountTarget = profile else onOpenAccountLogin(profile)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(t(78), style = MaterialTheme.typography.bodySmall, color = p.error) },
                                            onClick = { showAccMenu = false; deleteAccountTarget = profile },
                                        )
                                    }
                                }

                                if (!profile.signedIn) {
                                    UtaruActionButton(
                                        onClick = { onOpenAccountLogin(profile) },
                                        padding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(t(37), style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    UtaruIconBtn(
                                        onClick = { newProjectName = ""; newProjectTarget = profile.id to null },
                                        size = 24.dp,
                                    ) {
                                        Icon(Icons.Rounded.Add, t(9), tint = sbInk.muted, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }

                            if (!isCollapsed) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                    if (accountProjects.isEmpty()) {
                                        Text(
                                            t(38),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = sbInk.muted,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    } else {
                                        accountProjects.forEach { proj ->
                                            SidebarProjectBlock(
                                                project = proj,
                                                state = state,
                                                profileById = profileById,
                                                baseUrl = baseUrl,
                                                t = t,
                                                expanded = expandedProjects[proj.name] == true || query.isNotEmpty(),
                                                archiveExpanded = expandedArchives[proj.name] == true,
                                                showArchived = showArchived,
                                                showSubagents = showSubagents,
                                                query = query,
                                                wideLayout = wideLayout,
                                                expandedChatRowId = expandedChatRowId,
                                                onToggleProject = { toggleProject(proj.name) },
                                                onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                                onExpandChatRow = { expandedChatRowId = if (expandedChatRowId == it) null else it },
                                                onOpenProjectSettings = { projectSettingsTarget = proj },
                                                onOpenDiff = { onOpenDiff(proj.name) },
                                                onOpenChat = onOpenChat,
                                                onOpenSplitChat = onOpenSplitChat,
                                                onRenameChat = { profId, ch -> renameChatText = ch.title; renameChatTarget = Triple(profId, proj.name, ch) },
                                                onToggleArchiveChat = { profId, ch ->
                                                    scope.launch {
                                                        repo.runAuthed { b, tok ->
                                                            repo.api.post(b, "chats/archive", tok, JSONObject().put("profile", profId).put("project", proj.name).put("id", ch.id).put("archived", !ch.archived))
                                                        }
                                                        repo.refreshState()
                                                    }
                                                },
                                                onDeleteChat = { profId, ch -> deleteChatTarget = Triple(profId, proj.name, ch) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Custom Project Lists
                lists.forEach { list ->
                    item(key = "list_${list.id}") {
                        val isCollapsed = collapsedLists[list.id] == true && query.isEmpty()
                        val listProjects = state.state.projects.filter { it.list == list.id }
                        var showListMenu by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                UtaruIconBtn(onClick = { toggleList(list.id) }, size = 22.dp) {
                                    UtaruTreeCaret(expanded = !isCollapsed, color = sbInk.muted)
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { showListMenu = true }.padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(p.selected),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text("≡", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.selectedInk.fg)
                                        }
                                        Text(list.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = sbInk.fg)
                                    }
                                    DropdownMenu(expanded = showListMenu, onDismissRequest = { showListMenu = false }, modifier = Modifier.background(p.submenu)) {
                                        DropdownMenuItem(
                                            text = { Text(t(9), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                            onClick = { showListMenu = false; newProjectName = ""; newProjectTarget = null to list.id },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(t(1366), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                            onClick = { showListMenu = false; listDialogName = list.name; renameListTarget = list },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(t(1215), style = MaterialTheme.typography.bodySmall, color = p.error) },
                                            onClick = { showListMenu = false; deleteListTarget = list },
                                        )
                                    }
                                }
                                UtaruIconBtn(onClick = { newProjectName = ""; newProjectTarget = null to list.id }, size = 24.dp) {
                                    Icon(Icons.Rounded.Add, t(9), tint = sbInk.muted, modifier = Modifier.size(15.dp))
                                }
                            }
                            if (!isCollapsed) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                    listProjects.forEach { proj ->
                                        SidebarProjectBlock(
                                            project = proj,
                                            state = state,
                                            profileById = profileById,
                                            baseUrl = baseUrl,
                                            t = t,
                                            expanded = expandedProjects[proj.name] == true || query.isNotEmpty(),
                                            archiveExpanded = expandedArchives[proj.name] == true,
                                            showArchived = showArchived,
                                            showSubagents = showSubagents,
                                            query = query,
                                            wideLayout = wideLayout,
                                            expandedChatRowId = expandedChatRowId,
                                            onToggleProject = { toggleProject(proj.name) },
                                            onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                            onExpandChatRow = { expandedChatRowId = if (expandedChatRowId == it) null else it },
                                            onOpenProjectSettings = { projectSettingsTarget = proj },
                                            onOpenDiff = { onOpenDiff(proj.name) },
                                            onOpenChat = onOpenChat,
                                            onOpenSplitChat = onOpenSplitChat,
                                            onRenameChat = { profId, ch -> renameChatText = ch.title; renameChatTarget = Triple(profId, proj.name, ch) },
                                            onToggleArchiveChat = { profId, ch ->
                                                scope.launch {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(b, "chats/archive", tok, JSONObject().put("profile", profId).put("project", proj.name).put("id", ch.id).put("archived", !ch.archived))
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onDeleteChat = { profId, ch -> deleteChatTarget = Triple(profId, proj.name, ch) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Purgatory (unassigned projects)
                val unassigned = state.state.projects.filter {
                    (it.profile == null || it.profile !in validProfileIds) && (it.list == null || it.list !in validListIds)
                }
                if (unassigned.isNotEmpty()) {
                    item(key = "purgatory") {
                        val isCollapsed = collapsedAccounts["__purgatory__"] == true && query.isEmpty()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                UtaruIconBtn(onClick = { toggleAccount("__purgatory__") }, size = 22.dp) {
                                    UtaruTreeCaret(expanded = !isCollapsed, color = sbInk.muted)
                                }
                                Text(t(17), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = sbInk.muted, modifier = Modifier.weight(1f))
                            }
                            if (!isCollapsed) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                    unassigned.forEach { proj ->
                                        SidebarProjectBlock(
                                            project = proj,
                                            state = state,
                                            profileById = profileById,
                                            baseUrl = baseUrl,
                                            t = t,
                                            expanded = expandedProjects[proj.name] == true || query.isNotEmpty(),
                                            archiveExpanded = expandedArchives[proj.name] == true,
                                            showArchived = showArchived,
                                            showSubagents = showSubagents,
                                            query = query,
                                            wideLayout = wideLayout,
                                            expandedChatRowId = expandedChatRowId,
                                            onToggleProject = { toggleProject(proj.name) },
                                            onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                            onExpandChatRow = { expandedChatRowId = if (expandedChatRowId == it) null else it },
                                            onOpenProjectSettings = { projectSettingsTarget = proj },
                                            onOpenDiff = { onOpenDiff(proj.name) },
                                            onOpenChat = onOpenChat,
                                            onOpenSplitChat = onOpenSplitChat,
                                            onRenameChat = { profId, ch -> renameChatText = ch.title; renameChatTarget = Triple(profId, proj.name, ch) },
                                            onToggleArchiveChat = { profId, ch ->
                                                scope.launch {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(b, "chats/archive", tok, JSONObject().put("profile", profId).put("project", proj.name).put("id", ch.id).put("archived", !ch.archived))
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onDeleteChat = { profId, ch -> deleteChatTarget = Triple(profId, proj.name, ch) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // #sidebar-footer — exact compact web footer: Settings (+ Dev) + CLI versions + App version
        UtaruDivider()
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                UtaruActionButton(
                    onClick = { onOpenSettings("main") },
                    modifier = Modifier.weight(1f),
                ) { Text(t(295), style = MaterialTheme.typography.bodySmall) }
                if (devUnlocked) {
                    UtaruActionButton(onClick = { showDevDialog = true }) {
                        Text("Dev", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // #cli-versions
            state.state.releases.forEach { rel ->
                val provColor = providerDefaultAccent(rel.provider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UtaruStatusDot(color = provColor, size = 6.dp)
                    Text(
                        text = if (rel.provider == "codex") "Codex" else "Antigravity",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = sbInk.fg,
                        modifier = Modifier.width(72.dp),
                    )
                    Text(
                        text = rel.current.ifBlank { t(58) },
                        style = MaterialTheme.typography.labelSmall,
                        color = sbInk.muted,
                        maxLines = 1,
                    )
                    Spacer(Modifier.weight(1f))
                    when {
                        rel.updating -> {
                            LinearProgressIndicator(
                                progress = { ((rel.updatePercent ?: 0) / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.width(64.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = provColor,
                                trackColor = p.buttons,
                            )
                        }
                        rel.available && rel.latest.isNotBlank() -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(p.success)
                                    .clickable(enabled = !rel.busy) {
                                        scope.launch {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "cli/update", tok, JSONObject().put("provider", rel.provider)) }
                                            repo.refreshState()
                                        }
                                    }
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text("↑ ${rel.latest}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = p.successInk.fg, maxLines = 1)
                            }
                        }
                        !rel.error.isNullOrBlank() -> {
                            Text("!", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.error)
                        }
                    }
                }
            }

            // #app-version
            val serverVer = state.state.appRelease?.current?.takeIf { it.isNotBlank() } ?: state.serverInfo?.version
            if (!serverVer.isNullOrBlank()) {
                UtaruDivider(alpha = 0.5f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UtaruStatusDot(color = p.accent, size = 6.dp)
                    Text("Utaru", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = sbInk.fg)
                    Text(serverVer, style = MaterialTheme.typography.labelSmall, color = sbInk.muted)
                    Spacer(Modifier.weight(1f))
                    val appRel = state.state.appRelease
                    if (appRel?.available == true && appRel.latest.isNotBlank()) {
                        Text(
                            text = "↑ ${appRel.latest}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = p.link,
                            modifier = Modifier.clickable {
                                if (appRel.url.startsWith("https://")) {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, appRel.url.toUri())) }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    // --- Direct Sidebar Modals ---

    accountEditorTarget?.let { (_, editing) ->
        AccountEditorDialog(
            repo = repo,
            editing = editing,
            onDismiss = { accountEditorTarget = null },
            onSaved = { accountEditorTarget = null },
        )
    }

    deleteAccountTarget?.let { prof ->
        ExactNameDeleteDialog(
            title = t(78),
            warning = t(79),
            expectedName = prof.label,
            t = t,
            onConfirm = { exact ->
                deleteAccountTarget = null
                scope.launch {
                    repo.runAuthed { b, tok ->
                        repo.api.post(b, "profiles/delete", tok, JSONObject().put("profile", prof.id).put("confirm", exact))
                    }
                    repo.refreshState()
                }
            },
            onDismiss = { deleteAccountTarget = null },
        )
    }

    logoutAccountTarget?.let { prof ->
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { logoutAccountTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1242, "name" to prof.label), style = MaterialTheme.typography.titleSmall) },
            text = { Text(t(1243), style = MaterialTheme.typography.bodySmall, color = winInk.muted) },
            confirmButton = {
                UtaruActionButton(danger = true, onClick = {
                    logoutAccountTarget = null
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "profiles/logout", tok, JSONObject().put("profile", prof.id)) }
                        repo.refreshState()
                    }
                }) { Text(t(1241), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { logoutAccountTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    newProjectTarget?.let { (profId, listId) ->
        val winInk = p.windowInk
        var selectedProf by remember(profId) { mutableStateOf(profId) }
        var selectedList by remember(listId) { mutableStateOf(listId) }
        AlertDialog(
            onDismissRequest = { newProjectTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(9), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruInputField(value = newProjectName, onValueChange = { newProjectName = it }, placeholder = t(18))
                    Text(t(19), style = MaterialTheme.typography.labelMedium, color = winInk.muted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        UtaruActionButton(onClick = { selectedProf = null }, selected = selectedProf == null) { Text(t(17), style = MaterialTheme.typography.labelMedium) }
                        profiles.forEach { prof ->
                            UtaruActionButton(onClick = { selectedProf = prof.id }, selected = selectedProf == prof.id) { Text(prof.label, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                    if (lists.isNotEmpty()) {
                        Text(t(1211), style = MaterialTheme.typography.labelMedium, color = winInk.muted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            UtaruActionButton(onClick = { selectedList = null }, selected = selectedList == null) { Text("—", style = MaterialTheme.typography.labelMedium) }
                            lists.forEach { pl ->
                                UtaruActionButton(onClick = { selectedList = pl.id }, selected = selectedList == pl.id) { Text(pl.name, style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = newProjectName.isNotBlank(), accent = true, onClick = {
                    val name = newProjectName.trim()
                    newProjectTarget = null
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(
                                b,
                                "projects",
                                tok,
                                JSONObject().put("name", name)
                                    .put("profile", selectedProf ?: JSONObject.NULL)
                                    .put("list", selectedList ?: JSONObject.NULL),
                            )
                        }
                        repo.refreshState()
                    }
                }) { Text(t(299), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { newProjectTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    projectSettingsTarget?.let { proj ->
        ProjectSettingsDialog(
            project = proj,
            state = state,
            repo = repo,
            onOpenDiff = onOpenDiff,
            onDismiss = { projectSettingsTarget = null },
        )
    }

    if (showNewListDialog || renameListTarget != null) {
        val winInk = p.windowInk
        val renaming = renameListTarget
        AlertDialog(
            onDismissRequest = { showNewListDialog = false; renameListTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(if (renaming == null) t(1212) else t(1366), style = MaterialTheme.typography.titleSmall) },
            text = { UtaruInputField(value = listDialogName, onValueChange = { listDialogName = it }, placeholder = t(1213)) },
            confirmButton = {
                UtaruActionButton(enabled = listDialogName.isNotBlank(), accent = true, onClick = {
                    val name = listDialogName.trim()
                    showNewListDialog = false; renameListTarget = null
                    scope.launch {
                        if (renaming == null) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "project-lists", tok, JSONObject().put("name", name)) }
                        } else {
                            repo.runAuthed { b, tok -> repo.api.post(b, "project-lists/rename", tok, JSONObject().put("id", renaming.id).put("name", name)) }
                        }
                        repo.refreshState()
                    }
                }) { Text(if (renaming == null) t(299) else t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showNewListDialog = false; renameListTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    deleteListTarget?.let { pl ->
        val winInk = p.windowInk
        val count = state.state.projects.count { it.list == pl.id }
        AlertDialog(
            onDismissRequest = { deleteListTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1215), style = MaterialTheme.typography.titleSmall) },
            text = { Text(if (count > 0) t(1216, "count" to count) else t(1217), style = MaterialTheme.typography.bodySmall, color = winInk.muted) },
            confirmButton = {
                UtaruActionButton(danger = true, onClick = {
                    deleteListTarget = null
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "project-lists/delete", tok, JSONObject().put("id", pl.id)) }
                        repo.refreshState()
                    }
                }) { Text(t(29), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { deleteListTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    renameChatTarget?.let { (profId, projName, ch) ->
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { renameChatTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(47), style = MaterialTheme.typography.titleSmall) },
            text = { UtaruInputField(value = renameChatText, onValueChange = { renameChatText = it }, placeholder = t(48)) },
            confirmButton = {
                UtaruActionButton(enabled = renameChatText.isNotBlank(), accent = true, onClick = {
                    val title = renameChatText.trim()
                    renameChatTarget = null
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "chats/title", tok, JSONObject().put("profile", profId).put("project", projName).put("id", ch.id).put("title", title))
                        }
                        repo.refreshState()
                    }
                }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { renameChatTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    deleteChatTarget?.let { (profId, projName, ch) ->
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { deleteChatTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(292), style = MaterialTheme.typography.titleSmall) },
            text = { Text(t(51), style = MaterialTheme.typography.bodySmall, color = winInk.muted) },
            confirmButton = {
                UtaruActionButton(danger = true, onClick = {
                    deleteChatTarget = null
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "chats/delete", tok, JSONObject().put("profile", profId).put("project", projName).put("id", ch.id).put("confirm", true))
                        }
                        repo.refreshState()
                    }
                }) { Text(t(29), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { deleteChatTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    if (showDevDialog) {
        val winInk = p.windowInk
        AlertDialog(
            onDismissRequest = { showDevDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text("Dev", style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruActionButton(onClick = { showDevDialog = false; onOpenRecovery() }, modifier = Modifier.fillMaxWidth()) {
                        Text(t(701), style = MaterialTheme.typography.bodySmall)
                    }
                    UtaruActionButton(onClick = { showDevDialog = false; repo.openThemeDemo() }, modifier = Modifier.fillMaxWidth()) {
                        Text(t(432), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { UtaruActionButton(onClick = { showDevDialog = false }) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
        )
    }
}

@Composable
private fun SidebarBotsBlock(
    bots: List<BotSummary>,
    layout: String,
    selectedBotId: String?,
    onOpenBot: (String) -> Unit,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
) {
    val p = LocalUtaruColors.current
    val sbInk = p.sidebarInk
    if (layout == "vertical") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, p.border, RoundedCornerShape(8.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            bots.forEach { bot ->
                val isSelected = bot.id == selectedBotId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) p.selected else Color.Transparent)
                        .clickable { onOpenBot(bot.id) }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    UtaruBotAvatar(bot.avatar, size = 24.dp)
                    Text(
                        text = bot.title.ifBlank { bot.alias.ifBlank { t(1175) } },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isSelected) p.selectedInk.fg else sbInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (bot.paused) Text("Ⅱ", fontSize = 11.sp, color = sbInk.muted)
                    if (bot.approval) UtaruStatusDot(color = p.warning, size = 8.dp)
                    else if (bot.unread > 0) UtaruStatusDot(color = sbInk.fg, size = 7.dp)
                }
            }
        }
    } else {
        // Circular portrait avatar strip (.bot-grid)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            bots.forEach { bot ->
                val isSelected = bot.id == selectedBotId
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(if (isSelected) 2.dp else 1.dp, if (isSelected) p.link else p.border, CircleShape)
                        .clickable { onOpenBot(bot.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    UtaruBotAvatar(bot.avatar, size = 38.dp)
                    if (bot.paused) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(p.sidebar)
                                .border(1.dp, p.border, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Ⅱ", fontSize = 8.sp, color = sbInk.muted)
                        }
                    } else if (bot.approval || bot.unread > 0 || bot.activity == "working") {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (bot.approval) p.warning else if (bot.activity == "working") p.success else p.link)
                                .border(1.dp, p.sidebar, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarProjectBlock(
    project: ProjectItem,
    state: AppUiState,
    profileById: Map<String, ProfileItem>,
    baseUrl: String?,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
    expanded: Boolean,
    archiveExpanded: Boolean,
    showArchived: Boolean,
    showSubagents: Boolean,
    query: String,
    wideLayout: Boolean,
    expandedChatRowId: String?,
    onToggleProject: () -> Unit,
    onToggleArchive: () -> Unit,
    onExpandChatRow: (String) -> Unit,
    onOpenProjectSettings: () -> Unit,
    onOpenDiff: () -> Unit,
    onOpenChat: (String, String, String?) -> Unit,
    onOpenSplitChat: (String, String, String?) -> Unit,
    onRenameChat: (String, ChatItem) -> Unit,
    onToggleArchiveChat: (String, ChatItem) -> Unit,
    onDeleteChat: (String, ChatItem) -> Unit,
) {
    val p = LocalUtaruColors.current
    val sbInk = p.sidebarInk
    var showProjMenu by remember { mutableStateOf(false) }

    val matchingChats = project.chats.filter { ch ->
        val matchesAccount = state.showAllChats || project.profile == null || ch.profile == project.profile
        val matchesSub = showSubagents || !ch.subagent
        val matchesQuery = query.isEmpty() || ch.title.lowercase().contains(query) || project.name.lowercase().contains(query)
        matchesAccount && matchesSub && matchesQuery
    }
    if (query.isNotEmpty() && !project.name.lowercase().contains(query) && matchingChats.isEmpty()) return

    val activeChats = matchingChats.filter { !it.archived }
    val archivedChats = matchingChats.filter { it.archived }
    val liveSessions = state.state.sessions.filter { s ->
        s.project == project.name && (s.chat == null || project.chats.none { it.id == s.chat })
    }
    val hasActive = state.activeChat?.projectName == project.name

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .padding(start = 6.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            UtaruIconBtn(onClick = onToggleProject, size = 20.dp) {
                UtaruTreeCaret(expanded = expanded, color = sbInk.muted)
            }
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showProjMenu = true }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (hasActive) FontWeight.Bold else FontWeight.SemiBold),
                        color = sbInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (project.note.isNotBlank()) {
                        Text(
                            text = project.note,
                            style = MaterialTheme.typography.labelSmall,
                            color = sbInk.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                DropdownMenu(expanded = showProjMenu, onDismissRequest = { showProjMenu = false }, modifier = Modifier.background(p.submenu)) {
                    if (project.profile != null) {
                        DropdownMenuItem(
                            text = { Text(t(32), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showProjMenu = false; onOpenChat(project.profile, project.name, null) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(t(293), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                        onClick = { showProjMenu = false; onOpenProjectSettings() },
                    )
                    DropdownMenuItem(
                        text = { Text(t(1227), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                        onClick = { showProjMenu = false; onOpenDiff() },
                    )
                }
            }
            if (project.profile != null) {
                UtaruIconBtn(onClick = { onOpenChat(project.profile, project.name, null) }, size = 22.dp) {
                    Icon(Icons.Rounded.Add, t(32), tint = sbInk.muted, modifier = Modifier.size(14.dp))
                }
            }
        }

        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 1.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                liveSessions.forEach { sess ->
                    val isSelected = state.activeChat?.sessionId == sess.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) p.selected else Color.Transparent)
                            .clickable { onOpenChat(sess.profile, project.name, sess.chat) }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        UtaruActivityDot(sess.status, activeColor = if (isSelected) p.selectedInk.fg else sbInk.fg, mutedColor = sbInk.muted)
                        Text(t(32), style = MaterialTheme.typography.bodySmall, color = if (isSelected) p.selectedInk.fg else sbInk.fg)
                    }
                }

                if (activeChats.isEmpty() && liveSessions.isEmpty()) {
                    Text(
                        t(34),
                        style = MaterialTheme.typography.labelSmall,
                        color = sbInk.muted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }

                activeChats.forEach { ch ->
                    val sess = state.state.sessions.firstOrNull { it.chat == ch.id && it.project == project.name }
                    val activity = when {
                        sess?.status == "working" || sess?.status == "busy" -> "working"
                        sess?.status == "waiting" -> "waiting"
                        ch.unread -> "unread"
                        else -> "idle"
                    }
                    SidebarChatRow(
                        chat = ch,
                        project = project,
                        activity = activity,
                        isSelected = state.activeChat?.chatId == ch.id && state.activeChat.projectName == project.name,
                        ownerProfile = profileById[ch.profile],
                        baseUrl = baseUrl,
                        t = t,
                        wideLayout = wideLayout,
                        actionsExpanded = expandedChatRowId == ch.id,
                        onToggleActions = { onExpandChatRow(ch.id) },
                        onClick = { onOpenChat(ch.profile, project.name, ch.id) },
                        onSplit = { onOpenSplitChat(ch.profile, project.name, ch.id) },
                        onRename = { onRenameChat(ch.profile, ch) },
                        onArchive = { onToggleArchiveChat(ch.profile, ch) },
                        onDelete = { onDeleteChat(ch.profile, ch) },
                    )
                }

                if (showArchived && archivedChats.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleArchive() }
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        UtaruTreeCaret(expanded = archiveExpanded, color = sbInk.muted, size = 8.dp)
                        Text(t(35, "count" to archivedChats.size), style = MaterialTheme.typography.labelSmall, color = sbInk.muted)
                    }
                    if (archiveExpanded) {
                        archivedChats.forEach { ch ->
                            SidebarChatRow(
                                chat = ch,
                                project = project,
                                activity = if (ch.unread) "unread" else "idle",
                                isSelected = state.activeChat?.chatId == ch.id && state.activeChat.projectName == project.name,
                                ownerProfile = profileById[ch.profile],
                                baseUrl = baseUrl,
                                t = t,
                                wideLayout = wideLayout,
                                actionsExpanded = expandedChatRowId == ch.id,
                                onToggleActions = { onExpandChatRow(ch.id) },
                                onClick = { onOpenChat(ch.profile, project.name, ch.id) },
                                onSplit = { onOpenSplitChat(ch.profile, project.name, ch.id) },
                                onRename = { onRenameChat(ch.profile, ch) },
                                onArchive = { onToggleArchiveChat(ch.profile, ch) },
                                onDelete = { onDeleteChat(ch.profile, ch) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarChatRow(
    chat: ChatItem,
    project: ProjectItem,
    activity: String,
    isSelected: Boolean,
    ownerProfile: ProfileItem?,
    baseUrl: String?,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
    wideLayout: Boolean,
    actionsExpanded: Boolean,
    onToggleActions: () -> Unit,
    onClick: () -> Unit,
    onSplit: () -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val fg = if (isSelected) p.selectedInk.fg else p.sidebarInk.fg
    val muted = if (isSelected) p.selectedInk.muted else p.sidebarInk.muted
    val isForeign = project.profile != null && chat.profile != project.profile

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) p.selected else Color.Transparent)
            .border(1.dp, if (isSelected) p.border else Color.Transparent, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        UtaruActivityDot(activity, activeColor = fg, mutedColor = muted)
        if (chat.subagent) {
            Text("↳", fontSize = 12.sp, color = p.link)
        }
        if (isForeign && ownerProfile != null) {
            UtaruAccountAvatar(ownerProfile.avatar, ownerProfile.provider, baseUrl, size = 15.dp)
        }
        Text(
            text = chat.title.ifBlank { t(30) },
            style = MaterialTheme.typography.bodySmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isForeign) {
            Text(t(31), style = MaterialTheme.typography.labelSmall, color = muted, maxLines = 1)
        }

        // Collapsible action tray matching web .chat-row-actions
        if (actionsExpanded) {
            UtaruIconBtn(onClick = onRename, size = 22.dp) {
                Icon(Icons.Rounded.Edit, t(47), tint = muted, modifier = Modifier.size(13.dp))
            }
            if (wideLayout) {
                UtaruIconBtn(onClick = onSplit, size = 22.dp) {
                    Icon(Icons.Rounded.VerticalSplit, t(1270), tint = muted, modifier = Modifier.size(13.dp))
                }
            }
            UtaruIconBtn(onClick = onArchive, size = 22.dp) {
                Icon(
                    if (chat.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    if (chat.archived) t(50) else t(49),
                    tint = muted,
                    modifier = Modifier.size(13.dp),
                )
            }
            UtaruIconBtn(onClick = onDelete, size = 22.dp) {
                Icon(Icons.Rounded.Delete, t(292), tint = p.error, modifier = Modifier.size(13.dp))
            }
        }
        UtaruIconBtn(onClick = onToggleActions, size = 20.dp) {
            Text(if (actionsExpanded) "▸" else "◂", fontSize = 10.sp, color = muted)
        }
    }
}
