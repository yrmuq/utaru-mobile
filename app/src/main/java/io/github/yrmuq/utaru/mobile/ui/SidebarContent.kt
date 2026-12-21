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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import java.util.UUID

enum class NavSection {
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
    var selectedProfileId by remember(state.state.profiles) {
        mutableStateOf(state.state.profiles.firstOrNull()?.id.orEmpty())
    }
    val expandedProjects = remember { mutableStateMapOf<String, Boolean>() }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var newProjectName by remember { mutableStateOf("") }
    var renameChatTarget by remember { mutableStateOf<Triple<String, String, ChatItem>?>(null) }
    var renameChatText by remember { mutableStateOf("") }
    var renameProjectTarget by remember { mutableStateOf<ProjectItem?>(null) }
    var renameProjectText by remember { mutableStateOf("") }
    var noteProjectTarget by remember { mutableStateOf<ProjectItem?>(null) }
    var noteProjectText by remember { mutableStateOf("") }

    val activeProfile = state.state.profiles.firstOrNull { it.id == selectedProfileId }
        ?: state.state.profiles.firstOrNull()
    val effectiveProfileId = activeProfile?.id.orEmpty()

    val filteredProjects = remember(state.state.projects, searchQuery, state.showAllChats, effectiveProfileId) {
        val q = searchQuery.trim().lowercase()
        state.state.projects.filter { proj ->
            val matchProfile = state.showAllChats || proj.profile == null || proj.profile == effectiveProfileId ||
                proj.chats.any { it.profile == effectiveProfileId }
            val matchQuery = q.isEmpty() ||
                proj.name.lowercase().contains(q) ||
                proj.chats.any { it.title.lowercase().contains(q) }
            matchProfile && matchQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(extra.sidebar),
    ) {
        // Brand & Server header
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
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    state.activeServer?.label ?: t(1),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
        }

        // Accounts switcher & usage summary
        if (state.state.profiles.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.state.profiles.take(4).forEach { profile ->
                        val isSelected = profile.id == effectiveProfileId
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else extra.surfaceRaised,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else extra.border,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedProfileId = profile.id },
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text(
                                    profile.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    if (profile.signedIn) profile.provider else "sign in",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profile.signedIn) extra.subtleText else extra.warnAccent,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                val usage = state.usages[effectiveProfileId]
                if (usage != null && usage.windows.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(extra.surfaceRaised)
                            .border(1.dp, extra.border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                    modifier = Modifier.width(60.dp),
                                    maxLines = 1,
                                )
                                LinearProgressIndicator(
                                    progress = { (w.remaining.coerceIn(0, 100)) / 100f },
                                    modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)),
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
                } else if (usage?.issue != null) {
                    Text(
                        usage.detail ?: usage.issue,
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.warnAccent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Quick search & New project
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(t(16), style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp),
            )
            IconButton(
                onClick = { showNewProjectDialog = true },
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = t(34), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(t(70), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
            Switch(
                checked = state.showAllChats,
                onCheckedChange = { repo.updateShowAllChats(it) },
            )
        }

        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        // Projects & Chats tree
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (filteredProjects.isEmpty()) {
                item {
                    Text(
                        t(100),
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            items(filteredProjects, key = { it.name }) { proj ->
                val isExpanded = expandedProjects[proj.name] ?: (proj.name == state.activeChat?.projectName)
                val visibleChats = proj.chats.filter { c ->
                    !c.archived && (state.showAllChats || effectiveProfileId.isEmpty() || c.profile == effectiveProfileId)
                }.sortedByDescending { it.updated }
                var projMenu by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isExpanded) extra.surfaceRaised else Color.Transparent),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedProjects[proj.name] = !isExpanded }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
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
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            proj.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                val targetProfile = proj.profile ?: effectiveProfileId
                                if (targetProfile.isNotBlank()) onOpenChat(targetProfile, proj.name, null)
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = t(33), modifier = Modifier.size(16.dp))
                        }
                        Box {
                            IconButton(onClick = { projMenu = true }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(expanded = projMenu, onDismissRequest = { projMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(t(88)) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                    onClick = {
                                        projMenu = false
                                        renameProjectTarget = proj
                                        renameProjectText = proj.name
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Note") },
                                    leadingIcon = { Icon(Icons.Rounded.Code, null) },
                                    onClick = {
                                        projMenu = false
                                        noteProjectTarget = proj
                                        noteProjectText = proj.note
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(t(14), color = extra.danger) },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = extra.danger) },
                                    onClick = {
                                        projMenu = false
                                        scope.launch {
                                            repo.runAuthed { b, tok ->
                                                repo.api.post(b, "projects/delete", tok, JSONObject().put("name", proj.name).put("confirm", true))
                                            }
                                            repo.refreshState()
                                        }
                                    },
                                )
                            }
                        }
                    }
                    if (isExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 18.dp, end = 6.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            visibleChats.forEach { chat ->
                                val active = selectedSection == NavSection.CHAT &&
                                    state.activeChat?.projectName == proj.name &&
                                    state.activeChat.chatId == chat.id
                                var chatMenu by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent)
                                        .clickable { onOpenChat(chat.profile, proj.name, chat.id) }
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
                                    Text(
                                        chat.title.ifBlank { t(33) },
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (chat.unread || active) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (chat.unread) {
                                        Box(
                                            modifier = Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { chatMenu = true }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                        DropdownMenu(expanded = chatMenu, onDismissRequest = { chatMenu = false }) {
                                            DropdownMenuItem(
                                                text = { Text(t(88)) },
                                                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                                onClick = {
                                                    chatMenu = false
                                                    renameChatTarget = Triple(proj.name, chat.profile, chat)
                                                    renameChatText = chat.title
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t(89)) },
                                                leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                                                onClick = {
                                                    chatMenu = false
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
                                            )
                                            DropdownMenuItem(
                                                text = { Text(t(14), color = extra.danger) },
                                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = extra.danger) },
                                                onClick = {
                                                    chatMenu = false
                                                    scope.launch {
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

        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        // Full owner navigation bar (no separate web admin required)
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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

    if (showNewProjectDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = { Text(t(34)) },
            text = {
                OutlinedTextField(
                    value = newProjectName,
                    onValueChange = { newProjectName = it },
                    singleLine = true,
                    placeholder = { Text("my-project") },
                )
            },
            confirmButton = {
                Button(
                    enabled = newProjectName.isNotBlank(),
                    onClick = {
                        val name = newProjectName.trim()
                        showNewProjectDialog = false
                        newProjectName = ""
                        scope.launch {
                            val body = JSONObject().put("name", name)
                            if (effectiveProfileId.isNotBlank()) body.put("profile", effectiveProfileId)
                            repo.runAuthed { b, tok -> repo.api.post(b, "projects", tok, body, idempotent = true) }
                            repo.refreshState()
                        }
                    },
                ) { Text(t(13)) }
            },
            dismissButton = { TextButton(onClick = { showNewProjectDialog = false }) { Text(t(12)) } },
        )
    }

    renameProjectTarget?.let { proj ->
        AlertDialog(
            onDismissRequest = { renameProjectTarget = null },
            title = { Text(t(88)) },
            text = {
                OutlinedTextField(value = renameProjectText, onValueChange = { renameProjectText = it }, singleLine = true)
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
                OutlinedTextField(value = noteProjectText, onValueChange = { noteProjectText = it }, minLines = 3, maxLines = 6)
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
                OutlinedTextField(value = renameChatText, onValueChange = { renameChatText = it }, singleLine = true)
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
