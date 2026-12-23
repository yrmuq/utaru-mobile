package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.BuildConfig
import io.github.yrmuq.utaru.mobile.R
import io.github.yrmuq.utaru.mobile.data.AppNotificationSettings
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.AuthStatus
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.NotificationHelper
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.ProjectItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen Settings with a vertical row-by-row tab menu and slide navigation into each tab:
 * Main | Proxy | Skills | Plugins | Vault | Security | Notifications | Dev.
 */
@Composable
fun SettingsScreen(
    selectedTab: String?,
    onSelectTab: (String?) -> Unit,
    state: AppUiState,
    repo: UtaruRepository,
    onSyncBgService: () -> Unit,
    onOpenThemeEditor: () -> Unit,
    onOpenSecurityJournal: () -> Unit,
    onOpenRecovery: () -> Unit,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val m = LocalUtaruMetrics.current
    val headerInk = p.headerInk
    val winInk = p.windowInk

    data class SettingsTabEntry(val id: String, val label: String, val icon: ImageVector)
    val tabs = buildList {
        add(SettingsTabEntry("main", t(573), Icons.Rounded.Tune))
        add(SettingsTabEntry("proxy", t(1000), Icons.Rounded.Public))
        add(SettingsTabEntry("skills", t(744), Icons.Rounded.Extension))
        add(SettingsTabEntry("plugins", t(960), Icons.Rounded.Widgets))
        add(SettingsTabEntry("vault", t(574), Icons.Rounded.Key))
        add(SettingsTabEntry("security", t(615), Icons.Rounded.Security))
        add(SettingsTabEntry("notifications", t(616), Icons.Rounded.Notifications))
        add(SettingsTabEntry("data", if (t.code == "ru") "Данные" else "Data", Icons.Rounded.Storage))
        add(SettingsTabEntry("updates", if (t.code == "ru") "Обновления" else "Updates", Icons.Rounded.SystemUpdate))
        add(SettingsTabEntry("about", if (t.code == "ru") "О приложении" else "About", Icons.Rounded.Info))
        if (state.devModeUnlocked) {
            add(SettingsTabEntry("dev", "Dev", Icons.Rounded.Code))
        }
    }

    BackHandler {
        if (selectedTab != null) onSelectTab(null) else onDismiss()
    }

    val currentTitle = selectedTab?.let { id ->
        tabs.firstOrNull { it.id == id }?.label ?: if (id == "dev") "Dev" else null
    } ?: t(295)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(p.windows)
            .navigationBarsPadding()
            .imePadding(),
        color = p.windows,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Full-screen Settings header bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.header)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UtaruIconBtn(
                        onClick = { if (selectedTab != null) onSelectTab(null) else onDismiss() },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            t(27),
                            tint = headerInk.fg,
                            modifier = Modifier.size(m.uiControlIcon.dp),
                        )
                    }
                    Text(
                        text = currentTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = headerInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                UtaruDivider()
            }

            // Animated vertical list <-> tab detail
            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    if (targetState != null && initialState == null) {
                        (slideInHorizontally(tween(240)) { it } + fadeIn(tween(180)))
                            .togetherWith(slideOutHorizontally(tween(240)) { -it / 4 } + fadeOut(tween(180)))
                    } else if (targetState == null && initialState != null) {
                        (slideInHorizontally(tween(240)) { -it / 4 } + fadeIn(tween(180)))
                            .togetherWith(slideOutHorizontally(tween(240)) { it } + fadeOut(tween(180)))
                    } else {
                        fadeIn(tween(160)).togetherWith(fadeOut(tween(160)))
                    }
                },
                label = "settingsTabTransition",
            ) { activeTab ->
                if (activeTab == null) {
                    // Vertical row-by-row Settings tabs list
                    val devModCount = state.devMetrics.modifiedCount() + (if (!state.showAccountSideAccent) 1 else 0)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                    ) {
                        tabs.forEachIndexed { idx, entry ->
                            if (entry.id == "dev") {
                                UtaruDivider(modifier = Modifier.padding(vertical = 6.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectTab(entry.id) }
                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(
                                    entry.icon,
                                    contentDescription = null,
                                    tint = if (entry.id == "dev" && devModCount > 0) p.link else winInk.muted,
                                    modifier = Modifier.size((m.uiControlIcon + 2).dp),
                                )
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = winInk.fg,
                                    modifier = Modifier.weight(1f),
                                )
                                if (entry.id == "dev" && devModCount > 0) {
                                    Text(
                                        text = "$devModCount",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = p.accentInk.fg,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.accent)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = winInk.muted,
                                    modifier = Modifier.size((m.uiControlIcon + 2).dp),
                                )
                            }
                            if (idx < tabs.lastIndex && tabs[idx + 1].id != "dev") {
                                UtaruDivider(modifier = Modifier.padding(start = 52.dp), alpha = 0.55f)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (activeTab) {
                            "main" -> SettingsMainTab(
                                state = state,
                                repo = repo,
                                onSyncBgService = onSyncBgService,
                                onOpenThemeEditor = { onDismiss(); onOpenThemeEditor() },
                                onOpenDemo = { repo.openThemeDemo(); onDismiss() },
                                onOpenRecovery = { onDismiss(); onOpenRecovery() },
                                onAddServer = { onDismiss(); repo.enterAddServerMode() },
                            )
                            "proxy" -> SettingsProxyTab(repo = repo)
                            "skills" -> SettingsPackagesTab(kind = "skills", repo = repo)
                            "plugins" -> SettingsPackagesTab(kind = "plugins", repo = repo)
                            "vault" -> SettingsVaultTab(repo = repo)
                            "security" -> SettingsSecurityTab(
                                state = state,
                                repo = repo,
                                onOpenSecurityJournal = { onDismiss(); onOpenSecurityJournal() },
                            )
                            "notifications" -> SettingsNotificationsTab(repo = repo)
                            "data" -> SettingsDataTab(state = state, repo = repo)
                            "updates" -> SettingsUpdatesTab(state = state, repo = repo)
                            "about" -> SettingsAboutTab(
                                repo = repo,
                                onUnlockDev = {
                                    repo.setDevModeUnlocked(true)
                                    onSelectTab("dev")
                                },
                            )
                            "dev" -> SettingsDevTab(state = state, repo = repo)
                        }
                    }
                }
            }
        }
    }
}

// ==================== DATA TAB ====================

private data class DataChatRow(
    val profileId: String,
    val id: String,
    val title: String,
    val sizeText: String,
    val sizeBytes: Long,
    val modified: String,
    val archived: Boolean,
    val projectName: String?,
    val inProjectChats: Boolean,
)

private data class DataProjectEntry(
    val key: String,
    val name: String,
    val project: ProjectItem?,
    val profile: ProfileItem?,
    val chats: List<DataChatRow>,
    val totalBytes: Long,
    val isOther: Boolean = false,
)

private fun formatDataBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / kb)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / mb)
        else -> String.format(Locale.US, "%.2f GB", bytes / gb)
    }
}

