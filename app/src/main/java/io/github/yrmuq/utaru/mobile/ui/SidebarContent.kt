package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VerticalSplit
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

enum class SidebarCreateAction { ACCOUNT, PROJECT, LIST }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SidebarContent(
    state: AppUiState,
    repo: UtaruRepository,
    mode: SidebarMode,
    wideLayout: Boolean,
    showArchived: Boolean,
    pendingCreateAction: SidebarCreateAction?,
    onConsumeCreateAction: () -> Unit,
    selectedBotId: String?,
    selectedGithubRepo: String?,
    githubController: GitHubProjectsController,
    onOpenChat: (profileId: String, projectName: String, chatId: String?) -> Unit,
    onOpenSplitChat: (profileId: String, projectName: String, chatId: String?) -> Unit,
    onRestartChat: (profileId: String, projectName: String, chatId: String) -> Unit,
    onOpenBot: (botId: String) -> Unit,
    onCreateBot: () -> Unit = {},
    onSelectGithubRepo: (String?) -> Unit,
    onOpenSettings: (initialTab: String) -> Unit,
    onOpenAccountLogin: (ProfileItem) -> Unit,
    onOpenRecovery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val sbInk = p.sidebarInk
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val baseUrl = repo.currentBaseUrl()

    val searchFocus = remember { FocusRequester() }
    var searchFocused by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val sidebarListState = rememberLazyListState()
    var pullDownAccumPx by remember { mutableFloatStateOf(0f) }
    var toggledInGesture by remember { mutableStateOf(false) }
    val pullToggleThresholdPx = with(density) { 195.dp.toPx() }
    val currentFocusManager by rememberUpdatedState(focusManager)
    val currentKeyboardController by rememberUpdatedState(keyboardController)

    val pullSearchConnection = remember(mode, pullToggleThresholdPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (
                    source == NestedScrollSource.UserInput &&
                    mode == SidebarMode.CHATS &&
                    sidebarListState.firstVisibleItemIndex == 0 &&
                    sidebarListState.firstVisibleItemScrollOffset == 0
                ) {
                    if (available.y > 0f && !toggledInGesture) {
                        pullDownAccumPx += available.y
                        if (pullDownAccumPx >= pullToggleThresholdPx) {
                            if (searchQuery.isNotEmpty() || searchFocused) {
                                searchQuery = ""
                                currentKeyboardController?.hide()
                                currentFocusManager.clearFocus(force = true)
                            } else {
                                searchFocus.requestFocus()
                            }
                            pullDownAccumPx = 0f
                            toggledInGesture = true
                        }
                    } else if (available.y < 0f) {
                        pullDownAccumPx = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pullDownAccumPx = 0f
                toggledInGesture = false
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                pullDownAccumPx = 0f
                toggledInGesture = false
                return Velocity.Zero
            }
        }
    }

    BackHandler(enabled = mode == SidebarMode.CHATS && (searchFocused || searchQuery.isNotEmpty())) {
        currentFocusManager.clearFocus(force = true)
        searchQuery = ""
    }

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
    var botsCollapsed by remember { mutableStateOf(repo.store.botsCollapsed) }
    val expandedProjects = remember {
        mutableStateMapOf<String, Boolean>().apply {
            repo.store.expandedProjects.forEach { put(it, true) }
        }
    }
    val expandedArchives = remember { mutableStateMapOf<String, Boolean>() }

    // Modals opened directly from sidebar
    var accountEditorTarget by remember { mutableStateOf<Pair<Boolean, ProfileItem?>?>(null) }
    var deleteAccountTarget by remember { mutableStateOf<ProfileItem?>(null) }
    var logoutAccountTarget by remember { mutableStateOf<ProfileItem?>(null) }
    var newProjectTarget by remember { mutableStateOf<Pair<String?, String?>?>(null) } // (profileId, listId)
    var newProjectName by remember { mutableStateOf("") }
    var projectSettingsTarget by remember { mutableStateOf<ProjectItem?>(null) }
        var folder by remember(mode, state.serverEpoch) { mutableStateOf<String?>(null) }
        var folderDiff by remember(state.serverEpoch) { mutableStateOf<String?>(null) }
    var showNewListDialog by remember { mutableStateOf(false) }
    var listDialogName by remember { mutableStateOf("") }
    var listDialogEmoji by remember { mutableStateOf<String?>(null) }
    var showListEmojiPicker by remember { mutableStateOf(false) }
    var renameListTarget by remember { mutableStateOf<ProjectListItem?>(null) }
    var deleteListTarget by remember { mutableStateOf<ProjectListItem?>(null) }
    var renameChatTarget by remember { mutableStateOf<Triple<String, String, ChatItem>?>(null) }
    var renameChatText by remember { mutableStateOf("") }
    var deleteChatTarget by remember { mutableStateOf<Triple<String, String, ChatItem>?>(null) }

    LaunchedEffect(pendingCreateAction) {
        when (pendingCreateAction) {
            SidebarCreateAction.ACCOUNT -> {
                accountEditorTarget = true to null
                onConsumeCreateAction()
            }
            SidebarCreateAction.PROJECT -> {
                newProjectName = ""
                newProjectTarget = null to null
                onConsumeCreateAction()
            }
            SidebarCreateAction.LIST -> {
                listDialogName = ""
                listDialogEmoji = null
                showNewListDialog = true
                onConsumeCreateAction()
            }
            null -> Unit
        }
    }

    val profiles = state.state.profiles
    val profileById = remember(profiles) { profiles.associateBy { it.id } }
    val lists = remember(state.state.projectLists) { state.state.projectLists.sortedBy { it.position } }
    val validListIds = remember(lists) { lists.map { it.id }.toSet() }
    val validProfileIds = remember(profiles) { profiles.map { it.id }.toSet() }
    val query = searchQuery.trim().lowercase()

    fun archiveChat(profile: String, project: String, chat: ChatItem) {
        scope.launch {
            repo.runAuthed { b, tok ->
                val request = JSONObject().put("profile", profile).put("project", project)
                    .put("id", chat.id).put("archived", !chat.archived)
                repo.api.post(b, "chats/archive", tok, request)
            }
            repo.refreshState()
        }
    }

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

    fun reorderProjectInContainer(
        siblings: List<ProjectItem>,
        idx: Int,
        moveUp: Boolean,
        containerProfileId: String?,
        containerListId: String?,
    ) {
        val proj = siblings.getOrNull(idx) ?: return
        val beforeName = if (moveUp) {
            if (idx <= 0) return
            siblings[idx - 1].name
        } else {
            if (idx >= siblings.lastIndex) return
            if (idx + 2 < siblings.size) siblings[idx + 2].name else null
        }
        scope.launch {
            repo.runAuthed { b, tok ->
                repo.api.post(
                    b,
                    "projects/reorder",
                    tok,
                    JSONObject()
                        .put("name", proj.name)
                        .put("profile", containerProfileId ?: JSONObject.NULL)
                        .put("list", containerListId ?: JSONObject.NULL)
                        .put("before", beforeName ?: JSONObject.NULL),
                )
            }
            repo.refreshState()
        }
    }

    val mainWidthFraction = m.mainWidthPercent.coerceIn(70, 100) / 100f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .background(p.background)
            .navigationBarsPadding(),
    ) {
        val mainSideInset = (maxWidth * ((1f - mainWidthFraction) / 2f)).coerceAtLeast(0.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            if (mode == SidebarMode.CHATS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp + mainSideInset, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    UtaruInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = t(1235),
                        shape = RoundedCornerShape(14.dp),
                        leading = { Icon(Icons.Rounded.Search, null, Modifier.size(19.dp), tint = p.inputInk.muted) },
                        horizontalPadding = 12.dp,
                        verticalPadding = 5.dp,
                        modifier = Modifier.weight(1f).focusRequester(searchFocus).onFocusChanged { searchFocused = it.isFocused },
                        trailing = if (searchQuery.isNotEmpty()) {
                            {
                                UtaruIconBtn(onClick = { searchQuery = "" }, size = 34.dp) {
                                    Icon(Icons.Rounded.Close, t(27), tint = p.inputInk.muted, modifier = Modifier.size(18.dp))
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
                    controller = githubController,
                    selectedRepo = selectedGithubRepo,
                    onSelectRepo = onSelectGithubRepo,
                    onOpenVault = { onOpenSettings("vault") },
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = mainSideInset),
                ) {
                    val projects = state.state.projects
                    if (projects.isNotEmpty()) item {
                        Text(t(2461), fontWeight = FontWeight.SemiBold, color = p.bgInk.fg,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 5.dp))
                    }
                    items((projects.size + 1) / 2) { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            repeat(2) { col ->
                                val project = projects.getOrNull(row * 2 + col)
                                if (project == null) Spacer(Modifier.weight(1f)) else {
                                    val profile = project.profile?.let(profileById::get)
                                    ProjectTile(project, profile, repo, Modifier.weight(1f),
                                        open = { folder = project.name },
                                        settings = { projectSettingsTarget = project },
                                        create = { if (profile != null) onOpenChat(profile.id, project.name, null) })
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = sidebarListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(pullSearchConnection),
                    contentPadding = PaddingValues(
                        start = 4.dp + mainSideInset,
                        end = 4.dp + mainSideInset,
                        top = 2.dp,
                        bottom = 8.dp,
                    ),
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
                                color = p.warningText,
                            )
                            Text("→", color = p.warningText)
                        }
                    }
                }

                val bots = state.state.bots.filter { query.isEmpty() || it.title.contains(query, true) || it.alias.contains(query, true) }
                if (bots.isNotEmpty() || query.isEmpty()) {
                    item(key = "bots-section") {
                        SidebarBotsBlock(
                            bots = bots,
                                repo = repo,
                                state = state,
                                selected = selectedBotId,
                            layout = state.botLayout,
                            collapsed = botsCollapsed && query.isEmpty(),
                            onToggleCollapse = {
                                botsCollapsed = !botsCollapsed
                                repo.store.botsCollapsed = botsCollapsed
                            },
                            onOpenBot = onOpenBot,
                            onCreateBot = onCreateBot,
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
                        val profileQuery = if (profile.label.contains(query, true)) "" else query
                        if (profileQuery.isNotEmpty() && accountProjects.none { it.matchesQuery(query) }) return@item
                            val outlineColor = resolveAccountAccent(profile.accent, profile.provider)
                        var showAccMenu by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.sidebar)
                                .border(1.dp, p.border, RoundedCornerShape(18.dp))
                                .drawBehind {
                                    if (state.showAccountSideAccent) {
                                        val sideW = 2.dp.toPx()
                                        drawLine(outlineColor, Offset(sideW / 2f, 4.dp.toPx()), Offset(sideW / 2f, size.height - 4.dp.toPx()), strokeWidth = sideW)
                                        drawLine(outlineColor, Offset(size.width - sideW / 2f, 4.dp.toPx()), Offset(size.width - sideW / 2f, size.height - 4.dp.toPx()), strokeWidth = sideW)
                                    }
                                }
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .combinedClickable(
                                                onClick = { toggleAccount(profile.id) },
                                                onLongClick = { showAccMenu = true },
                                            )
                                            .heightIn(min = 46.dp).padding(horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        UtaruAccountAvatar(profile.avatar, profile.provider, baseUrl, size = m.sidebarAccountAvatar.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = profile.label,
                                                fontSize = m.sidebarAccountText.sp, fontWeight = FontWeight.SemiBold,
                                                color = sbInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            )
                                            if (state.showAccountProvider) {
                                                Text(if (profile.provider == "antigravity") "Antigravity" else "Codex",
                                                    fontSize = 11.sp, color = sbInk.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        if (profile.deleting) {
                                            Text(t(78), style = MaterialTheme.typography.labelSmall, color = p.warningText)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showAccMenu,
                                        onDismissRequest = { showAccMenu = false },
                                        shape = RoundedCornerShape(12.dp),
                                        containerColor = p.submenu,
                                        border = BorderStroke(1.dp, p.border),
                                    ) {
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = null,
                                                    tint = p.submenuInk.fg,
                                                    modifier = Modifier.size(m.sidebarRowIcon.dp),
                                                )
                                            },
                                            text = { Text(t(275), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                            onClick = { showAccMenu = false; accountEditorTarget = false to profile },
                                        )
                                        if (idx > 0) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.ArrowUpward,
                                                        contentDescription = null,
                                                        tint = p.submenuInk.fg,
                                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                                    )
                                                },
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
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.ArrowDownward,
                                                        contentDescription = null,
                                                        tint = p.submenuInk.fg,
                                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                                    )
                                                },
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
                                    UsageQuotaWidget(
                                        profile = profile,
                                        usage = state.usages[profile.id],
                                        repo = repo,
                                    )
                                    UtaruIconBtn(
                                        onClick = { newProjectName = ""; newProjectTarget = profile.id to null },
                                        size = (m.sidebarRowIcon + 24).dp,
                                    ) {
                                        Icon(Icons.Rounded.Add, t(9), tint = sbInk.muted, modifier = Modifier.size(m.sidebarRowIcon.dp))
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
                                        accountProjects.forEachIndexed { projIdx, proj ->
                                            SidebarProjectBlock(
                                                project = proj,
                                                state = state,
                                                profileById = profileById,
                                                baseUrl = baseUrl,
                                                t = t,
                                                expanded = expandedProjects[proj.name] == true || query.isNotEmpty(),
                                                archiveExpanded = expandedArchives[proj.name] == true,
                                                showArchived = showArchived,
                                                query = profileQuery,
                                                wideLayout = wideLayout,
                                                onToggleProject = { toggleProject(proj.name) },
                                                onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                                onOpenProjectSettings = { projectSettingsTarget = proj },
                                                onMoveUp = if (projIdx > 0) {
                                                    { reorderProjectInContainer(accountProjects, projIdx, true, profile.id, null) }
                                                } else null,
                                                onMoveDown = if (projIdx < accountProjects.lastIndex) {
                                                    { reorderProjectInContainer(accountProjects, projIdx, false, profile.id, null) }
                                                } else null,
                                                onOpenChat = onOpenChat,
                                                onOpenSplitChat = onOpenSplitChat,
                                                onRestartChat = { profId, ch -> onRestartChat(profId, proj.name, ch.id) },
                                                onRenameChat = { profId, ch -> renameChatText = ch.title; renameChatTarget = Triple(profId, proj.name, ch) },
                                                onToggleArchiveChat = { id, chat -> archiveChat(id, proj.name, chat) },
                                                onDeleteChat = { profId, ch -> deleteChatTarget = Triple(profId, proj.name, ch) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (lists.isNotEmpty() && query.isEmpty()) {
                        item(key = "lists-heading") {
                            Row(Modifier.fillMaxWidth().padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(t(1218), Modifier.weight(1f), color = p.bgInk.fg, fontWeight = FontWeight.SemiBold)
                                UtaruIconBtn(onClick = { listDialogName = ""; listDialogEmoji = null; showNewListDialog = true }) {
                                    Icon(Icons.Rounded.Add, t(1212), tint = p.bgInk.muted)
                                }
                            }
                        }
                    }
                lists.forEachIndexed { listIdx, list ->
                    item(key = "list_${list.id}") {
                        val isCollapsed = collapsedLists[list.id] == true && query.isEmpty()
                        val listProjects = state.state.projects.filter { it.list == list.id }
                        if (query.isNotEmpty() && listProjects.none { it.matchesQuery(query) }) return@item
                            var showListMenu by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.sidebar)
                                .border(1.dp, p.border, RoundedCornerShape(18.dp))
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .combinedClickable(
                                                onClick = { toggleList(list.id) },
                                                onLongClick = { showListMenu = true },
                                            )
                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (!list.emoji.isNullOrBlank()) {
                                            Box(
                                                modifier = Modifier.size(m.sidebarAccountAvatar.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(list.emoji, fontSize = (m.sidebarAccountAvatar * 0.78f).sp)
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier.size(m.sidebarAccountAvatar.dp).clip(RoundedCornerShape(6.dp)).background(p.selected),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text("≡", fontSize = (m.sidebarAccountAvatar * 0.56f).sp, fontWeight = FontWeight.Bold, color = p.selectedInk.fg)
                                            }
                                        }
                                        Text(
                                            text = list.name,
                                            fontSize = m.sidebarAccountText.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sbInk.fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showListMenu,
                                        onDismissRequest = { showListMenu = false },
                                        shape = RoundedCornerShape(12.dp),
                                        containerColor = p.submenu,
                                        border = BorderStroke(1.dp, p.border),
                                    ) {
                                        DropdownMenuItem(
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.Edit,
                                                    contentDescription = null,
                                                    tint = p.submenuInk.fg,
                                                    modifier = Modifier.size(m.sidebarRowIcon.dp),
                                                )
                                            },
                                            text = { Text(t(275), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                            onClick = {
                                                showListMenu = false
                                                listDialogName = list.name
                                                listDialogEmoji = list.emoji
                                                renameListTarget = list
                                            },
                                        )
                                        if (listIdx > 0) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.ArrowUpward,
                                                        contentDescription = null,
                                                        tint = p.submenuInk.fg,
                                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                                    )
                                                },
                                                text = { Text(t(257), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                                onClick = {
                                                    showListMenu = false
                                                    scope.launch {
                                                        repo.runAuthed { b, tok ->
                                                            repo.api.post(
                                                                b,
                                                                "project-lists/reorder",
                                                                tok,
                                                                JSONObject().put("id", list.id).put("before", lists[listIdx - 1].id),
                                                            )
                                                        }
                                                        repo.refreshState()
                                                    }
                                                },
                                            )
                                        }
                                        if (listIdx < lists.lastIndex) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Rounded.ArrowDownward,
                                                        contentDescription = null,
                                                        tint = p.submenuInk.fg,
                                                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                                                    )
                                                },
                                                text = { Text(t(258), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                                                onClick = {
                                                    showListMenu = false
                                                    val beforeId = if (listIdx + 2 < lists.size) lists[listIdx + 2].id else null
                                                    scope.launch {
                                                        repo.runAuthed { b, tok ->
                                                            repo.api.post(
                                                                b,
                                                                "project-lists/reorder",
                                                                tok,
                                                                JSONObject().put("id", list.id).put("before", beforeId ?: JSONObject.NULL),
                                                            )
                                                        }
                                                        repo.refreshState()
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                                UtaruIconBtn(
                                    onClick = { newProjectName = ""; newProjectTarget = null to list.id },
                                    size = (m.sidebarRowIcon + 24).dp,
                                ) {
                                    Icon(Icons.Rounded.Add, t(9), tint = sbInk.muted, modifier = Modifier.size(m.sidebarRowIcon.dp))
                                }
                            }
                            if (!isCollapsed) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                    listProjects.forEachIndexed { projIdx, proj ->
                                        SidebarProjectBlock(
                                            project = proj,
                                            state = state,
                                            profileById = profileById,
                                            baseUrl = baseUrl,
                                            t = t,
                                            expanded = expandedProjects[proj.name] == true || query.isNotEmpty(),
                                            archiveExpanded = expandedArchives[proj.name] == true,
                                            showArchived = showArchived,
                                            query = query,
                                            wideLayout = wideLayout,
                                            onToggleProject = { toggleProject(proj.name) },
                                            onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                            onOpenProjectSettings = { projectSettingsTarget = proj },
                                            onMoveUp = if (projIdx > 0) {
                                                { reorderProjectInContainer(listProjects, projIdx, true, null, list.id) }
                                            } else null,
                                            onMoveDown = if (projIdx < listProjects.lastIndex) {
                                                { reorderProjectInContainer(listProjects, projIdx, false, null, list.id) }
                                            } else null,
                                            onOpenChat = onOpenChat,
                                            onOpenSplitChat = onOpenSplitChat,
                                            onRestartChat = { profId, ch -> onRestartChat(profId, proj.name, ch.id) },
                                            onRenameChat = { profId, ch -> renameChatText = ch.title; renameChatTarget = Triple(profId, proj.name, ch) },
                                            onToggleArchiveChat = { id, chat -> archiveChat(id, proj.name, chat) },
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
                                .clip(RoundedCornerShape(18.dp))
                                .background(p.sidebar)
                                .border(1.dp, p.border, RoundedCornerShape(18.dp))
                                .padding(vertical = 3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { toggleAccount("__purgatory__") }.heightIn(min = 46.dp).padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(t(17), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = sbInk.muted, modifier = Modifier.weight(1f))
                            }
                            if (!isCollapsed) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                    unassigned.forEachIndexed { projIdx, proj ->
                                        SidebarProjectBlock(
                                            project = proj,
                                            state = state,
                                            profileById = profileById,
                                            baseUrl = baseUrl,
                                            t = t,
                                            expanded = expandedProjects[proj.name] == true || query.isNotEmpty(),
                                            archiveExpanded = expandedArchives[proj.name] == true,
                                            showArchived = showArchived,
                                            query = query,
                                            wideLayout = wideLayout,
                                            onToggleProject = { toggleProject(proj.name) },
                                            onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                            onOpenProjectSettings = { projectSettingsTarget = proj },
                                            onMoveUp = if (projIdx > 0) {
                                                { reorderProjectInContainer(unassigned, projIdx, true, null, null) }
                                            } else null,
                                            onMoveDown = if (projIdx < unassigned.lastIndex) {
                                                { reorderProjectInContainer(unassigned, projIdx, false, null, null) }
                                            } else null,
                                            onOpenChat = onOpenChat,
                                            onOpenSplitChat = onOpenSplitChat,
                                            onRestartChat = { profId, ch -> onRestartChat(profId, proj.name, ch.id) },
                                            onRenameChat = { profId, ch -> renameChatText = ch.title; renameChatTarget = Triple(profId, proj.name, ch) },
                                            onToggleArchiveChat = { id, chat -> archiveChat(id, proj.name, chat) },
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
        }
    }

    // --- Direct Sidebar Modals ---

    accountEditorTarget?.let { (_, editing) ->
        AccountEditorDialog(
            repo = repo,
            editing = editing,
            onLogout = if (editing != null && editing.signedIn) {
                {
                    accountEditorTarget = null
                    logoutAccountTarget = editing
                }
            } else null,
            onDelete = if (editing != null) {
                {
                    accountEditorTarget = null
                    deleteAccountTarget = editing
                }
            } else null,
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
                        UtaruActionButton(
                            onClick = { selectedProf = null; selectedList = null },
                            selected = selectedProf == null && selectedList == null,
                        ) { Text(t(17), style = MaterialTheme.typography.labelMedium) }
                        profiles.forEach { prof ->
                            UtaruActionButton(
                                onClick = { selectedProf = prof.id; selectedList = null },
                                selected = selectedProf == prof.id,
                            ) { Text(prof.label, style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                    if (lists.isNotEmpty()) {
                        Text(t(1211), style = MaterialTheme.typography.labelMedium, color = winInk.muted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            UtaruActionButton(onClick = { selectedList = null }, selected = selectedList == null) { Text("—", style = MaterialTheme.typography.labelMedium) }
                            lists.forEach { pl ->
                                UtaruActionButton(
                                    onClick = { selectedProf = null; selectedList = pl.id },
                                    selected = selectedProf == null && selectedList == pl.id,
                                ) { Text(pl.name, style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = newProjectName.isNotBlank(), accent = true, onClick = {
                    val name = newProjectName.trim()
                    val effectiveList = if (selectedProf == null) selectedList else null
                    newProjectTarget = null
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(
                                b,
                                "projects",
                                tok,
                                JSONObject().put("name", name)
                                    .put("profile", selectedProf ?: JSONObject.NULL)
                                    .put("list", effectiveList ?: JSONObject.NULL),
                            )
                        }
                        repo.refreshState()
                    }
                }) { Text(t(299), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { newProjectTarget = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    folder?.let { name ->
        val proj = state.state.projects.firstOrNull { it.name == name }
        if (proj != null) UtaruModalDialog(
            title = name, closeContentDescription = t(27), onDismiss = { folder = null },
            headerActions = {
                UtaruIconBtn(onClick = { projectSettingsTarget = proj }) {
                    Icon(Icons.Rounded.Settings, t(293), tint = p.windowInk.fg)
                }
                proj.profile?.let { id ->
                    UtaruIconBtn(onClick = { folder = null; onOpenChat(id, name, null) }) {
                        Icon(Icons.Rounded.Add, t(32), tint = p.windowInk.fg)
                    }
                }
            },
        ) {
            proj.profile?.let(profileById::get)?.let { owner ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    UtaruAccountAvatar(owner.avatar, owner.provider, baseUrl, 25.dp)
                    Text(owner.label, Modifier.weight(1f), color = p.windowInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    UsageQuotaWidget(owner, state.usages[owner.id], repo)
                }
            }
            SidebarProjectBlock(
                project = proj, state = state, profileById = profileById, baseUrl = baseUrl, t = t,
                expanded = true, archiveExpanded = expandedArchives[name] == true, showArchived = true,
                query = "", wideLayout = wideLayout, showHeading = false,
                onToggleProject = {}, onToggleArchive = { expandedArchives[name] = expandedArchives[name] != true },
                onOpenProjectSettings = { projectSettingsTarget = proj },
                onOpenChat = { id, project, chat -> folder = null; onOpenChat(id, project, chat) },
                onOpenSplitChat = { id, project, chat -> folder = null; onOpenSplitChat(id, project, chat) },
                onRestartChat = { id, chat -> folder = null; onRestartChat(id, name, chat.id) },
                onRenameChat = { id, chat -> renameChatText = chat.title; renameChatTarget = Triple(id, name, chat) },
                onToggleArchiveChat = { id, chat -> archiveChat(id, name, chat) },
                onDeleteChat = { id, chat -> deleteChatTarget = Triple(id, name, chat) },
            )
            UtaruActionButton(modifier = Modifier.fillMaxWidth(), onClick = { folderDiff = name }) { Text(t(1228)) }
        }
    }
    folderDiff?.let { name -> ProjectDiffDialog(projectName = name, repo = repo, onDismiss = { folderDiff = null }) }

    projectSettingsTarget?.let { proj ->
        ProjectSettingsDialog(
            project = proj,
            state = state,
            repo = repo,
            onDismiss = { projectSettingsTarget = null },
        )
    }

    if (showNewListDialog || renameListTarget != null) {
        val winInk = p.windowInk
        val renaming = renameListTarget
        val isRu = t.code == "ru"
        Dialog(
            onDismissRequest = { showNewListDialog = false; renameListTarget = null; showListEmojiPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.90f),
                shape = RoundedCornerShape(16.dp),
                color = p.windows,
                border = BorderStroke(1.dp, p.border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (renaming == null) t(1212) else t(275),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = winInk.fg,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isRu) "Список" else "List",
                            style = MaterialTheme.typography.bodySmall,
                            color = winInk.muted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.input)
                                    .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                    .clickable { showListEmojiPicker = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!listDialogEmoji.isNullOrBlank()) {
                                    Text(listDialogEmoji.orEmpty(), fontSize = 22.sp)
                                } else {
                                    Text("≡", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.inputInk.muted)
                                }
                            }
                            UtaruInputField(
                                value = listDialogName,
                                onValueChange = { listDialogName = it },
                                placeholder = t(1213),
                                shape = RoundedCornerShape(8.dp),
                                verticalPadding = 0.dp,
                                modifier = Modifier.weight(1f).height(44.dp),
                            )
                        }
                    }

                    if (renaming != null) {
                        UtaruDivider()
                        UtaruActionButton(
                            danger = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showNewListDialog = false
                                renameListTarget = null
                                showListEmojiPicker = false
                                deleteListTarget = renaming
                            },
                        ) {
                            Text(
                                text = if (isRu) "Удалить" else "Delete",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val hasChanges = if (renaming == null) {
                        true
                    } else {
                        val normEmoji = listDialogEmoji?.trim()?.takeIf { it.isNotEmpty() }
                        val origEmoji = renaming.emoji?.trim()?.takeIf { it.isNotEmpty() }
                        listDialogName.trim() != renaming.name || normEmoji != origEmoji
                    }

                    if (hasChanges) {
                        UtaruDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UtaruActionButton(
                                enabled = listDialogName.isNotBlank(),
                                accent = true,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val name = listDialogName.trim()
                                    val emoji = listDialogEmoji?.trim()?.takeIf { it.isNotEmpty() }
                                    showNewListDialog = false
                                    renameListTarget = null
                                    showListEmojiPicker = false
                                    scope.launch {
                                        if (renaming == null) {
                                            val body = JSONObject().put("name", name).put("emoji", emoji ?: JSONObject.NULL)
                                            repo.runAuthed { b, tok -> repo.api.post(b, "project-lists", tok, body) }
                                        } else {
                                            val body = JSONObject().put("id", renaming.id).put("name", name).put("emoji", emoji ?: JSONObject.NULL)
                                            repo.runAuthed { b, tok -> repo.api.post(b, "project-lists/rename", tok, body) }
                                        }
                                        repo.refreshState()
                                    }
                                },
                            ) {
                                Text(
                                    text = if (renaming == null) t(299) else t(14),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            UtaruActionButton(
                                modifier = Modifier.weight(1f),
                                onClick = { showNewListDialog = false; renameListTarget = null; showListEmojiPicker = false },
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

    if (showListEmojiPicker) {
        EmojiPickerDialog(
            currentEmoji = listDialogEmoji,
            isRu = t.code == "ru",
            onSelect = { picked ->
                listDialogEmoji = picked
                showListEmojiPicker = false
            },
            onDismiss = { showListEmojiPicker = false },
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
}

private fun ProjectItem.matchesQuery(query: String) = name.contains(query, true) || chats.any {
    it.title.contains(query, true) || it.agentRole?.contains(query, true) == true || it.nickname?.contains(query, true) == true
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SidebarBotsBlock(
    bots: List<BotSummary>,
    repo: UtaruRepository,
    state: AppUiState,
    selected: String?,
    layout: String,
    collapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onOpenBot: (String) -> Unit,
    onCreateBot: () -> Unit,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val scope = rememberCoroutineScope()
    var menuId by remember { mutableStateOf<String?>(null) }
    var editor by remember(state.serverEpoch) { mutableStateOf<Pair<String, JSONObject>?>(null) }
    var pending by remember { mutableStateOf(false) }
    UtaruPanelCard(backgroundColor = p.sidebar, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onToggleCollapse)
                    .heightIn(min = 44.dp).padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.SmartToy, null, Modifier.size(28.dp)
                    .background(p.warning.copy(alpha = 0.1f), RoundedCornerShape(9.dp)).padding(5.dp), tint = p.warning)
                Text(t(1107), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = p.sidebarInk.fg)
                Text(bots.size.toString(), fontSize = 12.sp, color = p.sidebarInk.muted)
            }
            UtaruIconBtn(onClick = onCreateBot, size = 44.dp) {
                Icon(Icons.Rounded.Add, t(804), tint = p.sidebarInk.muted, modifier = Modifier.size(m.sidebarRowIcon.dp))
            }
        }
        if (!collapsed) {
            val columns = if (layout == "vertical") 1 else 2
            bots.chunked(columns).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    pair.forEach { bot ->
                        Box(Modifier.weight(1f)) {
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(if (selected == bot.id) p.selected else p.input)
                                    .combinedClickable(onClick = { onOpenBot(bot.id) }, onLongClick = { menuId = bot.id })
                                    .heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                UtaruBotAvatar(bot.avatar, size = m.sidebarAccountAvatar.dp)
                                Text(bot.title.ifBlank { bot.alias.ifBlank { t(1175) } },
                                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    fontSize = (m.sidebarBotText - 1).sp, fontWeight = FontWeight.Medium,
                                    color = if (selected == bot.id) p.selectedInk.fg else p.inputInk.fg)
                                when {
                                    bot.approval -> UtaruStatusDot(p.warning, 9.dp)
                                    bot.paused -> Text("Ⅱ", color = p.inputInk.muted)
                                    bot.activity in listOf("working", "busy") -> UtaruActivityDot("working", activeColor = p.link)
                                    bot.unread > 0 -> UtaruStatusDot(p.link, 9.dp)
                                    else -> UtaruStatusDot(p.success, 8.dp)
                                }
                            }
                            DropdownMenu(
                                expanded = menuId == bot.id, onDismissRequest = { menuId = null },
                                shape = RoundedCornerShape(18.dp), containerColor = p.submenu,
                            ) {
                                listOf("settings" to t(805), "pause" to t(if (bot.paused) 812 else 811)).forEach { (action, label) ->
                                    DropdownMenuItem(text = { Text(label, color = p.submenuInk.fg) }, enabled = !pending, onClick = {
                                        menuId = null
                                        pending = true
                                        scope.launch {
                                            try {
                                                val result = repo.runAuthed { base, token ->
                                                    repo.api.post(base, "bots", token, JSONObject().put("action", action).put("id", bot.id))
                                                }
                                                if (result != null && state.serverEpoch == repo.ui.value.serverEpoch) {
                                                    if (action == "settings") editor = bot.id to result else repo.refreshState()
                                                }
                                            } finally { pending = false }
                                        }
                                    })
                                }
                            }
                        }
                    }
                    if (pair.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    editor?.let { (id, payload) ->
        BotSettingsDialog(id, payload, state, repo, onDismiss = { editor = null }, onSaved = {
            editor = null
            scope.launch { repo.refreshState() }
        })
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
    query: String,
    wideLayout: Boolean,
    showHeading: Boolean = true,
        onToggleProject: () -> Unit,
    onToggleArchive: () -> Unit,
    onOpenProjectSettings: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onOpenChat: (String, String, String?) -> Unit,
    onOpenSplitChat: (String, String, String?) -> Unit,
    onRestartChat: (String, ChatItem) -> Unit,
    onRenameChat: (String, ChatItem) -> Unit,
    onToggleArchiveChat: (String, ChatItem) -> Unit,
    onDeleteChat: (String, ChatItem) -> Unit,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val sbInk = p.sidebarInk
    var showProjMenu by remember { mutableStateOf(false) }

    val matchingChats = project.chats.filter { ch ->
        val matchesAccount = state.showAllChats || project.profile == null || ch.profile == project.profile
        val matchesSub = state.showAllChats || query.isNotEmpty() || !ch.subagent
        val matchesQuery = query.isEmpty() ||
            ch.title.lowercase().contains(query) ||
            ch.agentRole?.lowercase()?.contains(query) == true ||
            ch.nickname?.lowercase()?.contains(query) == true ||
            project.name.lowercase().contains(query)
        matchesAccount && matchesSub && matchesQuery
    }
    if (query.isNotEmpty() && !project.name.lowercase().contains(query) && matchingChats.isEmpty()) return

    val activeChats = matchingChats.filter { !it.archived }
    val archivedChats = matchingChats.filter { it.archived }
    val liveSessions = state.state.sessions.filter { s ->
        s.project == project.name &&
            !s.subagent &&
            s.mode != "shell" &&
            (state.showAllChats || project.profile == null || s.profile == project.profile) &&
            (s.chat == null || project.chats.none { it.id == s.chat && it.profile == s.profile })
    }
    val hasActive = state.activeChat?.projectName == project.name
        val owner = project.profile?.let(profileById::get)
        val tint = owner?.let { resolveAccountAccent(it.accent, it.provider) } ?: p.link

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        if (showHeading) Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .padding(start = 7.dp, end = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .combinedClickable(
                            onClick = onToggleProject,
                            onLongClick = { showProjMenu = true },
                        )
                        .heightIn(min = 44.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Outlined.Folder, null, Modifier.size(18.dp), tint = tint)
                    Text(
                        text = project.name,
                        fontSize = (m.sidebarProjectText - 2).coerceAtLeast(12).sp,
                        fontWeight = if (hasActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = sbInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!expanded) {
                        Text((activeChats.size + liveSessions.size).toString(), fontSize = 12.sp, color = sbInk.muted)
                    }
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
                DropdownMenu(
                    expanded = showProjMenu,
                    onDismissRequest = { showProjMenu = false },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = p.submenu,
                    border = BorderStroke(1.dp, p.border),
                ) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = p.submenuInk.fg,
                                modifier = Modifier.size(m.sidebarRowIcon.dp),
                            )
                        },
                        text = { Text(t(275), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                        onClick = { showProjMenu = false; onOpenProjectSettings() },
                    )
                    if (onMoveUp != null) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = p.submenuInk.fg,
                                    modifier = Modifier.size(m.sidebarRowIcon.dp),
                                )
                            },
                            text = { Text(t(257), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showProjMenu = false; onMoveUp() },
                        )
                    }
                    if (onMoveDown != null) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = p.submenuInk.fg,
                                    modifier = Modifier.size(m.sidebarRowIcon.dp),
                                )
                            },
                            text = { Text(t(258), style = MaterialTheme.typography.bodySmall, color = p.submenuInk.fg) },
                            onClick = { showProjMenu = false; onMoveDown() },
                        )
                    }
                }
            }
            if (project.profile != null) {
                UtaruIconBtn(onClick = { onOpenChat(project.profile, project.name, null) }, size = (m.sidebarRowIcon + 24).dp) {
                    Icon(Icons.Rounded.Add, t(32), tint = sbInk.muted, modifier = Modifier.size(m.sidebarRowIcon.dp))
                }
            }
        }

        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                liveSessions.forEach { sess ->
                    val isSelected = state.activeChat?.sessionId == sess.id
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 27.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.width(18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            UtaruActivityDot(sess.status, activeColor = sbInk.fg, mutedColor = sbInk.muted)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isSelected) p.selected else Color.Transparent)
                                .border(1.dp, if (isSelected) p.border else Color.Transparent, RoundedCornerShape(7.dp))
                                .clickable { onOpenChat(sess.profile, project.name, sess.chat) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(t(32), style = MaterialTheme.typography.bodySmall, color = if (isSelected) p.selectedInk.fg else sbInk.fg)
                        }
                    }
                }

                if (activeChats.isEmpty() && liveSessions.isEmpty()) {
                    Text(
                        t(34),
                        style = MaterialTheme.typography.labelSmall,
                        color = sbInk.muted,
                        modifier = Modifier.padding(start = 28.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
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
                        isSelected = wideLayout && state.activeChat?.chatId == ch.id && state.activeChat.projectName == project.name,
                        ownerProfile = profileById[ch.profile],
                        baseUrl = baseUrl,
                        t = t,
                        wideLayout = wideLayout,
                        onClick = { onOpenChat(ch.profile, project.name, ch.id) },
                        onRestart = { onRestartChat(ch.profile, ch) },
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
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        UtaruTreeCaret(expanded = archiveExpanded, color = sbInk.muted, size = (m.sidebarRowIcon * 0.5f).coerceAtLeast(9f).dp)
                        Text(
                            text = t(35, "count" to archivedChats.size),
                            fontSize = m.sidebarChatText.sp,
                            color = sbInk.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (archiveExpanded) {
                        archivedChats.forEach { ch ->
                            SidebarChatRow(
                                chat = ch,
                                project = project,
                                activity = if (ch.unread) "unread" else "idle",
                                isSelected = wideLayout && state.activeChat?.chatId == ch.id && state.activeChat.projectName == project.name,
                                ownerProfile = profileById[ch.profile],
                                baseUrl = baseUrl,
                                t = t,
                                wideLayout = wideLayout,
                                onClick = { onOpenChat(ch.profile, project.name, ch.id) },
                                onRestart = { onRestartChat(ch.profile, ch) },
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

@OptIn(ExperimentalFoundationApi::class)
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
    onClick: () -> Unit,
    onRestart: () -> Unit,
    onSplit: () -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val tint = ownerProfile?.let { resolveAccountAccent(it.accent, it.provider) } ?: p.link
        val fg = if (isSelected && p.isDark) tint else p.sidebarInk.fg
        val muted = p.sidebarInk.muted
    val isForeign = project.profile != null && chat.profile != project.profile
    var showChatMenu by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                .background(if (isSelected) tint.copy(alpha = 0.13f) else Color.Transparent)
                .combinedClickable(onClick = onClick, onLongClick = { showChatMenu = true })
                .heightIn(min = 46.dp).padding(start = 29.dp, end = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(Modifier.width(17.dp), contentAlignment = Alignment.Center) {
                if (activity == "idle") {
                    Icon(Icons.Outlined.ChatBubbleOutline, null, Modifier.size(15.dp), tint = muted)
                } else {
                    UtaruActivityDot(activity, activeColor = tint, mutedColor = muted)
                }
            }
                if (chat.subagent) {
                    Text(
                        text = "↳",
                        fontSize = m.sidebarChatText.sp,
                        color = muted,
                    )
                }
                if (isForeign && ownerProfile != null) {
                    UtaruAccountAvatar(ownerProfile.avatar, ownerProfile.provider, baseUrl, size = (m.sidebarAccountAvatar - 6).coerceAtLeast(16).dp)
                }
                val displayTitle = chat.title.ifBlank {
                    chat.agentRole?.takeIf { it.isNotBlank() }
                        ?: chat.nickname?.takeIf { it.isNotBlank() }
                        ?: t(30)
                }
                Text(
                    text = displayTitle,
                    fontSize = (m.sidebarChatText - 1).coerceAtLeast(12).sp,
                        fontWeight = if (chat.unread || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (chat.subagent && !isSelected) muted else fg,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f),
                )
                if (isForeign) {
                    UtaruReadOnlyBadge()
                }
            }

            DropdownMenu(
                expanded = showChatMenu,
                onDismissRequest = { showChatMenu = false },
                shape = RoundedCornerShape(12.dp),
                containerColor = p.submenu,
                border = BorderStroke(1.dp, p.border),
            ) {
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = p.submenuInk.fg,
                            modifier = Modifier.size(m.sidebarRowIcon.dp),
                        )
                    },
                    text = {
                        Text(
                            if (t.code == "ru") "Перезапустить" else "Restart",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.submenuInk.fg,
                    )
                },
                onClick = { showChatMenu = false; onRestart() },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = p.submenuInk.fg,
                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                    )
                },
                text = {
                    Text(
                        t(47),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.submenuInk.fg,
                    )
                },
                onClick = { showChatMenu = false; onRename() },
            )
            if (wideLayout) {
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.VerticalSplit,
                            contentDescription = null,
                            tint = p.submenuInk.fg,
                            modifier = Modifier.size(m.sidebarRowIcon.dp),
                        )
                    },
                    text = {
                        Text(
                            t(1270),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.submenuInk.fg,
                        )
                    },
                    onClick = { showChatMenu = false; onSplit() },
                )
            }
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        if (chat.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        contentDescription = null,
                        tint = p.submenuInk.fg,
                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                    )
                },
                text = {
                    Text(
                        if (chat.archived) t(50) else t(49),
                        style = MaterialTheme.typography.bodySmall,
                        color = p.submenuInk.fg,
                    )
                },
                onClick = { showChatMenu = false; onArchive() },
            )
            DropdownMenuItem(
                modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(DangerBackground),
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(m.sidebarRowIcon.dp),
                    )
                },
                text = {
                    Text(
                        t(292),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                    )
                },
                onClick = { showChatMenu = false; onDelete() },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectTile(
    project: ProjectItem,
    profile: ProfileItem?,
    repo: UtaruRepository,
    modifier: Modifier,
    open: () -> Unit,
    settings: () -> Unit,
    create: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val accent = profile?.let { resolveAccountAccent(it.accent, it.provider) } ?: p.link
    val current = project.chats.filterNot { it.archived || it.subagent }
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape).background(accent.copy(alpha = 0.07f).compositeOver(p.sidebar))
            .border(1.dp, accent.copy(alpha = 0.29f), shape)
            .combinedClickable(onClick = open, onLongClick = settings, onLongClickLabel = repo.i18n(293))
            .padding(start = 12.dp, end = 5.dp, top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Folder, null, Modifier.size(26.dp), tint = accent)
            Spacer(Modifier.weight(1f))
            if (profile != null) UtaruAccountAvatar(profile.avatar, profile.provider, repo.currentBaseUrl(), 25.dp)
        }
        Text(project.name, color = p.sidebarInk.fg, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(current.maxByOrNull { it.updated }?.title?.ifBlank { repo.i18n(30) } ?: repo.i18n(34),
            color = p.sidebarInk.muted, maxLines = 1, fontSize = 12.sp, overflow = TextOverflow.Ellipsis)
        Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(repo.i18n(1178) + " · " + current.size, Modifier.weight(1f), color = p.sidebarInk.muted, fontSize = 12.sp)
            if (profile != null) UtaruIconBtn(onClick = create) {
                Icon(Icons.Rounded.Add, repo.i18n(32), tint = accent)
            }
        }
    }
}
