package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.yrmuq.utaru.mobile.R
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ChatItem
import io.github.yrmuq.utaru.mobile.data.ProjectItem
import io.github.yrmuq.utaru.mobile.data.ProjectListItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

enum class NavSection {
    HOME,
    CHAT,
    BOTS,
    GITHUB,
    INTEGRATIONS,
    EXTENSIONS,
    SECURITY,
    PROXY,
    ACCOUNTS,
    SETTINGS,
}

private data class NewProjectTarget(
    val open: Boolean = false,
    val profileId: String? = null,
    val listId: String? = null,
)

@Composable
fun SidebarContent(
    state: AppUiState,
    repo: UtaruRepository,
    selectedSection: NavSection,
    onSelectSection: (NavSection) -> Unit,
    onOpenChat: (profileId: String, projectName: String, chatId: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val extra = LocalUtaruColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pullAccum by remember { mutableFloatStateOf(0f) }

    val expandedAccounts = remember { mutableStateMapOf<String, Boolean>() }
    val expandedLists = remember { mutableStateMapOf<String, Boolean>() }
    val expandedProjects = remember { mutableStateMapOf<String, Boolean>() }

    var headerAddMenu by remember { mutableStateOf(false) }
    var newProjectTarget by remember { mutableStateOf(NewProjectTarget()) }
    var newProjectName by remember { mutableStateOf("") }
    var listDialogTarget by remember { mutableStateOf<Pair<Boolean, ProjectListItem?>>(false to null) }
    var listDialogName by remember { mutableStateOf("") }
    var renameChatTarget by remember { mutableStateOf<Triple<String, String, ChatItem>?>(null) }
    var renameChatText by remember { mutableStateOf("") }
    var renameProjectTarget by remember { mutableStateOf<ProjectItem?>(null) }
    var renameProjectText by remember { mutableStateOf("") }
    var noteProjectTarget by remember { mutableStateOf<ProjectItem?>(null) }
    var noteProjectText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<Triple<String, String, suspend () -> Unit>?>(null) }

    val query = searchQuery.trim().lowercase()
    val profiles = state.state.profiles
    val projects = state.state.projects
    val projectLists = state.state.projectLists
    val validListIds = remember(projectLists) { projectLists.map { it.id }.toSet() }

    // Reveal slim search bar when pulling down at the very top of the tree.
    val pullToSearch = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (searchVisible && available.y < -12f && searchQuery.isEmpty() &&
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                ) {
                    searchVisible = false
                    pullAccum = 0f
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0 &&
                    available.y > 0f
                ) {
                    pullAccum += available.y
                    if (pullAccum > 70f) {
                        searchVisible = true
                        pullAccum = 0f
                    }
                } else if (available.y < 0f) {
                    pullAccum = 0f
                }
                return Offset.Zero
            }
        }
    }

    // Strict mirror of terminal/app.js:
    // - Account shows ONLY projects where project.profile === account.id (no duplicates).
    // - List shows ONLY projects where !project.profile && project.list === list.id.
    // - Fallback (purgatory) shows ONLY if !project.profile && (!project.list || list not in validListIds).
    val fallbackProjects = remember(projects, validListIds, query) {
        projects.filter { p ->
            p.profile.isNullOrBlank() && (p.list.isNullOrBlank() || p.list !in validListIds) &&
                projectMatchesQuery(p, query)
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(extra.sidebar)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_utaru_logo),
                contentDescription = "Utaru",
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    state.activeServer?.label ?: t(1),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                color = when {
                                    state.eventsConnected -> extra.ok
                                    state.offlineMode -> extra.warnAccent
                                    else -> extra.danger
                                },
                                shape = CircleShape,
                            ),
                    )
                    Text(
                        text = when {
                            state.eventsConnected -> state.activeServer?.username.orEmpty().ifBlank { "online" }
                            state.offlineMode -> t(59)
                            else -> t(58)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = { scope.launch { repo.refreshAll() } }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = t(82), tint = extra.subtleText, modifier = Modifier.size(18.dp))
            }
            Box {
                IconButton(
                    onClick = { headerAddMenu = true },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = t(34), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = headerAddMenu, onDismissRequest = { headerAddMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(t(34)) },
                        leadingIcon = { Icon(Icons.Rounded.Folder, null) },
                        onClick = {
                            headerAddMenu = false
                            newProjectName = ""
                            newProjectTarget = NewProjectTarget(open = true, profileId = profiles.firstOrNull()?.id)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("New list") },
                        leadingIcon = { Icon(Icons.Rounded.Layers, null) },
                        onClick = {
                            headerAddMenu = false
                            listDialogName = ""
                            listDialogTarget = true to null
                        },
                    )
                }
            }
        }

        if (!state.error.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extra.danger.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(state.error, style = MaterialTheme.typography.bodySmall, color = extra.danger, modifier = Modifier.weight(1f))
                TextButton(onClick = { repo.clearMessages() }) { Text(t(15), style = MaterialTheme.typography.labelSmall) }
            }
        }

        // Slim pull-down search bar (hidden by default)
        AnimatedVisibility(visible = searchVisible || query.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(extra.surfaceRaised)
                    .border(1.dp, extra.border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = extra.subtleText, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(t(16), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                IconButton(
                    onClick = {
                        searchQuery = ""
                        searchVisible = false
                    },
                    modifier = Modifier.size(22.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = t(15), tint = extra.subtleText, modifier = Modifier.size(15.dp))
                }
            }
        }

        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        // Tree: Accounts -> Projects -> Chats, then Project Lists -> Projects -> Chats
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(pullToSearch)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (profiles.isEmpty() && projectLists.isEmpty() && fallbackProjects.isEmpty()) {
                item {
                    Text(
                        t(100),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            // 1. Accounts (each project appears strictly under its single owning account)
            items(profiles, key = { "acc_${it.id}" }) { profile ->
                val accountProjects = projects.filter { p ->
                    p.profile == profile.id && projectMatchesQuery(p, query)
                }
                if (query.isNotEmpty() && accountProjects.isEmpty()) return@items
                val isExpanded = if (query.isNotEmpty()) true else (expandedAccounts[profile.id] ?: true)
                val usage = state.usages[profile.id]

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.surfaceRaised,
                    border = androidx.compose.foundation.BorderStroke(1.dp, extra.border.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedAccounts[profile.id] = !isExpanded }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = extra.subtleText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = null,
                                tint = if (profile.signedIn) MaterialTheme.colorScheme.primary else extra.warnAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    profile.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${profile.provider} · ${if (profile.signedIn) "active" else "sign in"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.signedIn) extra.subtleText else extra.warnAccent,
                                )
                            }
                            IconButton(
                                onClick = {
                                    newProjectName = ""
                                    newProjectTarget = NewProjectTarget(open = true, profileId = profile.id)
                                },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = t(34), modifier = Modifier.size(17.dp))
                            }
                        }

                        if (usage != null && usage.windows.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                usage.windows.take(2).forEach { w ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            w.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extra.subtleText,
                                            modifier = Modifier.width(56.dp),
                                            maxLines = 1,
                                        )
                                        LinearProgressIndicator(
                                            progress = { (w.remaining.coerceIn(0, 100)) / 100f },
                                            modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)),
                                            color = when {
                                                w.remaining < 15 -> extra.danger
                                                w.remaining < 35 -> extra.warnAccent
                                                else -> MaterialTheme.colorScheme.primary
                                            },
                                            trackColor = extra.border.copy(alpha = 0.6f),
                                        )
                                        Text("${w.remaining}%", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                                    }
                                }
                            }
                        }

                        if (isExpanded) {
                            if (accountProjects.isEmpty()) {
                                Text(
                                    t(100),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.subtleText,
                                    modifier = Modifier.padding(start = 36.dp, bottom = 8.dp),
                                )
                            } else {
                                Column(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, bottom = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    accountProjects.forEach { proj ->
                                        ProjectTreeNode(
                                            project = proj,
                                            query = query,
                                            state = state,
                                            selectedSection = selectedSection,
                                            expanded = if (query.isNotEmpty()) true else (expandedProjects[proj.name] ?: (proj.name == state.activeChat?.projectName)),
                                            onToggleExpand = {
                                                expandedProjects[proj.name] = !(expandedProjects[proj.name] ?: (proj.name == state.activeChat?.projectName))
                                            },
                                            onNewChat = { proj.profile?.let { onOpenChat(it, proj.name, null) } },
                                            onOpenChat = { chat -> onOpenChat(chat.profile, proj.name, chat.id) },
                                            onRenameProject = {
                                                renameProjectTarget = proj
                                                renameProjectText = proj.name
                                            },
                                            onEditProjectNote = {
                                                noteProjectTarget = proj
                                                noteProjectText = proj.note
                                            },
                                            onDeleteProject = {
                                                confirmDelete = Triple(t(14), proj.name) {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(b, "projects/delete", tok, JSONObject().put("name", proj.name).put("confirm", true))
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onRenameChat = { chat ->
                                                renameChatTarget = Triple(proj.name, chat.profile, chat)
                                                renameChatText = chat.title
                                            },
                                            onArchiveChat = { chat ->
                                                scope.launch {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(
                                                            b,
                                                            "chats/archive",
                                                            tok,
                                                            JSONObject()
                                                                .put("project", proj.name)
                                                                .put("profile", chat.profile)
                                                                .put("id", chat.id)
                                                                .put("archived", true),
                                                        )
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onDeleteChat = { chat ->
                                                confirmDelete = Triple(t(14), chat.title.ifBlank { t(33) }) {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(
                                                            b,
                                                            "chats/delete",
                                                            tok,
                                                            JSONObject()
                                                                .put("project", proj.name)
                                                                .put("profile", chat.profile)
                                                                .put("id", chat.id)
                                                                .put("confirm", true),
                                                        )
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            tNewChat = t(33),
                                            tRename = t(88),
                                            tArchive = t(89),
                                            tDelete = t(14),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Project Lists (exact match to terminal/app.js)
            items(projectLists, key = { "list_${it.id}" }) { list ->
                val listProjects = projects.filter { p ->
                    p.profile.isNullOrBlank() && p.list == list.id && projectMatchesQuery(p, query)
                }
                if (query.isNotEmpty() && listProjects.isEmpty()) return@items
                val isExpanded = if (query.isNotEmpty()) true else (expandedLists[list.id] ?: true)
                var listMenu by remember { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.surfaceRaised,
                    border = androidx.compose.foundation.BorderStroke(1.dp, extra.border.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedLists[list.id] = !isExpanded }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = extra.subtleText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = extra.subtleText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                list.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    newProjectName = ""
                                    newProjectTarget = NewProjectTarget(open = true, listId = list.id)
                                },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = t(34), modifier = Modifier.size(17.dp))
                            }
                            Box {
                                IconButton(onClick = { listMenu = true }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = listMenu, onDismissRequest = { listMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(t(88)) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                        onClick = {
                                            listMenu = false
                                            listDialogName = list.name
                                            listDialogTarget = true to list
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(t(14), color = extra.danger) },
                                        leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = extra.danger) },
                                        onClick = {
                                            listMenu = false
                                            confirmDelete = Triple(t(14), list.name) {
                                                repo.runAuthed { b, tok ->
                                                    repo.api.post(b, "project-lists/delete", tok, JSONObject().put("id", list.id))
                                                }
                                                repo.refreshState()
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        if (isExpanded) {
                            if (listProjects.isEmpty()) {
                                Text(
                                    t(100),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.subtleText,
                                    modifier = Modifier.padding(start = 36.dp, bottom = 8.dp),
                                )
                            } else {
                                Column(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, bottom = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    listProjects.forEach { proj ->
                                        ProjectTreeNode(
                                            project = proj,
                                            query = query,
                                            state = state,
                                            selectedSection = selectedSection,
                                            expanded = if (query.isNotEmpty()) true else (expandedProjects[proj.name] ?: false),
                                            onToggleExpand = {
                                                expandedProjects[proj.name] = !(expandedProjects[proj.name] ?: false)
                                            },
                                            onNewChat = {
                                                val targetProfile = proj.profile ?: profiles.firstOrNull()?.id
                                                if (!targetProfile.isNullOrBlank()) onOpenChat(targetProfile, proj.name, null)
                                            },
                                            onOpenChat = { chat -> onOpenChat(chat.profile, proj.name, chat.id) },
                                            onRenameProject = {
                                                renameProjectTarget = proj
                                                renameProjectText = proj.name
                                            },
                                            onEditProjectNote = {
                                                noteProjectTarget = proj
                                                noteProjectText = proj.note
                                            },
                                            onDeleteProject = {
                                                confirmDelete = Triple(t(14), proj.name) {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(b, "projects/delete", tok, JSONObject().put("name", proj.name).put("confirm", true))
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onRenameChat = { chat ->
                                                renameChatTarget = Triple(proj.name, chat.profile, chat)
                                                renameChatText = chat.title
                                            },
                                            onArchiveChat = { chat ->
                                                scope.launch {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(
                                                            b,
                                                            "chats/archive",
                                                            tok,
                                                            JSONObject()
                                                                .put("project", proj.name)
                                                                .put("profile", chat.profile)
                                                                .put("id", chat.id)
                                                                .put("archived", true),
                                                        )
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onDeleteChat = { chat ->
                                                confirmDelete = Triple(t(14), chat.title.ifBlank { t(33) }) {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(
                                                            b,
                                                            "chats/delete",
                                                            tok,
                                                            JSONObject()
                                                                .put("project", proj.name)
                                                                .put("profile", chat.profile)
                                                                .put("id", chat.id)
                                                                .put("confirm", true),
                                                        )
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            tNewChat = t(33),
                                            tRename = t(88),
                                            tArchive = t(89),
                                            tDelete = t(14),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Fallback only if a project has neither account nor valid list (mirrors app.js purgatory)
            if (fallbackProjects.isNotEmpty()) {
                item(key = "acc_fallback") {
                    val isExpanded = expandedAccounts["__fallback"] ?: true
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extra.surfaceRaised,
                        border = androidx.compose.foundation.BorderStroke(1.dp, extra.border.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedAccounts["__fallback"] = !isExpanded }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = extra.subtleText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.FolderOff, contentDescription = null, tint = extra.subtleText, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(t(17), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                            if (isExpanded) {
                                Column(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, bottom = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    fallbackProjects.forEach { proj ->
                                        ProjectTreeNode(
                                            project = proj,
                                            query = query,
                                            state = state,
                                            selectedSection = selectedSection,
                                            expanded = expandedProjects[proj.name] ?: false,
                                            onToggleExpand = { expandedProjects[proj.name] = !(expandedProjects[proj.name] ?: false) },
                                            onNewChat = {
                                                val targetProfile = profiles.firstOrNull()?.id
                                                if (!targetProfile.isNullOrBlank()) onOpenChat(targetProfile, proj.name, null)
                                            },
                                            onOpenChat = { chat -> onOpenChat(chat.profile, proj.name, chat.id) },
                                            onRenameProject = { renameProjectTarget = proj; renameProjectText = proj.name },
                                            onEditProjectNote = { noteProjectTarget = proj; noteProjectText = proj.note },
                                            onDeleteProject = {
                                                confirmDelete = Triple(t(14), proj.name) {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(b, "projects/delete", tok, JSONObject().put("name", proj.name).put("confirm", true))
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onRenameChat = { chat -> renameChatTarget = Triple(proj.name, chat.profile, chat); renameChatText = chat.title },
                                            onArchiveChat = { chat ->
                                                scope.launch {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(
                                                            b,
                                                            "chats/archive",
                                                            tok,
                                                            JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("archived", true),
                                                        )
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            onDeleteChat = { chat ->
                                                confirmDelete = Triple(t(14), chat.title.ifBlank { t(33) }) {
                                                    repo.runAuthed { b, tok ->
                                                        repo.api.post(
                                                            b,
                                                            "chats/delete",
                                                            tok,
                                                            JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("confirm", true),
                                                        )
                                                    }
                                                    repo.refreshState()
                                                }
                                            },
                                            tNewChat = t(33),
                                            tRename = t(88),
                                            tArchive = t(89),
                                            tDelete = t(14),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        // Navigation strip
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SidebarToolButton(Icons.Rounded.SmartToy, t(19), selectedSection == NavSection.BOTS, state.state.bots.sumOf { it.unread }, Modifier.weight(1f)) {
                    onSelectSection(NavSection.BOTS)
                }
                SidebarToolButton(Icons.Rounded.Code, "GitHub", selectedSection == NavSection.GITHUB, 0, Modifier.weight(1f)) {
                    onSelectSection(NavSection.GITHUB)
                }
                SidebarToolButton(Icons.Rounded.VpnKey, "Vault", selectedSection == NavSection.INTEGRATIONS, 0, Modifier.weight(1f)) {
                    onSelectSection(NavSection.INTEGRATIONS)
                }
                SidebarToolButton(Icons.Rounded.Extension, t(23), selectedSection == NavSection.EXTENSIONS, 0, Modifier.weight(1f)) {
                    onSelectSection(NavSection.EXTENSIONS)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SidebarToolButton(Icons.Rounded.Security, t(25), selectedSection == NavSection.SECURITY, state.state.securityUnread, Modifier.weight(1f)) {
                    onSelectSection(NavSection.SECURITY)
                }
                SidebarToolButton(Icons.Rounded.Hub, t(26), selectedSection == NavSection.PROXY, 0, Modifier.weight(1f)) {
                    onSelectSection(NavSection.PROXY)
                }
                SidebarToolButton(Icons.Rounded.AccountCircle, t(27), selectedSection == NavSection.ACCOUNTS, 0, Modifier.weight(1f)) {
                    onSelectSection(NavSection.ACCOUNTS)
                }
                SidebarToolButton(Icons.Rounded.Settings, t(21), selectedSection == NavSection.SETTINGS, 0, Modifier.weight(1f)) {
                    onSelectSection(NavSection.SETTINGS)
                }
            }
        }
    }

    if (newProjectTarget.open) {
        val target = newProjectTarget
        AlertDialog(
            onDismissRequest = { newProjectTarget = NewProjectTarget() },
            title = { Text(t(34)) },
            text = {
                OutlinedTextField(
                    value = newProjectName,
                    onValueChange = { newProjectName = it },
                    singleLine = true,
                    placeholder = { Text("my-project") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = newProjectName.isNotBlank(),
                    onClick = {
                        val name = newProjectName.trim()
                        newProjectTarget = NewProjectTarget()
                        newProjectName = ""
                        scope.launch {
                            val body = JSONObject().put("name", name)
                            if (!target.profileId.isNullOrBlank()) body.put("profile", target.profileId)
                            else if (!target.listId.isNullOrBlank()) body.put("list", target.listId)
                            repo.runAuthed { b, tok -> repo.api.post(b, "projects", tok, body, idempotent = true) }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { newProjectTarget = NewProjectTarget() }) { Text(t(12)) } },
        )
    }

    if (listDialogTarget.first) {
        val editing = listDialogTarget.second
        AlertDialog(
            onDismissRequest = { listDialogTarget = false to null },
            title = { Text(if (editing == null) "New list" else t(88)) },
            text = {
                OutlinedTextField(
                    value = listDialogName,
                    onValueChange = { listDialogName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = listDialogName.isNotBlank(),
                    onClick = {
                        val name = listDialogName.trim()
                        listDialogTarget = false to null
                        scope.launch {
                            if (editing == null) {
                                repo.runAuthed { b, tok -> repo.api.post(b, "project-lists", tok, JSONObject().put("name", name)) }
                            } else {
                                repo.runAuthed { b, tok -> repo.api.post(b, "project-lists/rename", tok, JSONObject().put("id", editing.id).put("name", name)) }
                            }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { listDialogTarget = false to null }) { Text(t(12)) } },
        )
    }

    renameProjectTarget?.let { proj ->
        AlertDialog(
            onDismissRequest = { renameProjectTarget = null },
            title = { Text(t(88)) },
            text = {
                OutlinedTextField(value = renameProjectText, onValueChange = { renameProjectText = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    enabled = renameProjectText.isNotBlank(),
                    onClick = {
                        val next = renameProjectText.trim()
                        renameProjectTarget = null
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "projects/rename", tok, JSONObject().put("name", proj.name).put("newName", next))
                            }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { renameProjectTarget = null }) { Text(t(12)) } },
        )
    }

    noteProjectTarget?.let { proj ->
        AlertDialog(
            onDismissRequest = { noteProjectTarget = null },
            title = { Text(proj.name) },
            text = {
                OutlinedTextField(value = noteProjectText, onValueChange = { noteProjectText = it }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = {
                        val next = noteProjectText
                        noteProjectTarget = null
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(b, "projects/note", tok, JSONObject().put("name", proj.name).put("note", next))
                            }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { noteProjectTarget = null }) { Text(t(12)) } },
        )
    }

    renameChatTarget?.let { (projName, profileId, chat) ->
        AlertDialog(
            onDismissRequest = { renameChatTarget = null },
            title = { Text(t(88)) },
            text = {
                OutlinedTextField(value = renameChatText, onValueChange = { renameChatText = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    enabled = renameChatText.isNotBlank(),
                    onClick = {
                        val next = renameChatText.trim()
                        renameChatTarget = null
                        scope.launch {
                            repo.runAuthed { b, tok ->
                                repo.api.post(
                                    b,
                                    "chats/title",
                                    tok,
                                    JSONObject()
                                        .put("project", projName)
                                        .put("profile", profileId)
                                        .put("id", chat.id)
                                        .put("title", next),
                                )
                            }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { renameChatTarget = null }) { Text(t(12)) } },
        )
    }

    confirmDelete?.let { (title, message, action) ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = extra.danger),
                    onClick = {
                        confirmDelete = null
                        scope.launch { action() }
                    },
                ) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text(t(12)) } },
        )
    }
}

private fun projectMatchesQuery(project: ProjectItem, query: String): Boolean {
    if (query.isEmpty()) return true
    return project.name.lowercase().contains(query) ||
        project.note.lowercase().contains(query) ||
        project.chats.any { it.title.lowercase().contains(query) }
}

@Composable
private fun ProjectTreeNode(
    project: ProjectItem,
    query: String,
    state: AppUiState,
    selectedSection: NavSection,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onNewChat: () -> Unit,
    onOpenChat: (ChatItem) -> Unit,
    onRenameProject: () -> Unit,
    onEditProjectNote: () -> Unit,
    onDeleteProject: () -> Unit,
    onRenameChat: (ChatItem) -> Unit,
    onArchiveChat: (ChatItem) -> Unit,
    onDeleteChat: (ChatItem) -> Unit,
    tNewChat: String,
    tRename: String,
    tArchive: String,
    tDelete: String,
) {
    val extra = LocalUtaruColors.current
    var projMenu by remember { mutableStateOf(false) }
    val projectMatches = query.isNotEmpty() &&
        (project.name.lowercase().contains(query) || project.note.lowercase().contains(query))

    // Exact match to terminal/app.js chat visibility filter
    val visibleChats = project.chats.filter { chat ->
        val visible = query.isNotEmpty() || state.showAllChats ||
            (!chat.subagent && (project.profile.isNullOrBlank() || chat.profile == project.profile))
        if (!visible) return@filter false
        if (chat.archived && query.isEmpty()) return@filter false
        if (query.isEmpty() || projectMatches) return@filter true
        chat.title.lowercase().contains(query)
    }.sortedByDescending { it.updated }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = extra.subtleText,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Rounded.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                if (project.note.isNotBlank()) "${project.name} (${project.note})" else project.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${visibleChats.size}",
                style = MaterialTheme.typography.labelSmall,
                color = extra.subtleText,
                modifier = Modifier.padding(end = 4.dp),
            )
            if (!project.profile.isNullOrBlank()) {
                IconButton(onClick = onNewChat, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = tNewChat, modifier = Modifier.size(16.dp))
                }
            }
            Box {
                IconButton(onClick = { projMenu = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = projMenu, onDismissRequest = { projMenu = false }) {
                    DropdownMenuItem(text = { Text(tRename) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { projMenu = false; onRenameProject() })
                    DropdownMenuItem(text = { Text("Note") }, leadingIcon = { Icon(Icons.Rounded.Code, null) }, onClick = { projMenu = false; onEditProjectNote() })
                    DropdownMenuItem(text = { Text(tDelete, color = extra.danger) }, leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = extra.danger) }, onClick = { projMenu = false; onDeleteProject() })
                }
            }
        }

        if (expanded && visibleChats.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(start = 24.dp, end = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                visibleChats.forEach { chat ->
                    val active = selectedSection == NavSection.CHAT &&
                        state.activeChat?.projectName == project.name &&
                        state.activeChat.chatId == chat.id
                    var chatMenu by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
                            .clickable { onOpenChat(chat) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = if (chat.unread) MaterialTheme.colorScheme.primary else extra.subtleText,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                chat.title.ifBlank { tNewChat },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (chat.unread || active) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (chat.updated > 0L) {
                                Text(
                                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(chat.updated)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.subtleText,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (chat.unread) {
                            Box(modifier = Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        }
                        Box {
                            IconButton(onClick = { chatMenu = true }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                            DropdownMenu(expanded = chatMenu, onDismissRequest = { chatMenu = false }) {
                                DropdownMenuItem(text = { Text(tRename) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { chatMenu = false; onRenameChat(chat) })
                                DropdownMenuItem(text = { Text(tArchive) }, leadingIcon = { Icon(Icons.Rounded.Archive, null) }, onClick = { chatMenu = false; onArchiveChat(chat) })
                                DropdownMenuItem(text = { Text(tDelete, color = extra.danger) }, leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = extra.danger) }, onClick = { chatMenu = false; onDeleteChat(chat) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badge: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val extra = LocalUtaruColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else extra.surfaceRaised)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else extra.border.copy(alpha = 0.7f),
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else extra.subtleText,
                modifier = Modifier.size(18.dp),
            )
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .align(Alignment.TopEnd)
                        .background(extra.danger, CircleShape),
                )
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else extra.subtleText,
        )
    }
}