@Composable
private fun SettingsDataTab(state: AppUiState, repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()
    val isRu = t.code == "ru"
    val baseUrl = repo.currentBaseUrl()
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    var loading by remember { mutableStateOf(false) }
    var storageByProfile by remember { mutableStateOf<Map<String, JSONObject>>(emptyMap()) }
    var selectedProjectKey by remember { mutableStateOf<String?>(null) }
    var deleteChatTarget by remember { mutableStateOf<DataChatRow?>(null) }
    var busyAction by remember { mutableStateOf(false) }

    // Antigravity clean filter state
    var olderThan by remember { mutableStateOf("30d") }
    var minSize by remember { mutableStateOf("") }
    var keepRecent by remember { mutableStateOf("20") }
    var previewNote by remember { mutableStateOf<String?>(null) }

    fun reload() {
        if (loading) return
        scope.launch {
            loading = true
            try {
                val signedIn = state.state.profiles.filter { it.signedIn }
                val fetched = coroutineScope {
                    signedIn.map { prof ->
                        async {
                            val res = repo.runAuthed { b, tok ->
                                repo.api.post(
                                    b,
                                    "profiles/conversations",
                                    tok,
                                    JSONObject().put("profile", prof.id).put("action", "list"),
                                )
                            }
                            prof.id to res
                        }
                    }.awaitAll()
                }
                val map = mutableMapOf<String, JSONObject>()
                fetched.forEach { (id, obj) -> if (obj != null) map[id] = obj }
                storageByProfile = map
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(state.state.profiles.map { "${it.id}:${it.signedIn}" }) {
        reload()
    }

    BackHandler(enabled = selectedProjectKey != null) {
        selectedProjectKey = null
        previewNote = null
    }

    val profileById = remember(state.state.profiles) { state.state.profiles.associateBy { it.id } }

    val convIndex = remember(storageByProfile) {
        val byKey = mutableMapOf<Pair<String, String>, JSONObject>()
        val allList = mutableListOf<Pair<String, JSONObject>>()
        storageByProfile.forEach { (profId, obj) ->
            val arr = (obj.optJSONArray("items") ?: obj.optJSONArray("conversations")).toObjectList()
            arr.forEach { item ->
                val id = item.optString("id")
                if (id.isNotBlank()) {
                    byKey[profId to id] = item
                    allList.add(profId to item)
                }
            }
        }
        byKey to allList
    }
    val convByKey = convIndex.first
    val allStorageItems = convIndex.second

    val entries = remember(state.state.projects, state.state.profiles, convByKey, allStorageItems) {
        val matched = mutableSetOf<Pair<String, String>>()
        val projectEntries = state.state.projects.map { proj ->
            val assignedProfile = proj.profile?.let { profileById[it] }
            val rows = mutableListOf<DataChatRow>()
            val seenIds = mutableSetOf<Pair<String, String>>()

            proj.chats.forEach { ch ->
                val key = ch.profile to ch.id
                seenIds.add(key)
                val storageObj = convByKey[key]
                if (storageObj != null) matched.add(key)
                val bytes = storageObj?.optLong("sizeBytes", 0L) ?: 0L
                val sizeText = storageObj?.optString("size").orEmpty().ifBlank {
                    if (bytes > 0L) formatDataBytes(bytes) else ""
                }
                val modified = storageObj?.optString("modified").orEmpty().ifBlank {
                    if (ch.updated > 0L) dateFmt.format(Date(ch.updated)) else ""
                }
                val title = ch.title.ifBlank { storageObj?.optString("title").orEmpty().ifBlank { ch.id } }
                rows.add(
                    DataChatRow(
                        profileId = ch.profile,
                        id = ch.id,
                        title = title,
                        sizeText = sizeText,
                        sizeBytes = bytes,
                        modified = modified,
                        archived = ch.archived,
                        projectName = proj.name,
                        inProjectChats = true,
                    ),
                )
            }

            // Include storage items tagged with this project name (e.g. archived Codex rollout files)
            allStorageItems.forEach { (profId, item) ->
                val id = item.optString("id")
                val itemProj = item.optString("project")
                val key = profId to id
                if (itemProj == proj.name && key !in seenIds) {
                    matched.add(key)
                    seenIds.add(key)
                    val bytes = item.optLong("sizeBytes", 0L)
                    rows.add(
                        DataChatRow(
                            profileId = profId,
                            id = id,
                            title = item.optString("title").ifBlank { id },
                            sizeText = item.optString("size").ifBlank { if (bytes > 0L) formatDataBytes(bytes) else "" },
                            sizeBytes = bytes,
                            modified = item.optString("modified"),
                            archived = item.optString("status") == "archived",
                            projectName = proj.name,
                            inProjectChats = false,
                        ),
                    )
                }
            }

            rows.sortWith(compareByDescending<DataChatRow> { it.sizeBytes }.thenBy { it.title.lowercase() })
            DataProjectEntry(
                key = "proj:${proj.name}",
                name = proj.name,
                project = proj,
                profile = assignedProfile,
                chats = rows,
                totalBytes = rows.sumOf { it.sizeBytes },
            )
        }.sortedWith(compareByDescending<DataProjectEntry> { it.totalBytes }.thenBy { it.name.lowercase() })

        val orphanRows = allStorageItems.mapNotNull { (profId, item) ->
            val id = item.optString("id")
            val key = profId to id
            if (key in matched) null
            else {
                val bytes = item.optLong("sizeBytes", 0L)
                DataChatRow(
                    profileId = profId,
                    id = id,
                    title = item.optString("title").ifBlank { id },
                    sizeText = item.optString("size").ifBlank { if (bytes > 0L) formatDataBytes(bytes) else "" },
                    sizeBytes = bytes,
                    modified = item.optString("modified"),
                    archived = item.optString("status") == "archived",
                    projectName = null,
                    inProjectChats = false,
                )
            }
        }.sortedWith(compareByDescending<DataChatRow> { it.sizeBytes }.thenBy { it.title.lowercase() })

        if (orphanRows.isNotEmpty()) {
            projectEntries + DataProjectEntry(
                key = "__other__",
                name = if (isRu) "Прочие чаты" else "Other chats",
                project = null,
                profile = null,
                chats = orphanRows,
                totalBytes = orphanRows.sumOf { it.sizeBytes },
                isOther = true,
            )
        } else {
            projectEntries
        }
    }

    val selectedEntry = selectedProjectKey?.let { key -> entries.firstOrNull { it.key == key } }

    if (selectedEntry == null) {
        // ---- PROJECTS OVERVIEW LIST ----
        val totalStorageBytes = remember(storageByProfile) {
            storageByProfile.values.sumOf { it.optLong("totalBytes", 0L) }
        }
        val totalChatsCount = remember(entries) { entries.sumOf { it.chats.size } }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (totalStorageBytes > 0L) {
                        t(1245, "size" to formatDataBytes(totalStorageBytes))
                    } else if (loading) {
                        if (isRu) "Подсчёт размера…" else "Calculating size…"
                    } else {
                        t(1245, "size" to "0 B")
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = winInk.fg,
                )
                Text(
                    text = if (isRu) {
                        "Проектов: ${state.state.projects.size} · Чатов: $totalChatsCount"
                    } else {
                        "Projects: ${state.state.projects.size} · Chats: $totalChatsCount"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = winInk.muted,
                )
            }
            UtaruActionButton(
                enabled = !loading,
                onClick = {
                    scope.launch { repo.refreshState() }
                    reload()
                },
                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                Text(if (isRu) "Обновить" else "Refresh", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (loading && storageByProfile.isEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                color = p.link,
                trackColor = p.buttons,
            )
        }

        SettingsFieldset(if (isRu) "Проекты" else "Projects") {
            if (entries.isEmpty()) {
                Text(
                    text = if (isRu) "Проектов пока нет" else "No projects yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = winInk.muted,
                )
            } else {
                entries.forEachIndexed { idx, entry ->
                    if (idx > 0) UtaruDivider(alpha = 0.5f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedProjectKey = entry.key
                                previewNote = null
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (entry.profile != null) {
                            UtaruAccountAvatar(entry.profile.avatar, entry.profile.provider, baseUrl, size = 28.dp)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(p.buttons),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Storage, null, tint = p.buttonsInk.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = winInk.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = buildList {
                                entry.profile?.label?.takeIf { it.isNotBlank() }?.let { add(it) }
                                add(if (isRu) "Чатов: ${entry.chats.size}" else "Chats: ${entry.chats.size}")
                            }.joinToString(" · ")
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = winInk.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = if (entry.totalBytes > 0L) formatDataBytes(entry.totalBytes) else "—",
                            style = UtaruMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            color = if (entry.totalBytes > 0L) winInk.fg else winInk.muted,
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = winInk.muted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    } else {
        // ---- PROJECT DETAIL VIEW ----
        val projProfile = selectedEntry.profile
        val accountStorage = projProfile?.let { storageByProfile[it.id] }
        val archivedCount = selectedEntry.chats.count { it.archived }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            UtaruActionButton(
                onClick = {
                    selectedProjectKey = null
                    previewNote = null
                },
                padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(16.dp))
                Text(if (isRu) "Все проекты" else "All projects", style = MaterialTheme.typography.labelMedium)
            }
            UtaruIconBtn(
                onClick = {
                    scope.launch { repo.refreshState() }
                    reload()
                },
                size = 34.dp,
            ) {
                Icon(Icons.Rounded.Refresh, if (isRu) "Обновить" else "Refresh", tint = winInk.fg, modifier = Modifier.size(18.dp))
            }
        }

        // Project summary card
        SettingsFieldset(selectedEntry.name) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (projProfile != null) {
                    UtaruAccountAvatar(projProfile.avatar, projProfile.provider, baseUrl, size = 30.dp)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (projProfile != null) {
                        val provTitle = if (projProfile.provider == "codex") "Codex" else "Antigravity"
                        Text(
                            text = "${projProfile.label} ($provTitle)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = winInk.fg,
                        )
                    }
                    Text(
                        text = buildList {
                            add(if (isRu) "Чатов: ${selectedEntry.chats.size}" else "Chats: ${selectedEntry.chats.size}")
                            if (archivedCount > 0) {
                                add(if (isRu) "В архиве: $archivedCount" else "Archived: $archivedCount")
                            }
                            add(t(1245, "size" to formatDataBytes(selectedEntry.totalBytes)))
                        }.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = winInk.muted,
                    )
                }
            }
            val backupSize = accountStorage?.optString("backupSize").orEmpty()
            val acctTotalSize = accountStorage?.optString("totalSize").orEmpty()
            if (projProfile != null && (acctTotalSize.isNotBlank() || backupSize.isNotBlank())) {
                UtaruDivider(alpha = 0.45f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (acctTotalSize.isNotBlank()) {
                        Text(
                            text = if (isRu) "Весь аккаунт: $acctTotalSize" else "Account total: $acctTotalSize",
                            style = MaterialTheme.typography.labelSmall,
                            color = winInk.muted,
                        )
                    }
                    if (backupSize.isNotBlank()) {
                        Text(
                            text = t(1246, "size" to backupSize),
                            style = MaterialTheme.typography.labelSmall,
                            color = winInk.muted,
                        )
                    }
                }
            }
        }

        // Per-chat breakdown
        SettingsFieldset(if (isRu) "Чаты (${selectedEntry.chats.size})" else "Chats (${selectedEntry.chats.size})") {
            if (selectedEntry.chats.isEmpty()) {
                Text(
                    text = if (isRu) "В проекте пока нет чатов" else "No chats in this project",
                    style = MaterialTheme.typography.bodySmall,
                    color = winInk.muted,
                )
            } else {
                selectedEntry.chats.forEachIndexed { idx, chat ->
                    if (idx > 0) UtaruDivider(alpha = 0.45f)
                    val chatProfile = profileById[chat.profileId]
                    val canDelete = chat.inProjectChats || chatProfile?.provider == "antigravity"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = chat.title,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = winInk.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = buildList {
                                if (chat.sizeText.isNotBlank()) add(chat.sizeText)
                                if (chat.modified.isNotBlank()) add(chat.modified)
                                if (chat.archived) add(if (isRu) "архив" else "archived")
                                if (selectedEntry.isOther && chatProfile != null) add(chatProfile.label)
                            }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = UtaruMonoStyle.copy(fontSize = 11.sp),
                                    color = winInk.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (canDelete) {
                            UtaruIconBtn(
                                onClick = { if (!busyAction) deleteChatTarget = chat },
                                size = 30.dp,
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = t(29),
                                    tint = p.error,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Antigravity storage maintenance actions (for this project's Antigravity account)
        if (projProfile != null && projProfile.provider == "antigravity") {
            SettingsFieldset("${t(1237)} · ${projProfile.label}") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UtaruActionButton(
                        enabled = !busyAction,
                        onClick = {
                            busyAction = true
                            scope.launch {
                                try {
                                    repo.runAuthed { b, tok ->
                                        repo.api.post(
                                            b,
                                            "profiles/conversations",
                                            tok,
                                            JSONObject().put("profile", projProfile.id).put("action", "compact"),
                                        )
                                    }
                                    reload()
                                } finally {
                                    busyAction = false
                                }
                            }
                        },
                    ) { Text(t(1238), style = MaterialTheme.typography.labelMedium) }
                    UtaruActionButton(
                        enabled = !busyAction,
                        onClick = {
                            busyAction = true
                            scope.launch {
                                try {
                                    repo.runAuthed { b, tok ->
                                        repo.api.post(
                                            b,
                                            "profiles/conversations",
                                            tok,
                                            JSONObject().put("profile", projProfile.id).put("action", "undo"),
                                        )
                                    }
                                    reload()
                                } finally {
                                    busyAction = false
                                }
                            }
                        },
                    ) { Text(t(1239), style = MaterialTheme.typography.labelMedium) }
                    UtaruActionButton(
                        danger = true,
                        enabled = !busyAction,
                        onClick = {
                            busyAction = true
                            scope.launch {
                                try {
                                    repo.runAuthed { b, tok ->
                                        repo.api.post(
                                            b,
                                            "profiles/conversations",
                                            tok,
                                            JSONObject().put("profile", projProfile.id).put("action", "delete-backups"),
                                        )
                                    }
                                    reload()
                                } finally {
                                    busyAction = false
                                }
                            }
                        },
                    ) { Text(t(1240), style = MaterialTheme.typography.labelMedium) }
                }

                UtaruPanelCard(backgroundColor = p.buttons, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
                    Text(t(1292), style = MaterialTheme.typography.labelMedium, color = p.buttonsInk.fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruInputField(value = olderThan, onValueChange = { olderThan = it }, placeholder = t(1294), modifier = Modifier.weight(1f))
                        UtaruInputField(value = minSize, onValueChange = { minSize = it }, placeholder = t(1295), modifier = Modifier.weight(1f))
                        UtaruInputField(value = keepRecent, onValueChange = { keepRecent = it.filter(Char::isDigit) }, placeholder = t(1296), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(
                            enabled = !busyAction && (olderThan.isNotBlank() || minSize.isNotBlank()),
                            onClick = {
                                busyAction = true
                                scope.launch {
                                    try {
                                        val body = JSONObject().put("profile", projProfile.id).put("action", "clean-preview")
                                        if (olderThan.isNotBlank()) body.put("olderThan", olderThan.trim())
                                        if (minSize.isNotBlank()) body.put("minSize", minSize.trim())
                                        keepRecent.toIntOrNull()?.let { body.put("keepRecent", it) }
                                        val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, body) }
                                        previewNote = res?.optString("output", res.optString("summary", res.toString()))
                                    } finally {
                                        busyAction = false
                                    }
                                }
                            },
                        ) { Text(t(1293), style = MaterialTheme.typography.labelMedium) }
                        UtaruActionButton(
                            danger = true,
                            enabled = !busyAction && (olderThan.isNotBlank() || minSize.isNotBlank()),
                            onClick = {
                                busyAction = true
                                scope.launch {
                                    try {
                                        val body = JSONObject().put("profile", projProfile.id).put("action", "clean")
                                        if (olderThan.isNotBlank()) body.put("olderThan", olderThan.trim())
                                        if (minSize.isNotBlank()) body.put("minSize", minSize.trim())
                                        keepRecent.toIntOrNull()?.let { body.put("keepRecent", it) }
                                        repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, body) }
                                        previewNote = null
                                        repo.refreshState()
                                        reload()
                                    } finally {
                                        busyAction = false
                                    }
                                }
                            },
                        ) { Text(t(1292), style = MaterialTheme.typography.labelMedium) }
                    }
                    if (!previewNote.isNullOrBlank()) {
                        Text(previewNote.orEmpty(), style = UtaruMonoStyle.copy(fontSize = 11.sp), color = p.buttonsInk.muted)
                    }
                }
            }
        }
    }

    deleteChatTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteChatTarget = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(29), style = MaterialTheme.typography.titleSmall) },
            text = {
                Text(
                    text = if (isRu) "Удалить чат «${target.title}»?" else "Delete chat \"${target.title}\"?",
                    style = MaterialTheme.typography.bodySmall,
                    color = winInk.muted,
                )
            },
            confirmButton = {
                UtaruActionButton(
                    danger = true,
                    onClick = {
                        val toDelete = target
                        deleteChatTarget = null
                        busyAction = true
                        scope.launch {
                            try {
                                val prof = profileById[toDelete.profileId]
                                if (toDelete.inProjectChats && toDelete.projectName != null) {
                                    repo.runAuthed { b, tok ->
                                        repo.api.post(
                                            b,
                                            "chats/delete",
                                            tok,
                                            JSONObject()
                                                .put("profile", toDelete.profileId)
                                                .put("project", toDelete.projectName)
                                                .put("id", toDelete.id)
                                                .put("confirm", true),
                                        )
                                    }
                                }
                                if (prof?.provider == "antigravity" && convByKey.containsKey(toDelete.profileId to toDelete.id)) {
                                    repo.runAuthed { b, tok ->
                                        repo.api.post(
                                            b,
                                            "profiles/conversations",
                                            tok,
                                            JSONObject()
                                                .put("profile", toDelete.profileId)
                                                .put("action", "clean")
                                                .put("ids", JSONArray().put(toDelete.id)),
                                        )
                                    }
                                }
                                repo.refreshState()
                                reload()
                            } finally {
                                busyAction = false
                            }
                        }
                    },
                ) { Text(t(29), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = {
                UtaruActionButton(onClick = { deleteChatTarget = null }) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
            },
        )
    }
}

// ==================== ABOUT TAB ====================

@Composable
private fun SettingsAboutTab(
    repo: UtaruRepository,
    onUnlockDev: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val isRu = t.code == "ru"
    var logoTapCount by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_utaru_logo),
            contentDescription = "Utaru",
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    logoTapCount += 1
                    if (logoTapCount >= 5) {
                        logoTapCount = 0
                        onUnlockDev()
                    }
                },
        )
        Text(
            text = "Utaru",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = winInk.fg,
        )
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = winInk.muted,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, p.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (isRu) "Репозиторий" else "Repository",
                style = MaterialTheme.typography.bodyMedium,
                color = winInk.muted,
            )
            Text(
                text = "GitHub",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                ),
                color = p.link,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/yrmuq/utaru-mobile".toUri()))
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
        UtaruDivider(alpha = 0.5f)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (isRu) "Лицензия" else "License",
                style = MaterialTheme.typography.bodyMedium,
                color = winInk.muted,
            )
            Text(
                text = "GNU GPLv3",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = winInk.fg,
            )
        }
    }
}

