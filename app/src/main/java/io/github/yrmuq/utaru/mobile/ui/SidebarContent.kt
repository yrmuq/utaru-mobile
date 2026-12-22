package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.R
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.ChatItem
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.ProfileItem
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
    val context = LocalContext.current
    val extra = LocalUtaruColors.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pullAccum by remember { mutableFloatStateOf(0f) }

    val expandedAccounts = remember { mutableStateMapOf<String, Boolean>() }
    val expandedLists = remember { mutableStateMapOf<String, Boolean>() }
    val expandedProjects = remember { mutableStateMapOf<String, Boolean>() }
    val expandedArchives = remember { mutableStateMapOf<String, Boolean>() }

    var modeMenu by remember { mutableStateOf(false) }
    var headerAddMenu by remember { mutableStateOf(false) }
    var newProjectTarget by remember { mutableStateOf(NewProjectTarget()) }
    var newProjectName by remember { mutableStateOf("") }
    var listDialogTarget by remember { mutableStateOf<Pair<Boolean, ProjectListItem?>>(false to null) }
    var listDialogName by remember { mutableStateOf("") }
    var renameChatTarget by remember { mutableStateOf<Triple<String, String, ChatItem>?>(null) }
    var renameChatText by remember { mutableStateOf("") }

    // Account edit dialog right from home tree
    var editAccountTarget by remember { mutableStateOf<ProfileItem?>(null) }
    var editAccountLabel by remember { mutableStateOf("") }
    var editAccountAccent by remember { mutableStateOf("") }

    // Project settings dialog (rename, note, bind account/list, remote control, diff, delete)
    var settingsProject by remember { mutableStateOf<ProjectItem?>(null) }
    var projNewName by remember { mutableStateOf("") }
    var projNote by remember { mutableStateOf("") }
    var projBindProfile by remember { mutableStateOf<String?>(null) }
    var projBindList by remember { mutableStateOf<String?>(null) }
    var diffDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    var confirmDelete by remember { mutableStateOf<Triple<String, String, suspend () -> Unit>?>(null) }

    val query = searchQuery.trim().lowercase()
    val profiles = state.state.profiles
    val projects = state.state.projects
    val projectLists = state.state.projectLists
    val validListIds = remember(projectLists) { projectLists.map { it.id }.toSet() }
    val pendingOps = state.state.raw.optJSONArray("pending").toObjectList()
    val unavailableIds = remember(state.state.raw) {
        val arr = state.state.raw.optJSONArray("unavailable") ?: return@remember emptySet<String>()
        List(arr.length()) { arr.optString(it) }.toSet()
    }
    val remoteItems = state.state.raw.optJSONArray("remote").toObjectList()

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
        // Header: mode switcher (Чаты / Проекты), showAllChats filter, refresh, + menu
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_utaru_logo),
                contentDescription = "Utaru",
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
            )
            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { modeMenu = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (selectedSection == NavSection.GITHUB) t(8) else t(1178),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Icon(Icons.Rounded.ExpandMore, t(1209), modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = modeMenu, onDismissRequest = { modeMenu = false }) {
                    DropdownMenuItem(text = { Text(t(1178)) }, onClick = { modeMenu = false; onSelectSection(NavSection.HOME) })
                    DropdownMenuItem(text = { Text("GitHub ${t(8)}") }, onClick = { modeMenu = false; onSelectSection(NavSection.GITHUB) })
                }
            }
            IconButton(
                onClick = { repo.updateShowAllChats(!state.showAllChats) },
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (state.showAllChats) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
            ) {
                Icon(Icons.Rounded.FilterList, t(263), tint = if (state.showAllChats) MaterialTheme.colorScheme.onPrimaryContainer else extra.subtleText, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { scope.launch { repo.refreshAll() } }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Refresh, t(2034), tint = extra.subtleText, modifier = Modifier.size(18.dp))
            }
            Box {
                IconButton(
                    onClick = { headerAddMenu = true },
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(Icons.Rounded.Add, t(1173), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = headerAddMenu, onDismissRequest = { headerAddMenu = false }) {
                    DropdownMenuItem(text = { Text(t(1174)) }, leadingIcon = { Icon(Icons.Rounded.AccountCircle, null) }, onClick = { headerAddMenu = false; onSelectSection(NavSection.ACCOUNTS) })
                    DropdownMenuItem(text = { Text(t(1175)) }, leadingIcon = { Icon(Icons.Rounded.SmartToy, null) }, onClick = { headerAddMenu = false; onSelectSection(NavSection.BOTS) })
                    DropdownMenuItem(text = { Text(t(1211)) }, leadingIcon = { Icon(Icons.Rounded.Layers, null) }, onClick = { headerAddMenu = false; listDialogName = ""; listDialogTarget = true to null })
                    DropdownMenuItem(text = { Text(t(8)) }, leadingIcon = { Icon(Icons.Rounded.Folder, null) }, onClick = { headerAddMenu = false; newProjectName = ""; newProjectTarget = NewProjectTarget(open = true, profileId = profiles.firstOrNull()?.id) })
                }
            }
        }

        if (!state.error.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(extra.danger.copy(alpha = 0.14f)).padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(state.error, style = MaterialTheme.typography.bodySmall, color = extra.danger, modifier = Modifier.weight(1f))
                TextButton(onClick = { repo.clearMessages() }) { Text(t(27), style = MaterialTheme.typography.labelSmall) }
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
                Icon(Icons.Rounded.Search, null, tint = extra.subtleText, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) Text(t(1234), style = MaterialTheme.typography.bodySmall, color = extra.subtleText)
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                IconButton(onClick = { searchQuery = ""; searchVisible = false }, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Close, t(27), tint = extra.subtleText, modifier = Modifier.size(15.dp))
                }
            }
        }

        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(pullToSearch)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Bots bar directly in tree (mirrors botUi.sidebar())
            if (query.isEmpty() && state.state.bots.isNotEmpty()) {
                item(key = "bots_strip") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.state.bots.forEach { bot ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extra.surfaceRaised,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (bot.approval) extra.warnBorder else extra.border.copy(alpha = 0.7f)),
                                modifier = Modifier.clickable { onSelectSection(NavSection.BOTS) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.SmartToy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                    Text(bot.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    if (bot.unread > 0 || bot.approval) {
                                        Box(modifier = Modifier.size(7.dp).background(if (bot.approval) extra.warnAccent else MaterialTheme.colorScheme.primary, CircleShape))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (profiles.isEmpty() && projectLists.isEmpty() && fallbackProjects.isEmpty()) {
                item { Text(t(2028), style = MaterialTheme.typography.bodySmall, color = extra.subtleText, modifier = Modifier.padding(14.dp)) }
            }

            // 1. Accounts -> Projects (strictly p.profile === account.id) -> Chats
            items(profiles, key = { "acc_${it.id}" }) { profile ->
                val idx = profiles.indexOfFirst { it.id == profile.id }
                val accountProjects = projects.filter { p -> p.profile == profile.id && projectMatchesQuery(p, query) }
                if (query.isNotEmpty() && accountProjects.isEmpty()) return@items
                val isExpanded = if (query.isNotEmpty()) true else (expandedAccounts[profile.id] ?: true)
                val usage = state.usages[profile.id]
                val needsLogin = !profile.signedIn && !profile.deleting
                val isUnavail = profile.id in unavailableIds
                var accMenu by remember { mutableStateOf(false) }

                val accentColor = remember(profile.accent) {
                    profile.accent?.trim()?.takeIf { Regex("^#[0-9a-fA-F]{6}$").matches(it) }?.let { hex ->
                        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.surfaceRaised,
                    border = androidx.compose.foundation.BorderStroke(1.dp, accentColor?.copy(alpha = 0.65f) ?: extra.border.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedAccounts[profile.id] = !isExpanded }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = extra.subtleText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.Person, null, tint = if (needsLogin) extra.warnAccent else MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = when {
                                    profile.deleting -> t(89)
                                    needsLogin -> t(300)
                                    isUnavail -> "${profile.provider} !"
                                    else -> profile.provider
                                }
                                Text(sub, style = MaterialTheme.typography.labelSmall, color = if (needsLogin || isUnavail) extra.warnAccent else extra.subtleText)
                            }
                            if (!profile.deleting && !needsLogin) {
                                IconButton(onClick = { newProjectName = ""; newProjectTarget = NewProjectTarget(open = true, profileId = profile.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Add, t(279, "name" to profile.label), modifier = Modifier.size(17.dp))
                                }
                            }
                            Box {
                                IconButton(onClick = { accMenu = true }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.MoreVert, null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = accMenu, onDismissRequest = { accMenu = false }) {
                                    DropdownMenuItem(text = { Text(t(275)) }, onClick = {
                                        accMenu = false; editAccountTarget = profile; editAccountLabel = profile.label; editAccountAccent = profile.accent.orEmpty()
                                    })
                                    if (profile.provider == "antigravity") {
                                        DropdownMenuItem(text = { Text(t(1237)) }, onClick = { accMenu = false; onSelectSection(NavSection.ACCOUNTS) })
                                    }
                                    if (idx > 0) {
                                        DropdownMenuItem(text = { Text(t(257)) }, leadingIcon = { Icon(Icons.Rounded.ArrowUpward, null) }, onClick = {
                                            accMenu = false
                                            val prev = profiles[idx - 1].id
                                            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "profiles/reorder", tok, JSONObject().put("profile", profile.id).put("before", prev)) }; repo.refreshState() }
                                        })
                                    }
                                    if (idx < profiles.lastIndex) {
                                        DropdownMenuItem(text = { Text(t(258)) }, leadingIcon = { Icon(Icons.Rounded.ArrowDownward, null) }, onClick = {
                                            accMenu = false
                                            val after = profiles.getOrNull(idx + 2)?.id
                                            scope.launch {
                                                val body = JSONObject().put("profile", profile.id).put("before", after ?: JSONObject.NULL)
                                                repo.runAuthed { b, tok -> repo.api.post(b, "profiles/reorder", tok, body) }
                                                repo.refreshState()
                                            }
                                        })
                                    }
                                    if (profile.signedIn) {
                                        DropdownMenuItem(text = { Text(t(1241)) }, onClick = {
                                            accMenu = false
                                            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "profiles/logout", tok, JSONObject().put("profile", profile.id)) }; repo.refreshAll() }
                                        })
                                    }
                                    DropdownMenuItem(text = { Text(t(78), color = extra.danger) }, onClick = {
                                        accMenu = false
                                        confirmDelete = Triple(t(78), profile.label) {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles/delete", tok, JSONObject().put("profile", profile.id).put("confirm", true)) }
                                            repo.refreshAll()
                                        }
                                    })
                                }
                            }
                        }

                        if (needsLogin) {
                            OutlinedButton(onClick = { onSelectSection(NavSection.ACCOUNTS) }, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp).fillMaxWidth()) {
                                Text(t(37))
                            }
                        }

                        if (usage != null && usage.windows.isNotEmpty()) {
                            Column(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                usage.windows.take(2).forEach { w ->
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(w.label, style = MaterialTheme.typography.labelSmall, color = extra.subtleText, modifier = Modifier.width(56.dp), maxLines = 1)
                                        LinearProgressIndicator(
                                            progress = { w.remaining.coerceIn(0, 100) / 100f },
                                            modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)),
                                            color = when { w.remaining < 15 -> extra.danger; w.remaining < 35 -> extra.warnAccent; else -> MaterialTheme.colorScheme.primary },
                                            trackColor = extra.border.copy(alpha = 0.6f),
                                        )
                                        Text("${w.remaining}%", style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                                    }
                                }
                            }
                        } else if (usage?.issue != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { scope.launch { repo.refreshUsage(profile.id, true) } }.padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(usage.detail ?: usage.issue, style = MaterialTheme.typography.labelSmall, color = extra.warnAccent, maxLines = 2, modifier = Modifier.weight(1f))
                                Icon(Icons.Rounded.Refresh, t(2034), tint = extra.warnAccent, modifier = Modifier.size(14.dp))
                            }
                        }

                        if (isExpanded) {
                            if (accountProjects.isEmpty()) {
                                Text(t(if (needsLogin) 300 else 38), style = MaterialTheme.typography.bodySmall, color = extra.subtleText, modifier = Modifier.padding(start = 36.dp, bottom = 8.dp))
                            } else {
                                Column(modifier = Modifier.padding(start = 10.dp, end = 6.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    accountProjects.forEach { proj ->
                                        ProjectTreeNode(
                                            project = proj,
                                            query = query,
                                            state = state,
                                            selectedSection = selectedSection,
                                            expanded = if (query.isNotEmpty()) true else (expandedProjects[proj.name] ?: (proj.name == state.activeChat?.projectName)),
                                            archiveExpanded = if (query.isNotEmpty()) true else (expandedArchives[proj.name] ?: false),
                                            onToggleExpand = { expandedProjects[proj.name] = !(expandedProjects[proj.name] ?: (proj.name == state.activeChat?.projectName)) },
                                            onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                            onNewChat = { proj.profile?.let { onOpenChat(it, proj.name, null) } },
                                            onOpenChat = { chat -> onOpenChat(chat.profile, proj.name, chat.id) },
                                            onProjectSettings = {
                                                settingsProject = proj; projNewName = proj.name; projNote = proj.note
                                                projBindProfile = proj.profile; projBindList = proj.list
                                            },
                                            onRenameChat = { chat -> renameChatTarget = Triple(proj.name, chat.profile, chat); renameChatText = chat.title },
                                            onArchiveChat = { chat ->
                                                scope.launch {
                                                    repo.runAuthed { b, tok -> repo.api.post(b, "chats/archive", tok, JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("archived", !chat.archived)) }
                                                    repo.refreshState()
                                                }
                                            },
                                            onDeleteChat = { chat ->
                                                confirmDelete = Triple(t(29), chat.title.ifBlank { t(30) }) {
                                                    repo.runAuthed { b, tok -> repo.api.post(b, "chats/delete", tok, JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("confirm", true)) }
                                                    repo.refreshState()
                                                }
                                            },
                                            t = t,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Project Lists (!p.profile && p.list === list.id)
            items(projectLists, key = { "list_${it.id}" }) { list ->
                val listProjects = projects.filter { p -> p.profile.isNullOrBlank() && p.list == list.id && projectMatchesQuery(p, query) }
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
                            modifier = Modifier.fillMaxWidth().clickable { expandedLists[list.id] = !isExpanded }.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = extra.subtleText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.Layers, null, tint = extra.subtleText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(list.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { newProjectName = ""; newProjectTarget = NewProjectTarget(open = true, listId = list.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Add, t(279, "name" to list.name), modifier = Modifier.size(17.dp))
                            }
                            Box {
                                IconButton(onClick = { listMenu = true }, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.MoreVert, null, modifier = Modifier.size(16.dp)) }
                                DropdownMenu(expanded = listMenu, onDismissRequest = { listMenu = false }) {
                                    DropdownMenuItem(text = { Text(t(1214)) }, onClick = { listMenu = false; listDialogName = list.name; listDialogTarget = true to list })
                                    DropdownMenuItem(text = { Text(t(1215), color = extra.danger) }, onClick = {
                                        listMenu = false
                                        confirmDelete = Triple(t(1215), list.name) {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "project-lists/delete", tok, JSONObject().put("id", list.id)) }
                                            repo.refreshState()
                                        }
                                    })
                                }
                            }
                        }
                        if (isExpanded) {
                            if (listProjects.isEmpty()) {
                                Text(t(38), style = MaterialTheme.typography.bodySmall, color = extra.subtleText, modifier = Modifier.padding(start = 36.dp, bottom = 8.dp))
                            } else {
                                Column(modifier = Modifier.padding(start = 10.dp, end = 6.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    listProjects.forEach { proj ->
                                        ProjectTreeNode(
                                            project = proj,
                                            query = query,
                                            state = state,
                                            selectedSection = selectedSection,
                                            expanded = if (query.isNotEmpty()) true else (expandedProjects[proj.name] ?: false),
                                            archiveExpanded = if (query.isNotEmpty()) true else (expandedArchives[proj.name] ?: false),
                                            onToggleExpand = { expandedProjects[proj.name] = !(expandedProjects[proj.name] ?: false) },
                                            onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                            onNewChat = { profiles.firstOrNull()?.id?.let { onOpenChat(it, proj.name, null) } },
                                            onOpenChat = { chat -> onOpenChat(chat.profile, proj.name, chat.id) },
                                            onProjectSettings = {
                                                settingsProject = proj; projNewName = proj.name; projNote = proj.note
                                                projBindProfile = proj.profile; projBindList = proj.list
                                            },
                                            onRenameChat = { chat -> renameChatTarget = Triple(proj.name, chat.profile, chat); renameChatText = chat.title },
                                            onArchiveChat = { chat ->
                                                scope.launch {
                                                    repo.runAuthed { b, tok -> repo.api.post(b, "chats/archive", tok, JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("archived", !chat.archived)) }
                                                    repo.refreshState()
                                                }
                                            },
                                            onDeleteChat = { chat ->
                                                confirmDelete = Triple(t(29), chat.title.ifBlank { t(30) }) {
                                                    repo.runAuthed { b, tok -> repo.api.post(b, "chats/delete", tok, JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("confirm", true)) }
                                                    repo.refreshState()
                                                }
                                            },
                                            t = t,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Fallback only if project has neither profile nor valid list (mirrors app.js purgatory)
            if (fallbackProjects.isNotEmpty()) {
                item(key = "acc_fallback") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extra.surfaceRaised,
                        border = androidx.compose.foundation.BorderStroke(1.dp, extra.border.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.FolderOff, null, tint = extra.subtleText, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(t(17), style = MaterialTheme.typography.titleSmall)
                            }
                            fallbackProjects.forEach { proj ->
                                ProjectTreeNode(
                                    project = proj,
                                    query = query,
                                    state = state,
                                    selectedSection = selectedSection,
                                    expanded = expandedProjects[proj.name] ?: false,
                                    archiveExpanded = expandedArchives[proj.name] ?: false,
                                    onToggleExpand = { expandedProjects[proj.name] = !(expandedProjects[proj.name] ?: false) },
                                    onToggleArchive = { expandedArchives[proj.name] = !(expandedArchives[proj.name] ?: false) },
                                    onNewChat = { profiles.firstOrNull()?.id?.let { onOpenChat(it, proj.name, null) } },
                                    onOpenChat = { chat -> onOpenChat(chat.profile, proj.name, chat.id) },
                                    onProjectSettings = {
                                        settingsProject = proj; projNewName = proj.name; projNote = proj.note
                                        projBindProfile = proj.profile; projBindList = proj.list
                                    },
                                    onRenameChat = { chat -> renameChatTarget = Triple(proj.name, chat.profile, chat); renameChatText = chat.title },
                                    onArchiveChat = { chat ->
                                        scope.launch {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "chats/archive", tok, JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("archived", !chat.archived)) }
                                            repo.refreshState()
                                        }
                                    },
                                    onDeleteChat = { chat ->
                                        confirmDelete = Triple(t(29), chat.title.ifBlank { t(30) }) {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "chats/delete", tok, JSONObject().put("project", proj.name).put("profile", chat.profile).put("id", chat.id).put("confirm", true)) }
                                            repo.refreshState()
                                        }
                                    },
                                    t = t,
                                )
                            }
                        }
                    }
                }
            }

            // Pending operations retry
            if (pendingOps.isNotEmpty()) {
                items(pendingOps, key = { "pend_${it.optString("id")}" }) { op ->
                    OutlinedButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "projects/retry", tok, JSONObject().put("id", op.optString("id"))) }
                            repo.refreshState()
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(t(40, "name" to op.optString("oldName", op.optString("id"))))
                    }
                }
            }
        }

        HorizontalDivider(color = extra.border.copy(alpha = 0.7f))

        // Navigation strip + versions footer
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SidebarToolButton(Icons.Rounded.SmartToy, t(1175), selectedSection == NavSection.BOTS, state.state.bots.sumOf { it.unread }, Modifier.weight(1f)) { onSelectSection(NavSection.BOTS) }
                SidebarToolButton(Icons.Rounded.Code, "GitHub", selectedSection == NavSection.GITHUB, 0, Modifier.weight(1f)) { onSelectSection(NavSection.GITHUB) }
                SidebarToolButton(Icons.Rounded.VpnKey, t(574), selectedSection == NavSection.INTEGRATIONS, 0, Modifier.weight(1f)) { onSelectSection(NavSection.INTEGRATIONS) }
                SidebarToolButton(Icons.Rounded.Extension, t(744), selectedSection == NavSection.EXTENSIONS, 0, Modifier.weight(1f)) { onSelectSection(NavSection.EXTENSIONS) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SidebarToolButton(Icons.Rounded.Security, t(615), selectedSection == NavSection.SECURITY, state.state.securityUnread, Modifier.weight(1f)) { onSelectSection(NavSection.SECURITY) }
                SidebarToolButton(Icons.Rounded.Hub, t(1000), selectedSection == NavSection.PROXY, 0, Modifier.weight(1f)) { onSelectSection(NavSection.PROXY) }
                SidebarToolButton(Icons.Rounded.AccountCircle, t(1174), selectedSection == NavSection.ACCOUNTS, 0, Modifier.weight(1f)) { onSelectSection(NavSection.ACCOUNTS) }
                SidebarToolButton(Icons.Rounded.Settings, t(295), selectedSection == NavSection.SETTINGS, 0, Modifier.weight(1f)) { onSelectSection(NavSection.SETTINGS) }
            }
            val verText = buildString {
                state.serverInfo?.version?.takeIf { it.isNotBlank() }?.let { append("Server $it") }
                state.state.releases.forEach { if (it.current.isNotBlank()) append(" · ${it.provider} ${it.current}") }
            }
            if (verText.isNotBlank()) {
                Text(verText, style = MaterialTheme.typography.labelSmall, color = extra.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
            }
        }
    }

    if (newProjectTarget.open) {
        val target = newProjectTarget
        AlertDialog(
            onDismissRequest = { newProjectTarget = NewProjectTarget() },
            title = { Text(t(299)) },
            text = { OutlinedTextField(value = newProjectName, onValueChange = { newProjectName = it }, singleLine = true, label = { Text(t(823)) }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = newProjectName.isNotBlank(), onClick = {
                    val name = newProjectName.trim()
                    newProjectTarget = NewProjectTarget(); newProjectName = ""
                    scope.launch {
                        val body = JSONObject().put("name", name)
                        if (!target.profileId.isNullOrBlank()) body.put("profile", target.profileId)
                        else if (!target.listId.isNullOrBlank()) body.put("list", target.listId)
                        repo.runAuthed { b, tok -> repo.api.post(b, "projects", tok, body, idempotent = true) }
                        repo.refreshState()
                    }
                }) { Text(t(299)) }
            },
            dismissButton = { TextButton(onClick = { newProjectTarget = NewProjectTarget() }) { Text(t(12)) } },
        )
    }

    if (listDialogTarget.first) {
        val editing = listDialogTarget.second
        AlertDialog(
            onDismissRequest = { listDialogTarget = false to null },
            title = { Text(if (editing == null) t(1212) else t(1214)) },
            text = { OutlinedTextField(value = listDialogName, onValueChange = { listDialogName = it }, singleLine = true, label = { Text(t(1213)) }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = listDialogName.isNotBlank(), onClick = {
                    val name = listDialogName.trim()
                    listDialogTarget = false to null
                    scope.launch {
                        if (editing == null) repo.runAuthed { b, tok -> repo.api.post(b, "project-lists", tok, JSONObject().put("name", name)) }
                        else repo.runAuthed { b, tok -> repo.api.post(b, "project-lists/rename", tok, JSONObject().put("id", editing.id).put("name", name)) }
                        repo.refreshState()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { listDialogTarget = false to null }) { Text(t(12)) } },
        )
    }

    editAccountTarget?.let { acc ->
        AlertDialog(
            onDismissRequest = { editAccountTarget = null },
            title = { Text(t(275)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editAccountLabel, onValueChange = { editAccountLabel = it }, label = { Text(t(823)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editAccountAccent, onValueChange = { editAccountAccent = it }, label = { Text("#RRGGBB") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = editAccountLabel.isNotBlank(), onClick = {
                    editAccountTarget = null
                    scope.launch {
                        val body = JSONObject().put("profile", acc.id).put("label", editAccountLabel.trim())
                        if (editAccountAccent.isNotBlank()) body.put("accent", editAccountAccent.trim())
                        repo.runAuthed { b, tok -> repo.api.post(b, "profiles/edit", tok, body) }
                        repo.refreshState()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { editAccountTarget = null }) { Text(t(12)) } },
        )
    }

    settingsProject?.let { proj ->
        val remote = remoteItems.firstOrNull { it.optString("project") == proj.name }
        val remoteEnabled = remote?.optBoolean("enabled") == true
        val remoteUrl = remote?.optString("url").orEmpty()
        AlertDialog(
            onDismissRequest = { settingsProject = null },
            title = { Text("${t(961)} · ${proj.name}") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = projNewName, onValueChange = { projNewName = it }, label = { Text(t(823)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = projNote, onValueChange = { projNote = it }, label = { Text(t(586)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Text(t(1174), style = MaterialTheme.typography.labelMedium, color = extra.subtleText)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        profiles.forEach { p ->
                            FilterChip(selected = projBindProfile == p.id, onClick = { projBindProfile = p.id; projBindList = null }, label = { Text(p.label) })
                        }
                        projectLists.forEach { l ->
                            FilterChip(selected = projBindProfile == null && projBindList == l.id, onClick = { projBindProfile = null; projBindList = l.id }, label = { Text(l.name) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            scope.launch {
                                val res = repo.runAuthed { b, tok -> repo.api.post(b, "projects/diff", tok, JSONObject().put("project", proj.name)) }
                                val diffText = res?.optString("diff").orEmpty().ifBlank {
                                    res?.optJSONArray("files").toObjectList().joinToString("\n") { f ->
                                        "${f.optString("status")} ${f.optString("path", f.optString("file"))}".trim()
                                    }
                                }
                                diffDialog = proj.name to diffText.ifBlank { t(2028) }
                            }
                        }) { Text(t(1228)) }
                        if (!proj.profile.isNullOrBlank()) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "projects/remote", tok, JSONObject().put("project", proj.name).put("enabled", !remoteEnabled)) }
                                    repo.refreshState()
                                }
                            }) { Text(if (remoteEnabled) t(1005) else "Remote") }
                        }
                        if (remoteEnabled && remoteUrl.startsWith("https://")) {
                            OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, remoteUrl.toUri())) } }) {
                                Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(t(75))
                            }
                        }
                    }
                    TextButton(onClick = {
                        val name = proj.name
                        settingsProject = null
                        confirmDelete = Triple(t(294), name) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "projects/delete", tok, JSONObject().put("name", name).put("confirm", true)) }
                            repo.refreshState()
                        }
                    }) { Text(t(294), color = extra.danger) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val oldName = proj.name
                    val nextName = projNewName.trim().ifBlank { oldName }
                    val note = projNote
                    val bindP = projBindProfile
                    val bindL = projBindList
                    settingsProject = null
                    scope.launch {
                        var activeName = oldName
                        if (nextName != oldName) {
                            val r = repo.runAuthed { b, tok -> repo.api.post(b, "projects/rename", tok, JSONObject().put("name", oldName).put("newName", nextName)) }
                            if (r != null) activeName = nextName
                        }
                        if (note != proj.note) {
                            repo.runAuthed { b, tok -> repo.api.post(b, "projects/note", tok, JSONObject().put("name", activeName).put("note", note)) }
                        }
                        if (bindP != proj.profile || bindL != proj.list) {
                            val bindBody = JSONObject().put("name", activeName)
                            bindBody.put("profile", bindP ?: JSONObject.NULL)
                            bindBody.put("list", bindL ?: JSONObject.NULL)
                            repo.runAuthed { b, tok -> repo.api.post(b, "projects/bind", tok, bindBody) }
                        }
                        repo.refreshState()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { settingsProject = null }) { Text(t(12)) } },
        )
    }

    diffDialog?.let { (projName, diffText) ->
        AlertDialog(
            onDismissRequest = { diffDialog = null },
            title = { Text("${t(1228)} · $projName") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text(diffText.take(6000), style = UtaruMonoStyle)
                }
            },
            confirmButton = { TextButton(onClick = { diffDialog = null }) { Text(t(27)) } },
        )
    }

    renameChatTarget?.let { (projName, profileId, chat) ->
        AlertDialog(
            onDismissRequest = { renameChatTarget = null },
            title = { Text(t(2040)) },
            text = { OutlinedTextField(value = renameChatText, onValueChange = { renameChatText = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(enabled = renameChatText.isNotBlank(), onClick = {
                    val next = renameChatText.trim()
                    renameChatTarget = null
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "chats/title", tok, JSONObject().put("project", projName).put("profile", profileId).put("id", chat.id).put("title", next))
                        }
                        repo.refreshState()
                    }
                }) { Text(t(14)) }
            },
            dismissButton = { TextButton(onClick = { renameChatTarget = null }) { Text(t(12)) } },
        )
    }

    confirmDelete?.let { (title, message, action) ->
        ConfirmActionDialog(title, message, t(29), t(12), onConfirm = { scope.launch { action() } }, onDismiss = { confirmDelete = null })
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
    archiveExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleArchive: () -> Unit,
    onNewChat: () -> Unit,
    onOpenChat: (ChatItem) -> Unit,
    onProjectSettings: () -> Unit,
    onRenameChat: (ChatItem) -> Unit,
    onArchiveChat: (ChatItem) -> Unit,
    onDeleteChat: (ChatItem) -> Unit,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
) {
    val extra = LocalUtaruColors.current
    val projectMatches = query.isNotEmpty() && (project.name.lowercase().contains(query) || project.note.lowercase().contains(query))
    val filteredChats = project.chats.filter { chat ->
        val visible = query.isNotEmpty() || state.showAllChats ||
            (!chat.subagent && (project.profile.isNullOrBlank() || chat.profile == project.profile))
        if (!visible) return@filter false
        if (query.isEmpty() || projectMatches) return@filter true
        chat.title.lowercase().contains(query)
    }
    val activeChats = filteredChats.filter { !it.archived }.sortedByDescending { it.updated }
    val archivedChats = if (state.showAllChats || query.isNotEmpty()) filteredChats.filter { it.archived }.sortedByDescending { it.updated } else emptyList()
    val projectStatus = state.state.sessions.filter { it.project == project.name }.map { it.status }
    val activityColor = when {
        "waiting" in projectStatus -> extra.warnAccent
        "working" in projectStatus || "busy" in projectStatus -> extra.ok
        else -> null
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggleExpand).padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = extra.subtleText, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                if (project.note.isNotBlank()) "${project.name} (${project.note})" else project.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (activityColor != null) {
                Box(modifier = Modifier.padding(end = 6.dp).size(7.dp).background(activityColor, CircleShape))
            }
            if (!project.profile.isNullOrBlank()) {
                IconButton(onClick = onNewChat, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Add, t(32), modifier = Modifier.size(16.dp)) }
            }
            IconButton(onClick = onProjectSettings, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.MoreVert, t(961), modifier = Modifier.size(16.dp)) }
        }

        if (expanded) {
            Column(modifier = Modifier.padding(start = 24.dp, end = 4.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (activeChats.isEmpty() && archivedChats.isEmpty()) {
                    Text(t(34), style = MaterialTheme.typography.labelSmall, color = extra.subtleText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                activeChats.forEach { chat ->
                    ChatRow(project, chat, selectedSection, state, onOpenChat, onRenameChat, onArchiveChat, onDeleteChat, t)
                }
                if (archivedChats.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(onClick = onToggleArchive).padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (archiveExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = extra.subtleText, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t(35, "count" to archivedChats.size), style = MaterialTheme.typography.labelSmall, color = extra.subtleText)
                    }
                    if (archiveExpanded) {
                        archivedChats.forEach { chat ->
                            ChatRow(project, chat, selectedSection, state, onOpenChat, onRenameChat, onArchiveChat, onDeleteChat, t)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRow(
    project: ProjectItem,
    chat: ChatItem,
    selectedSection: NavSection,
    state: AppUiState,
    onOpenChat: (ChatItem) -> Unit,
    onRenameChat: (ChatItem) -> Unit,
    onArchiveChat: (ChatItem) -> Unit,
    onDeleteChat: (ChatItem) -> Unit,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
) {
    val extra = LocalUtaruColors.current
    val active = selectedSection == NavSection.CHAT && state.activeChat?.projectName == project.name && state.activeChat.chatId == chat.id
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
        Icon(Icons.Rounded.ChatBubbleOutline, null, tint = if (chat.unread) MaterialTheme.colorScheme.primary else extra.subtleText, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(7.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                chat.title.ifBlank { t(30) },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (chat.unread || active) FontWeight.SemiBold else FontWeight.Normal),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (chat.updated > 0L) {
                Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(chat.updated)), style = MaterialTheme.typography.labelSmall, color = extra.subtleText, maxLines = 1)
            }
        }
        if (chat.unread) Box(modifier = Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        Box {
            IconButton(onClick = { chatMenu = true }, modifier = Modifier.size(26.dp)) { Icon(Icons.Rounded.MoreVert, null, modifier = Modifier.size(14.dp)) }
            DropdownMenu(expanded = chatMenu, onDismissRequest = { chatMenu = false }) {
                DropdownMenuItem(text = { Text(t(2040)) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { chatMenu = false; onRenameChat(chat) })
                DropdownMenuItem(text = { Text(if (chat.archived) t(2042) else t(2041)) }, leadingIcon = { Icon(Icons.Rounded.Archive, null) }, onClick = { chatMenu = false; onArchiveChat(chat) })
                DropdownMenuItem(text = { Text(t(29), color = extra.danger) }, leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = extra.danger) }, onClick = { chatMenu = false; onDeleteChat(chat) })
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
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else extra.border.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box {
            Icon(icon, label, tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else extra.subtleText, modifier = Modifier.size(18.dp))
            if (badge > 0) Box(modifier = Modifier.size(8.dp).align(Alignment.TopEnd).background(extra.danger, CircleShape))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else extra.subtleText)
    }
}
