package io.github.yrmuq.utaru.mobile.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Hub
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.yrmuq.utaru.mobile.R
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ChatItem
import io.github.yrmuq.utaru.mobile.data.ProjectItem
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

    var searchQuery by remember { mutableStateOf("") }
    val expandedAccounts = remember { mutableStateMapOf<String, Boolean>() }
    val expandedProjects = remember { mutableStateMapOf<String, Boolean>() }

    var newProjectAccount by remember { mutableStateOf<Pair<Boolean, String?>>(false to null) }
    var newProjectName by remember { mutableStateOf("") }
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

    // Build Account -> Project -> Chat grouping
    val unassignedProjects = remember(projects, profiles, query) {
        val knownIds = profiles.map { it.id }.toSet()
        projects.filter { p ->
            (p.profile.isNullOrBlank() || p.profile !in knownIds) &&
                (query.isEmpty() || p.name.lowercase().contains(query) || p.chats.any { it.title.lowercase().contains(query) })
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_utaru_logo),
                contentDescription = "Utaru",
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)),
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
            IconButton(onClick = { scope.launch { repo.refreshAll() } }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = t(82), tint = extra.subtleText, modifier = Modifier.size(19.dp))
            }
            IconButton(
                onClick = {
                    newProjectName = ""
                    newProjectAccount = true to profiles.firstOrNull()?.id
                },
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = t(34), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(19.dp))
            }
        }

        if (!state.error.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extra.danger.copy(alpha = 0.14f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(state.error, style = MaterialTheme.typography.bodySmall, color = extra.danger, modifier = Modifier.weight(1f))
                TextButton(onClick = { repo.clearMessages() }) { Text(t(15), style = MaterialTheme.typography.labelSmall) }
            }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(t(16), style = MaterialTheme.typography.bodySmall) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        )

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        // Real Account -> Project -> Chat tree
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (profiles.isEmpty() && projects.isEmpty()) {
                item {
                    Text(
                        t(100),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            items(profiles, key = { "acc_${it.id}" }) { profile ->
                val accountProjects = projects.filter { p ->
                    val belongs = p.profile == profile.id || p.chats.any { it.profile == profile.id }
                    val matchesQuery = query.isEmpty() ||
                        profile.label.lowercase().contains(query) ||
                        p.name.lowercase().contains(query) ||
                        p.chats.any { it.profile == profile.id && it.title.lowercase().contains(query) }
                    belongs && matchesQuery
                }
                val isExpanded = expandedAccounts[profile.id] ?: true
                val usage = state.usages[profile.id]

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.surfaceRaised,
                    border = androidx.compose.foundation.BorderStroke(1.dp, extra.border.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        // Account header row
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
                                    newProjectAccount = true to profile.id
                                },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = t(34), modifier = Modifier.size(17.dp))
                            }
                        }

                        // Compact usage bars for this account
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
                                            profileId = profile.id,
                                            allChatsVisible = false,
                                            state = state,
                                            selectedSection = selectedSection,
                                            expanded = expandedProjects["${profile.id}:${proj.name}"]
                                                ?: (proj.name == state.activeChat?.projectName && state.activeChat.profileId == profile.id),
                                            onToggleExpand = {
                                                val key = "${profile.id}:${proj.name}"
                                                expandedProjects[key] = !(expandedProjects[key] ?: (proj.name == state.activeChat?.projectName))
                                            },
                                            onNewChat = { onOpenChat(profile.id, proj.name, null) },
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

            if (unassignedProjects.isNotEmpty()) {
                item(key = "acc_unassigned") {
                    val isExpanded = expandedAccounts["__unassigned"] ?: true
                    val fallbackProfile = profiles.firstOrNull()?.id.orEmpty()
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
                                    .clickable { expandedAccounts["__unassigned"] = !isExpanded }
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
                                Text(t(18), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            }
                            if (isExpanded) {
                                Column(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, bottom = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    unassignedProjects.forEach { proj ->
                                        ProjectTreeNode(
                                            project = proj,
                                            profileId = fallbackProfile,
                                            allChatsVisible = true,
                                            state = state,
                                            selectedSection = selectedSection,
                                            expanded = expandedProjects["unassigned:${proj.name}"] ?: false,
                                            onToggleExpand = {
                                                val key = "unassigned:${proj.name}"
                                                expandedProjects[key] = !(expandedProjects[key] ?: false)
                                            },
                                            onNewChat = { if (fallbackProfile.isNotBlank()) onOpenChat(fallbackProfile, proj.name, null) },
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
        }

        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        // Navigation strip (no sidebar drawer)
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

    if (newProjectAccount.first) {
        val targetProfile = newProjectAccount.second
        AlertDialog(
            onDismissRequest = { newProjectAccount = false to null },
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
                        newProjectAccount = false to null
                        newProjectName = ""
                        scope.launch {
                            val body = JSONObject().put("name", name)
                            if (!targetProfile.isNullOrBlank()) body.put("profile", targetProfile)
                            repo.runAuthed { b, tok -> repo.api.post(b, "projects", tok, body, idempotent = true) }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { newProjectAccount = false to null }) { Text(t(12)) } },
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

@Composable
private fun ProjectTreeNode(
    project: ProjectItem,
    profileId: String,
    allChatsVisible: Boolean,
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
    val visibleChats = project.chats.filter { c ->
        !c.archived && (allChatsVisible || profileId.isEmpty() || c.profile == profileId)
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
                project.name,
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
            IconButton(onClick = onNewChat, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = tNewChat, modifier = Modifier.size(16.dp))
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