// ==================== UPDATES TAB ====================

private fun isNewerSemver(current: String, latest: String): Boolean {
    fun parts(v: String): List<Int> = v.trim().removePrefix("v").substringBefore('-').split('.').mapNotNull { it.toIntOrNull() }
    val cur = parts(current)
    val lat = parts(latest)
    if (cur.isEmpty() || lat.isEmpty()) return latest.trim() != current.trim()
    val len = maxOf(cur.size, lat.size)
    for (i in 0 until len) {
        val c = cur.getOrElse(i) { 0 }
        val l = lat.getOrElse(i) { 0 }
        if (l != c) return l > c
    }
    return false
}

@Composable
private fun SettingsUpdatesTab(state: AppUiState, repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isRu = t.code == "ru"

    var checking by remember { mutableStateOf(false) }
    var mobileChecked by remember { mutableStateOf(false) }
    var mobileLatest by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun checkAll() {
        if (checking) return
        scope.launch {
            checking = true
            try {
                repo.refreshState()
                mobileLatest = withContext(Dispatchers.IO) { repo.api.fetchLatestMobileRelease() }
                mobileChecked = true
            } finally {
                checking = false
            }
        }
    }

    LaunchedEffect(Unit) {
        checkAll()
    }

    val anyCliUpdating = state.state.releases.any { it.updating }
    LaunchedEffect(anyCliUpdating) {
        while (anyCliUpdating) {
            delay(2000)
            repo.refreshState()
        }
    }

    UtaruActionButton(
        accent = true,
        enabled = !checking,
        onClick = { checkAll() },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            text = when {
                checking && isRu -> "Проверка обновлений…"
                checking -> "Checking for updates…"
                isRu -> "Проверить обновления"
                else -> "Check for updates"
            },
            style = MaterialTheme.typography.bodySmall,
        )
    }

    // 1. CLI providers (Codex & Antigravity)
    SettingsFieldset("CLI") {
        if (state.state.releases.isEmpty()) {
            Text(
                text = if (isRu) "Нет данных о версиях CLI" else "No CLI version data",
                style = MaterialTheme.typography.bodySmall,
                color = winInk.muted,
            )
        } else {
            state.state.releases.forEachIndexed { idx, rel ->
                if (idx > 0) UtaruDivider(alpha = 0.5f)
                val provColor = providerDefaultAccent(rel.provider)
                val provName = if (rel.provider == "codex") "Codex" else "Antigravity"
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruStatusDot(color = provColor, size = 8.dp)
                        Text(
                            text = provName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = winInk.fg,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = rel.current.ifBlank { t(58) },
                            style = MaterialTheme.typography.bodySmall,
                            color = winInk.muted,
                        )
                    }

                    when {
                        rel.updating -> {
                            val pct = rel.updatePercent
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (pct != null) {
                                    LinearProgressIndicator(
                                        progress = { (pct / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                        color = provColor,
                                        trackColor = p.buttons,
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                        color = provColor,
                                        trackColor = p.buttons,
                                    )
                                }
                                Text(
                                    text = if (isRu) "Установка… ${pct ?: 0}%" else "Installing… ${pct ?: 0}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = winInk.muted,
                                )
                            }
                        }
                        rel.available && rel.latest.isNotBlank() -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (isRu) "Доступна версия ${rel.latest}" else "Version ${rel.latest} available",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.success,
                                )
                                UtaruActionButton(
                                    accent = true,
                                    enabled = !rel.busy,
                                    onClick = {
                                        scope.launch {
                                            repo.runAuthed { b, tok ->
                                                repo.api.post(b, "cli/update", tok, JSONObject().put("provider", rel.provider))
                                            }
                                            repo.refreshState()
                                        }
                                    },
                                    padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(if (isRu) "Установить" else "Install", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        else -> {
                            Text(
                                text = if (isRu) "Установлена последняя версия" else "Up to date",
                                style = MaterialTheme.typography.labelSmall,
                                color = winInk.muted,
                            )
                        }
                    }

                    if (!rel.error.isNullOrBlank()) {
                        Text(rel.error, style = MaterialTheme.typography.labelSmall, color = p.error)
                    }
                }
            }
        }
    }

    // 2. Utaru Server version
    val appRel = state.state.appRelease
    val serverVer = appRel?.current?.takeIf { it.isNotBlank() } ?: state.serverInfo?.version
    SettingsFieldset(if (isRu) "Сервер Utaru" else "Utaru Server") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UtaruStatusDot(color = p.accent, size = 8.dp)
            Text(
                text = "Utaru",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = winInk.fg,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = serverVer?.ifBlank { "—" } ?: "—",
                style = MaterialTheme.typography.bodySmall,
                color = winInk.muted,
            )
        }
        if (appRel?.available == true && appRel.latest.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isRu) "Доступна версия ${appRel.latest}" else "Version ${appRel.latest} available",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.success,
                )
                if (appRel.url.startsWith("https://")) {
                    UtaruActionButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, appRel.url.toUri())) }
                        },
                        padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(if (isRu) "Открыть" else "Open", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            Text(
                text = if (isRu) "Установлена последняя версия" else "Up to date",
                style = MaterialTheme.typography.labelSmall,
                color = winInk.muted,
            )
        }
    }

    // 3. Mobile app version
    val currentMobileVer = BuildConfig.VERSION_NAME
    SettingsFieldset(if (isRu) "Мобильное приложение" else "Mobile App") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UtaruStatusDot(color = p.link, size = 8.dp)
            Text(
                text = "Utaru Mobile",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = winInk.fg,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = currentMobileVer,
                style = MaterialTheme.typography.bodySmall,
                color = winInk.muted,
            )
        }
        val latest = mobileLatest
        when {
            !mobileChecked -> {
                Text(
                    text = if (isRu) "Проверка…" else "Checking…",
                    style = MaterialTheme.typography.labelSmall,
                    color = winInk.muted,
                )
            }
            latest == null -> {
                Text(
                    text = if (isRu) "Опубликованных релизов пока нет" else "No published releases yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = winInk.muted,
                )
            }
            isNewerSemver(currentMobileVer, latest.first) -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isRu) "Доступна версия ${latest.first}" else "Version ${latest.first} available",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.success,
                    )
                    if (latest.second.startsWith("https://")) {
                        UtaruActionButton(
                            accent = true,
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, latest.second.toUri())) }
                            },
                            padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(if (isRu) "Скачать" else "Download", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            else -> {
                Text(
                    text = if (isRu) "Установлена последняя версия (${latest.first})" else "Up to date (${latest.first})",
                    style = MaterialTheme.typography.labelSmall,
                    color = winInk.muted,
                )
            }
        }
    }
}

// ==================== DEV METRICS TAB ====================

@Composable
private fun SettingsDevTab(state: AppUiState, repo: UtaruRepository) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val isRu = repo.i18n.code == "ru"
    val metrics = state.devMetrics
    val modifiedCount = metrics.modifiedCount() + (if (!state.showAccountSideAccent) 1 else 0)

    // Action bar: Export to clipboard + Reset
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        UtaruActionButton(
            accent = true,
            onClick = {
                copyTextToClipboard(
                    context = context,
                    label = "utaru-dev-metrics",
                    text = metrics.toExportJson(),
                    copiedToast = if (isRu) "Dev-значения скопированы в буфер" else "Dev values copied to clipboard",
                )
            },
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp))
            Text(if (isRu) "Экспорт в буфер" else "Export to clipboard", style = MaterialTheme.typography.bodySmall)
        }
        UtaruActionButton(
            danger = true,
            enabled = modifiedCount > 0,
            onClick = {
                repo.resetDevMetrics()
                repo.setNotice(if (isRu) "Dev-значения сброшены" else "Dev values reset")
            },
        ) {
            Text(if (isRu) "Сброс ($modifiedCount)" else "Reset ($modifiedCount)", style = MaterialTheme.typography.bodySmall)
        }
    }

    val accentChanged = !state.showAccountSideAccent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (accentChanged) p.selected else Color.Transparent)
            .border(
                width = if (accentChanged) 1.5.dp else 1.dp,
                color = if (accentChanged) p.link else p.border.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp),
            )
            .clickable { repo.setShowAccountSideAccent(!state.showAccountSideAccent) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (isRu) "Цветная подсветка аккаунтов по бокам" else "Account side accent bars",
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (accentChanged) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (accentChanged) p.selectedInk.fg else winInk.fg,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = state.showAccountSideAccent,
            onCheckedChange = { repo.setShowAccountSideAccent(it) },
        )
    }

    val grouped = remember {
        DevMetrics.Definitions.groupBy { it.groupRu to it.groupEn }
    }

    grouped.forEach { (groupNames, defs) ->
        UtaruDivider()
        Text(
            text = if (isRu) groupNames.first else groupNames.second,
            style = MaterialTheme.typography.titleSmall,
            color = p.link,
        )
        defs.forEach { def ->
            val current = def.get(metrics)
            val changed = current != def.defaultValue
            var textDraft by remember(def.key, current) { mutableStateOf(current.toString()) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (changed) p.selected else Color.Transparent)
                    .border(
                        width = if (changed) 1.5.dp else 1.dp,
                        color = if (changed) p.link else p.border.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRu) def.labelRu else def.labelEn,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (changed) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (changed) p.selectedInk.fg else winInk.fg,
                    )
                    Text(
                        text = if (changed) {
                            if (isRu) "${def.unit} · по умолч. ${def.defaultValue}" else "${def.unit} · default ${def.defaultValue}"
                        } else {
                            def.unit
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (changed) p.selectedInk.muted else winInk.muted,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    UtaruActionButton(
                        enabled = current > def.minValue,
                        onClick = { repo.updateDevMetric(def.key, current - 1) },
                        padding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    ) { Text("−", style = MaterialTheme.typography.bodyMedium) }

                    Box(
                        modifier = Modifier
                            .width(54.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(p.input)
                            .border(1.dp, if (changed) p.link else p.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicTextField(
                            value = textDraft,
                            onValueChange = { raw ->
                                val digits = raw.filter(Char::isDigit).take(3)
                                textDraft = digits
                                val parsed = digits.toIntOrNull()
                                if (parsed != null && parsed in def.minValue..def.maxValue) {
                                    repo.updateDevMetric(def.key, parsed)
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = p.inputInk.fg,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            cursorBrush = SolidColor(p.link),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    UtaruActionButton(
                        enabled = current < def.maxValue,
                        onClick = { repo.updateDevMetric(def.key, current + 1) },
                        padding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    ) { Text("+", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

// ==================== SHARED WEB-MATCHED SETTINGS LAYOUT PRIMITIVES ====================

@Composable
internal fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    control: @Composable () -> Unit,
) {
    val winInk = LocalUtaruColors.current.windowInk
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = winInk.fg,
            modifier = Modifier.weight(1f),
        )
        Box(modifier = Modifier.weight(1f)) {
            control()
        }
    }
}

@Composable
internal fun SettingsCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = winInk.fg,
            modifier = Modifier.weight(1f),
        )
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = p.accent,
                checkmarkColor = p.accentInk.fg,
                uncheckedColor = p.border,
            ),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
internal fun SettingsDropdown(
    selectedLabel: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    val p = LocalUtaruColors.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(5.dp))
                .background(p.menu)
                .border(1.dp, p.border, RoundedCornerShape(5.dp))
                .clickable { expanded = true }
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = selectedLabel,
                style = MaterialTheme.typography.bodySmall,
                color = p.menuInk.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("▾", fontSize = 11.sp, color = p.menuInk.muted, modifier = Modifier.padding(start = 6.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(p.submenu).widthIn(min = 170.dp),
        ) {
            options.forEach { (id, label) ->
                val active = id == selectedId
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (active) p.selectedInk.fg else p.submenuInk.fg,
                        )
                    },
                    modifier = if (active) Modifier.background(p.selected) else Modifier,
                    onClick = {
                        expanded = false
                        onSelect(id)
                    },
                )
            }
        }
    }
}

@Composable
internal fun SettingsFieldset(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .border(1.dp, p.border, RoundedCornerShape(7.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = winInk.fg,
        )
        content()
    }
}

// ==================== MAIN TAB ====================

@Composable
private fun SettingsMainTab(
    state: AppUiState,
    repo: UtaruRepository,
    onSyncBgService: () -> Unit,
    onOpenThemeEditor: () -> Unit,
    onOpenDemo: () -> Unit,
    onOpenRecovery: () -> Unit,
    onAddServer: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var voiceEngine by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.engine) }
    var voiceUrl by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.url) }
    var voiceModel by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.model.ifBlank { "whisper-1" }) }
    var voiceLang by remember(state.voiceConfig) { mutableStateOf(state.voiceConfig.language) }
    var voiceKey by remember { mutableStateOf("") }
    var bgNotif by remember { mutableStateOf(repo.store.bgNotifications) }
    var showPermissionsDialog by remember { mutableStateOf(false) }
    var themeMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repo.refreshAppearance(refresh = false)
        repo.refreshVoiceConfig()
    }

    // 1. Bot layout (t(1104): Horizontal t(1105) / Vertical t(1106))
    val botLayoutOptions = listOf("horizontal" to t(1105), "vertical" to t(1106))
    SettingsRow(t(1104)) {
        SettingsDropdown(
            selectedLabel = botLayoutOptions.firstOrNull { it.first == state.botLayout }?.second ?: t(1105),
            options = botLayoutOptions,
            selectedId = state.botLayout,
            onSelect = { repo.updateBotLayout(it) },
        )
    }

    // 3. Chat detail (t(369): Full / Compact / Minimal)
    val densityOptions = listOf("full" to t(370), "compact" to t(371), "minimal" to t(372))
    SettingsRow(t(369)) {
        SettingsDropdown(
            selectedLabel = densityOptions.firstOrNull { it.first == state.density }?.second ?: t(371),
            options = densityOptions,
            selectedId = state.density,
            onSelect = { repo.updateDensity(it) },
        )
    }

    // 4. Font (t(55))
    val fonts = (listOf("JetBrains Mono", "Fira Code", "System") + state.appearance.fonts).distinct()
    SettingsRow(t(55)) {
        SettingsDropdown(
            selectedLabel = state.chatFont.ifBlank { "JetBrains Mono" },
            options = fonts.map { it to it },
            selectedId = fonts.firstOrNull { it.equals(state.chatFont, ignoreCase = true) } ?: state.chatFont,
            onSelect = { repo.updateChatFont(it) },
        )
    }

    // 5. Font size (t(56))
    SettingsRow(t(56)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            UtaruActionButton(
                onClick = { repo.updateChatFontSize(state.chatFontSize - 1) },
                padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
            ) { Text("−", style = MaterialTheme.typography.bodySmall) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(p.input)
                    .border(1.dp, p.border, RoundedCornerShape(5.dp))
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("${state.chatFontSize}", style = MaterialTheme.typography.bodySmall, color = p.inputInk.fg)
            }
            UtaruActionButton(
                onClick = { repo.updateChatFontSize(state.chatFontSize + 1) },
                padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
            ) { Text("+", style = MaterialTheme.typography.bodySmall) }
        }
    }

    // 6. Theme (t(3)): built-in + custom server INI themes + device sync + Material You (Android 12+)
    val isRu = t.code == "ru"
    val isSystemTheme = state.syncDeviceTheme || state.theme.equals("auto", ignoreCase = true)
    SettingsCheckboxRow(
        label = if (isRu) "Синхронизировать тему с устройством" else "Sync theme with device",
        checked = isSystemTheme,
        onCheckedChange = { repo.updateSyncDeviceTheme(it) },
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        SettingsCheckboxRow(
            label = if (isRu) "Material Design (динамическая палитра)" else "Material Design (dynamic palette)",
            checked = state.materialYou,
            onCheckedChange = { repo.updateMaterialYou(it) },
        )
    }

    val builtInThemes = listOf("auto" to t(4), "dark" to t(5), "light" to t(6), "silver" to t(305))
    val customThemes = state.appearance.themes
    val currentThemeLabel = if (isSystemTheme) {
        t(4)
    } else {
        builtInThemes.firstOrNull { it.first == state.theme }?.second
            ?: customThemes.firstOrNull { it.id == state.theme }?.name
            ?: state.theme
    }
    SettingsRow(t(3)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(p.menu)
                    .border(1.dp, p.border, RoundedCornerShape(5.dp))
                    .clickable { themeMenuOpen = true }
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = currentThemeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.menuInk.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("▾", fontSize = 11.sp, color = p.menuInk.muted, modifier = Modifier.padding(start = 6.dp))
            }
            DropdownMenu(
                expanded = themeMenuOpen,
                onDismissRequest = { themeMenuOpen = false },
                modifier = Modifier.background(p.submenu).widthIn(min = 190.dp),
            ) {
                builtInThemes.forEach { (id, label) ->
                    val active = if (id == "auto") isSystemTheme else (!isSystemTheme && state.theme == id)
                    DropdownMenuItem(
                        text = {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (active) p.selectedInk.fg else p.submenuInk.fg,
                            )
                        },
                        modifier = if (active) Modifier.background(p.selected) else Modifier,
                        onClick = { themeMenuOpen = false; repo.updateTheme(id) },
                    )
                }
                if (customThemes.isNotEmpty()) {
                    UtaruDivider()
                    customThemes.forEach { th ->
                        val active = state.theme == th.id
                        DropdownMenuItem(
                            enabled = !th.legacy,
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        th.name,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = if (th.legacy) p.submenuInk.muted else if (active) p.selectedInk.fg else p.submenuInk.fg,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (th.legacy) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .border(1.dp, p.error, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text("!", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.error)
                                        }
                                    }
                                }
                            },
                            modifier = if (active) Modifier.background(p.selected) else Modifier,
                            onClick = { themeMenuOpen = false; repo.updateTheme(th.id) },
                        )
                    }
                }
            }
        }
    }

    // 7. Language (t(7))
    val langOptions = listOf("auto" to t(4), "en" to t(392), "ru" to t(393))
    SettingsRow(t(7)) {
        SettingsDropdown(
            selectedLabel = langOptions.firstOrNull { it.first == state.language }?.second ?: t(4),
            options = langOptions,
            selectedId = state.language,
            onSelect = { repo.updateLanguage(it) },
        )
    }

    // 8. Voice engine section (.settings-section)
    UtaruDivider()
    val voiceOptions = listOf("browser" to t(1259), "custom" to t(1260))
    SettingsRow(t(1258)) {
        SettingsDropdown(
            selectedLabel = voiceOptions.firstOrNull { it.first == voiceEngine }?.second ?: t(1259),
            options = voiceOptions,
            selectedId = voiceEngine,
            onSelect = { next ->
                voiceEngine = next
                if (next == "browser") {
                    scope.launch {
                        val saved = repo.runAuthed { b, tok ->
                            repo.api.post(b, "voice/config", tok, JSONObject().put("engine", "browser"))
                        }
                        if (saved != null) {
                            repo.refreshVoiceConfig()
                            repo.setNotice(t(1371))
                        }
                    }
                }
            },
        )
    }
    if (voiceEngine == "custom") {
        SettingsRow(t(1261)) {
            UtaruInputField(value = voiceUrl, onValueChange = { voiceUrl = it }, placeholder = "https://…/v1/audio/transcriptions")
        }
        SettingsRow(t(1262)) {
            UtaruInputField(value = voiceModel, onValueChange = { voiceModel = it }, placeholder = "whisper-1")
        }
        SettingsRow(t(1263)) {
            UtaruInputField(value = voiceLang, onValueChange = { voiceLang = it }, placeholder = "ru / en")
        }
        SettingsRow(t(1264)) {
            UtaruInputField(
                value = voiceKey,
                onValueChange = { voiceKey = it },
                placeholder = if (state.voiceConfig.hasApiKey) t(601) else "",
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            UtaruActionButton(accent = true, onClick = {
                val body = JSONObject()
                    .put("engine", "custom")
                    .put("url", voiceUrl.trim())
                    .put("model", voiceModel.trim())
                    .put("language", voiceLang.trim())
                if (voiceKey.isNotBlank()) body.put("apiKey", voiceKey.trim())
                scope.launch {
                    val saved = repo.runAuthed { b, tok -> repo.api.post(b, "voice/config", tok, body) }
                    if (saved != null) {
                        voiceKey = ""
                        repo.refreshVoiceConfig()
                        repo.setNotice(t(1371))
                    }
                }
            }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
        }
    }

    // 9. Footer actions grid (.settings-footer-actions)
    UtaruDivider()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UtaruActionButton(onClick = onOpenThemeEditor, modifier = Modifier.weight(1f)) {
            Text(t(435), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        UtaruActionButton(onClick = onOpenDemo, modifier = Modifier.weight(1f)) {
            Text(t(432), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UtaruActionButton(onClick = { showPermissionsDialog = true }, modifier = Modifier.weight(1f)) {
            Text(t(694), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        UtaruActionButton(onClick = onOpenRecovery, modifier = Modifier.weight(1f)) {
            Text(t(701), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    // 10. Mobile & Servers section (#android-settings-actions)
    UtaruDivider()
    SettingsCheckboxRow(t(2005), state.biometricLock) { repo.updateBiometricLock(it) }
    SettingsCheckboxRow(t(2022), bgNotif) {
        bgNotif = it
        repo.store.bgNotifications = it
        onSyncBgService()
    }
    Text(t(2012), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
    state.servers.forEach { srv ->
        val cur = srv.id == state.activeServer?.id
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (cur) p.selected else p.buttons)
                .border(1.dp, p.border, RoundedCornerShape(6.dp))
                .clickable { repo.selectServer(srv.id) }
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    srv.label,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (cur) p.selectedInk.fg else p.buttonsInk.fg,
                )
                Text(
                    srv.baseUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cur) p.selectedInk.muted else p.buttonsInk.muted,
                )
            }
            if (state.servers.size > 1) {
                UtaruIconBtn(onClick = { repo.removeServer(srv.id) }, size = 24.dp) {
                    Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UtaruActionButton(onClick = onAddServer, modifier = Modifier.weight(1f)) {
            Text(t(2013), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        UtaruActionButton(onClick = { scope.launch { repo.rotateToken() } }, modifier = Modifier.weight(1f)) {
            Text(t(2015), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    // Separate #permissions-dialog modal (just like web!)
    if (showPermissionsDialog) {
        PermissionsResetDialog(repo = repo, onDismiss = { showPermissionsDialog = false })
    }
}

@Composable
private fun PermissionsResetDialog(repo: UtaruRepository, onDismiss: () -> Unit) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()
    var permProjects by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        permProjects = repo.runAuthed { b, tok -> repo.api.get(b, "projects/permissions", tok) }?.optJSONArray("projects").toObjectList()
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(t(695), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (loading) {
                    Text(t(1007), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                } else if (permProjects.isEmpty()) {
                    Text(t(696), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                } else {
                    permProjects.forEach { pp ->
                        val proj = pp.optString("project")
                        val cnt = pp.optInt("count", 0)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, p.border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                if (cnt > 0) "$proj ($cnt)" else proj,
                                style = MaterialTheme.typography.bodySmall,
                                color = winInk.fg,
                                modifier = Modifier.weight(1f),
                            )
                            UtaruIconBtn(
                                onClick = {
                                    scope.launch {
                                        val r = repo.runAuthed { b, tok ->
                                            repo.api.post(b, "projects/permissions/reset", tok, JSONObject().put("project", proj))
                                        }
                                        permProjects = r?.optJSONArray("projects").toObjectList()
                                    }
                                },
                                size = 28.dp,
                            ) {
                                Icon(Icons.Rounded.Refresh, t(410), tint = winInk.fg, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { UtaruActionButton(onClick = onDismiss) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
    )
}

// ==================== SECURITY TAB ====================

@Composable
private fun SettingsSecurityTab(
    state: AppUiState,
    repo: UtaruRepository,
    onOpenSecurityJournal: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var authStatus by remember { mutableStateOf<AuthStatus?>(null) }
    var sessions by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var devices by remember { mutableStateOf<List<JSONObject>>(emptyList()) }

    // Credential edit modal (#security-edit: null | "login" | "password")
    var credEditMode by remember { mutableStateOf<String?>(null) }
    var showTotpDialog by remember { mutableStateOf(false) }

    // Project protection policy (security/settings)
    var retention by remember { mutableStateOf("30") }
    var autoStop by remember { mutableStateOf(false) }
    var attempts by remember { mutableStateOf("5") }
    var minutes by remember { mutableStateOf("10") }

    fun reload() {
        scope.launch {
            val st = repo.runAuthed { b, tok -> JsonParsers.parseAuthStatus(repo.api.get(b, "auth/status", tok)) }
            if (st != null) authStatus = st
            val sd = repo.runAuthed { b, tok -> repo.api.get(b, "auth/sessions", tok) }
            sessions = sd?.optJSONArray("sessions").toObjectList()
            devices = sd?.optJSONArray("devices").toObjectList()

            val pol = repo.runAuthed { b, tok -> repo.api.post(b, "security/settings", tok, JSONObject()) }
            if (pol != null) {
                retention = pol.optInt("retention", 30).toString()
                autoStop = pol.optBoolean("stop")
                attempts = pol.optInt("attempts", 5).toString()
                minutes = pol.optInt("minutes", 10).toString()
            }
        }
    }
    LaunchedEffect(Unit) { reload() }

    // 1. Account header + Sign out + Change login / Change password buttons (like web)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = authStatus?.username?.ifBlank { "—" } ?: "—",
            style = MaterialTheme.typography.titleSmall,
            color = winInk.fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        UtaruActionButton(onClick = { repo.logout(remoteRevoke = true) }) {
            Text(t(617), style = MaterialTheme.typography.bodySmall)
        }
        UtaruActionButton(
            danger = true,
            onClick = {
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.logoutAll(b, tok) }
                    repo.logout(remoteRevoke = false)
                }
            },
        ) { Text(t(618), style = MaterialTheme.typography.bodySmall) }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UtaruActionButton(onClick = { credEditMode = "login" }, modifier = Modifier.weight(1f)) {
            Text(t(730), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        UtaruActionButton(onClick = { credEditMode = "password" }, modifier = Modifier.weight(1f)) {
            Text(t(731), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    // 2. Project Protection (.policy-settings — matches web exactly; `notify` is in Notifications tab!)
    UtaruDivider()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(t(1123), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
        UtaruActionButton(onClick = onOpenSecurityJournal, padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
            Text(t(1113), style = MaterialTheme.typography.labelSmall)
        }
    }
    SettingsRow(t(1124)) {
        UtaruInputField(value = retention, onValueChange = { retention = it.filter(Char::isDigit) })
    }
    SettingsCheckboxRow(t(1125), autoStop) { autoStop = it }
    SettingsRow(t(1126)) {
        UtaruInputField(value = attempts, onValueChange = { attempts = it.filter(Char::isDigit) })
    }
    SettingsRow(t(1127)) {
        UtaruInputField(value = minutes, onValueChange = { minutes = it.filter(Char::isDigit) })
    }
    Text(t(1153), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        UtaruActionButton(accent = true, onClick = {
            val body = JSONObject()
                .put("retention", (retention.toIntOrNull() ?: 30).coerceIn(1, 3650))
                .put("stop", autoStop)
                .put("attempts", (attempts.toIntOrNull() ?: 5).coerceIn(1, 100))
                .put("minutes", (minutes.toIntOrNull() ?: 10).coerceIn(1, 1440))
            scope.launch {
                val res = repo.runAuthed { b, tok -> repo.api.post(b, "security/settings", tok, body) }
                if (res != null) repo.setNotice(t(1371))
            }
        }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
    }

    // 3. 2FA one-time codes (compact summary + modal button like web #security-totp-dialog)
    UtaruDivider()
    val totpEnabled = authStatus?.totpEnabled == true
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(t(628), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
        Text(
            text = if (totpEnabled) t(629) else t(630),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (totpEnabled) p.success else winInk.muted,
        )
    }
    if (totpEnabled) {
        Text(t(638, "count" to (authStatus?.recoveryRemaining ?: 0)), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
    }
    UtaruActionButton(onClick = { showTotpDialog = true }) {
        Text(if (totpEnabled) t(628) else t(631), style = MaterialTheme.typography.bodySmall)
    }

    // 4. Active browser sessions
    UtaruDivider()
    Text(t(639), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
    sessions.forEach { s ->
        val sid = s.optString("id")
        val isCur = s.optBoolean("current")
        val seen = s.optLong("lastSeenAt").takeIf { it > 0L }?.let { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(it)) }.orEmpty()
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(s.optString("ip", sid), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                Text(listOfNotNull(if (isCur) t(641) else null, seen.takeIf { it.isNotBlank() }).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            }
            if (!isCur) {
                UtaruActionButton(danger = true, onClick = {
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "auth/sessions/revoke", tok, JSONObject().put("id", sid)) }; reload() }
                }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(642), style = MaterialTheme.typography.labelSmall) }
            }
        }
    }

    // 5. Connected mobile devices
    UtaruDivider()
    Text(t(640), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
    if (devices.isEmpty()) Text(t(643), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
    devices.forEach { d ->
        val did = d.optString("id")
        val isCur = did == state.activeServer?.deviceId
        val hasFcm = d.optBoolean("hasFcm") || !d.optString("fcmToken").isNullOrBlank()
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(d.optString("name", did), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                Text(listOfNotNull(d.optString("platform"), if (isCur) t(641) else null, if (hasFcm) "FCM" else null).joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            }
            UtaruActionButton(danger = true, onClick = {
                scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "auth/devices/revoke", tok, JSONObject().put("id", did)) }; reload() }
            }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(642), style = MaterialTheme.typography.labelSmall) }
        }
    }

    // #security-edit modal (Change login / Change password)
    credEditMode?.let { mode ->
        SecurityCredentialsDialog(
            isPassword = mode == "password",
            repo = repo,
            onDismiss = { credEditMode = null },
            onSaved = { credEditMode = null; reload() },
        )
    }

    // #security-totp-dialog modal
    if (showTotpDialog) {
        SecurityTotpDialog(
            totpEnabled = totpEnabled,
            repo = repo,
            onDismiss = { showTotpDialog = false },
            onChanged = { reload() },
        )
    }
}

@Composable
private fun SecurityCredentialsDialog(
    isPassword: Boolean,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var curPass by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    val mismatch = first.isNotEmpty() && repeat.isNotEmpty() && first != repeat
    val valid = curPass.isNotBlank() && first.isNotBlank() && first == repeat && (!isPassword || first.length >= 8)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(if (isPassword) t(731) else t(730), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t(625), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(
                    value = curPass,
                    onValueChange = { curPass = it },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        UtaruIconBtn(onClick = { showPass = !showPass }, size = 22.dp) {
                            Icon(if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (showPass) t(738) else t(737), tint = p.inputInk.muted, modifier = Modifier.size(14.dp))
                        }
                    },
                )
                Text(if (isPassword) t(735) else t(732), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(
                    value = first,
                    onValueChange = { first = it },
                    visualTransformation = if (isPassword && !showPass) PasswordVisualTransformation() else VisualTransformation.None,
                )
                Text(if (isPassword) t(736) else t(733), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(
                    value = repeat,
                    onValueChange = { repeat = it },
                    visualTransformation = if (isPassword && !showPass) PasswordVisualTransformation() else VisualTransformation.None,
                )
                if (mismatch) {
                    Text(if (isPassword) t(622) else t(734), style = MaterialTheme.typography.labelSmall, color = p.error)
                }
            }
        },
        confirmButton = {
            UtaruActionButton(enabled = valid, accent = true, onClick = {
                val body = JSONObject().put("currentPassword", curPass)
                if (isPassword) body.put("newPassword", first) else body.put("username", first.trim())
                scope.launch {
                    val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/password", tok, body) }
                    if (r != null) {
                        repo.setNotice(t(1371))
                        onSaved()
                    }
                }
            }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
        },
        dismissButton = { UtaruActionButton(onClick = onDismiss) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
    )
}

@Composable
private fun SecurityTotpDialog(
    totpEnabled: Boolean,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
    onChanged: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var curPass by remember { mutableStateOf("") }
    var totpQrSvg by remember { mutableStateOf<String?>(null) }
    var totpSecret by remember { mutableStateOf<String?>(null) }
    var totpCode by remember { mutableStateOf("") }
    var recoveryCodes by remember { mutableStateOf<List<String>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(t(628), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(t(625), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(value = curPass, onValueChange = { curPass = it }, visualTransformation = PasswordVisualTransformation())

                if (totpEnabled) {
                    UtaruInputField(value = totpCode, onValueChange = { totpCode = it }, placeholder = t(623))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(enabled = curPass.isNotBlank(), onClick = {
                            scope.launch {
                                val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/recovery", tok, JSONObject().put("currentPassword", curPass)) }
                                recoveryCodes = r?.optJSONArray("recoveryCodes").toStringList()
                                onChanged()
                            }
                        }) { Text(t(637), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(enabled = curPass.isNotBlank() && totpCode.isNotBlank(), danger = true, onClick = {
                            scope.launch {
                                val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/disable", tok, JSONObject().put("currentPassword", curPass).put("code", totpCode.trim())) }
                                if (r != null) { totpCode = ""; onChanged(); onDismiss() }
                            }
                        }) { Text(t(632), style = MaterialTheme.typography.labelSmall) }
                    }
                } else {
                    if (totpQrSvg == null) {
                        UtaruActionButton(enabled = curPass.isNotBlank(), accent = true, onClick = {
                            scope.launch {
                                val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/begin", tok, JSONObject().put("currentPassword", curPass)) }
                                if (r != null) { totpQrSvg = r.optString("qrSvg"); totpSecret = r.optString("secret") }
                            }
                        }) { Text(t(631), style = MaterialTheme.typography.bodySmall) }
                    } else {
                        Text(t(633), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            QrCodeView(qrSvg = totpQrSvg.orEmpty(), size = 170.dp)
                        }
                        if (!totpSecret.isNullOrBlank()) {
                            Text(totpSecret.orEmpty(), style = UtaruMonoStyle, color = winInk.fg)
                        }
                        UtaruInputField(value = totpCode, onValueChange = { totpCode = it }, placeholder = t(634))
                        UtaruActionButton(enabled = totpCode.isNotBlank(), accent = true, onClick = {
                            scope.launch {
                                val r = repo.runAuthed { b, tok -> repo.api.post(b, "auth/totp/enable", tok, JSONObject().put("code", totpCode.trim())) }
                                if (r != null) {
                                    recoveryCodes = r.optJSONArray("recoveryCodes").toStringList()
                                    totpQrSvg = null; totpSecret = null; totpCode = ""
                                    onChanged()
                                }
                            }
                        }) { Text(t(635), style = MaterialTheme.typography.bodySmall) }
                    }
                }

                if (recoveryCodes.isNotEmpty()) {
                    Text(t(636), style = MaterialTheme.typography.labelSmall, color = p.warning)
                    Text(
                        recoveryCodes.joinToString("\n"),
                        style = UtaruMonoStyle,
                        color = winInk.fg,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.code).padding(8.dp),
                    )
                }
            }
        },
        confirmButton = { UtaruActionButton(onClick = onDismiss) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
    )
}

// ==================== NOTIFICATIONS TAB ====================

@Composable
private fun SettingsNotificationsTab(repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var current by remember { mutableStateOf(AppNotificationSettings()) }
    var policyNotify by remember { mutableStateOf(true) }
    var enabled by remember { mutableStateOf(false) }
    var onlyAway by remember { mutableStateOf(false) }
    var channel by remember { mutableStateOf("direct") }
    var detail by remember { mutableStateOf("short") }
    var lang by remember { mutableStateOf("ru") }
    var weeklyReset by remember { mutableStateOf(false) }
    var fiveReset by remember { mutableStateOf(false) }
    var weeklyMin by remember { mutableStateOf("0") }
    val proxyAlerts = remember { mutableStateMapOf<String, Boolean>() }

    // ntfy fields (never pre-filled with redacted secrets; blank = keep existing!)
    var ntfyUrl by remember { mutableStateOf("") }
    var ntfyTopic by remember { mutableStateOf("") }
    var ntfyAuth by remember { mutableStateOf("none") }
    var ntfyToken by remember { mutableStateOf("") }
    var ntfyUser by remember { mutableStateOf("") }
    var ntfyPass by remember { mutableStateOf("") }

    fun applyLoaded(n: AppNotificationSettings) {
        current = n
        enabled = n.enabled; onlyAway = n.onlyWhenAway; channel = n.channel; detail = n.detailLevel; lang = n.language
        weeklyReset = n.weeklyReset; fiveReset = n.fiveHourReset; weeklyMin = n.weeklyMinimum.toString()
        proxyAlerts.clear(); proxyAlerts.putAll(n.proxy)
        ntfyUrl = n.ntfyUrl.ifBlank { "https://ntfy.sh" }
        ntfyTopic = n.ntfyTopic
        // Server uses "none" | "bearer" | "basic"
        ntfyAuth = if (n.ntfyAuthKind == "token") "bearer" else n.ntfyAuthKind.ifBlank { "none" }
        ntfyUser = n.ntfyUsername
        ntfyToken = ""; ntfyPass = ""
    }

    LaunchedEffect(Unit) {
        repo.runAuthed { b, tok -> repo.api.notifications(b, tok) }?.let(::applyLoaded)
        repo.runAuthed { b, tok -> repo.api.post(b, "security/settings", tok, JSONObject()) }?.let { pol ->
            policyNotify = pol.optBoolean("notify", true)
        }
    }

    // 1. Project security notifications (top of Notifications tab, matching web!)
    SettingsCheckboxRow(t(1128), policyNotify) { next ->
        policyNotify = next
        scope.launch {
            repo.runAuthed { b, tok -> repo.api.post(b, "security/settings", tok, JSONObject().put("notify", next)) }
        }
    }
    Text(t(1156), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
    UtaruDivider()

    // 2. Global mobile notifications toggles
    SettingsCheckboxRow(t(644), enabled) { enabled = it }
    SettingsCheckboxRow(t(645), onlyAway) { onlyAway = it }

    // 3. Proxy alerts fieldset (translated labels!)
    SettingsFieldset(t(1000)) {
        listOf(
            "lost" to t(1080),
            "restored" to t(1081),
            "switched" to t(1082),
            "subscription" to t(1083),
            "update" to t(1084),
        ).forEach { (key, label) ->
            SettingsCheckboxRow(label, proxyAlerts[key] == true) { proxyAlerts[key] = it }
        }
    }

    // 4. Quota limits fieldset
    SettingsFieldset(t(753)) {
        SettingsCheckboxRow(t(754), weeklyReset) { weeklyReset = it }
        SettingsCheckboxRow(t(755), fiveReset) { fiveReset = it }
        SettingsRow(t(756)) {
            UtaruInputField(value = weeklyMin, onValueChange = { weeklyMin = it.filter(Char::isDigit) })
        }
    }

    // 5. Channel, Detail level, Language dropdowns (.settings-row)
    val channelOptions = listOf("direct" to t(647), "firebase" to t(648), "ntfy" to t(649))
    SettingsRow(t(646)) {
        SettingsDropdown(
            selectedLabel = channelOptions.firstOrNull { it.first == channel }?.second ?: t(647),
            options = channelOptions,
            selectedId = channel,
            onSelect = { channel = it },
        )
    }

    val detailOptions = listOf("short" to t(671), "full" to t(672))
    SettingsRow(t(670)) {
        SettingsDropdown(
            selectedLabel = detailOptions.firstOrNull { it.first == detail }?.second ?: t(671),
            options = detailOptions,
            selectedId = detail,
            onSelect = { detail = it },
        )
    }

    val langOptions = listOf("ru" to t(393), "en" to t(392))
    SettingsRow(t(673)) {
        SettingsDropdown(
            selectedLabel = langOptions.firstOrNull { it.first == lang }?.second ?: t(393),
            options = langOptions,
            selectedId = lang,
            onSelect = { lang = it },
        )
    }

    // 6. Firebase status section (configured on server via FCM_CONFIG_FILE)
    if (channel == "firebase") {
        UtaruDivider()
        Text(t(1400), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
        if (current.firebaseConfigured) {
            Text(
                t(1401, "email" to current.firebaseServiceAccountEmail),
                style = UtaruMonoStyle.copy(fontSize = 11.sp),
                color = p.success,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(t(1402), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
        }
    }

    // 7. ntfy config section (exact authKind: none | bearer | basic)
    if (channel == "ntfy") {
        UtaruDivider()
        SettingsRow(t(682)) { UtaruInputField(value = ntfyUrl, onValueChange = { ntfyUrl = it }, placeholder = "https://ntfy.sh") }
        SettingsRow(t(683)) { UtaruInputField(value = ntfyTopic, onValueChange = { ntfyTopic = it }, placeholder = "utaru-alerts") }
        val authOptions = listOf("none" to t(685), "bearer" to t(686), "basic" to t(687))
        SettingsRow(t(684)) {
            SettingsDropdown(
                selectedLabel = authOptions.firstOrNull { it.first == ntfyAuth }?.second ?: t(685),
                options = authOptions,
                selectedId = ntfyAuth,
                onSelect = { ntfyAuth = it },
            )
        }
        if (ntfyAuth == "bearer") {
            SettingsRow(t(686)) {
                UtaruInputField(
                    value = ntfyToken,
                    onValueChange = { ntfyToken = it },
                    placeholder = if (current.ntfyHasToken) t(601) else "",
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        }
        if (ntfyAuth == "basic") {
            SettingsRow(t(581)) { UtaruInputField(value = ntfyUser, onValueChange = { ntfyUser = it }) }
            SettingsRow(t(583)) {
                UtaruInputField(
                    value = ntfyPass,
                    onValueChange = { ntfyPass = it },
                    placeholder = if (current.ntfyHasPassword) t(601) else "",
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        }
    }

    // 8. Footer actions: Test + Save
    UtaruDivider()
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UtaruActionButton(
            onClick = {
                scope.launch {
                    val r = repo.runAuthed { b, tok -> repo.api.post(b, "notifications/test", tok, JSONObject().put("language", lang)) }
                    if (r != null) repo.setNotice(t(353))
                }
            },
            modifier = Modifier.weight(1f),
        ) { Text(t(688), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }

        UtaruActionButton(
            accent = true,
            onClick = {
                val proxyObj = JSONObject()
                proxyAlerts.forEach { (k, v) -> proxyObj.put(k, v) }
                val body = JSONObject()
                    .put("enabled", enabled)
                    .put("onlyWhenAway", onlyAway)
                    .put("channel", channel)
                    .put("detailLevel", detail)
                    .put("language", lang)
                    .put("weeklyReset", weeklyReset)
                    .put("fiveHourReset", fiveReset)
                    .put("weeklyMinimum", (weeklyMin.toIntOrNull() ?: 0).coerceIn(0, 100))
                    .put("proxy", proxyObj)
                if (channel == "ntfy") {
                    val nf = JSONObject().put("url", ntfyUrl.trim()).put("topic", ntfyTopic.trim()).put("authKind", ntfyAuth)
                    if (ntfyToken.isNotBlank()) nf.put("token", ntfyToken.trim())
                    if (ntfyUser.isNotBlank()) nf.put("username", ntfyUser.trim())
                    if (ntfyPass.isNotBlank()) nf.put("password", ntfyPass)
                    body.put("ntfy", nf)
                }
                scope.launch {
                    val r = repo.runAuthed { b, tok -> repo.api.post(b, "notifications", tok, body) }
                    if (r != null) {
                        val saved = JsonParsers.parseNotifications(r)
                        applyLoaded(saved)
                        if (saved.channel == "firebase" && saved.firebaseConfigured) {
                            NotificationHelper.initFirebaseIfConfigured(context, repo)
                        }
                        repo.setNotice(t(689))
                    }
                }
            },
            modifier = Modifier.weight(1f),
        ) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
    }
}
