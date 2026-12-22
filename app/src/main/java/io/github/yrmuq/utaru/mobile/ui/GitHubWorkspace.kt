package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun GitHubSidebarList(
    repo: UtaruRepository,
    selectedRepo: String?,
    onSelectRepo: (String?) -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val sbInk = p.sidebarInk
    val scope = rememberCoroutineScope()

    var includeArchived by remember { mutableStateOf(false) }
    var includeShared by remember { mutableStateOf(false) }
    var repos by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var notConnected by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }

    fun load(refresh: Boolean = false) {
        scope.launch {
            loading = true
            notConnected = false
            val res = repo.runAuthed { b, tok ->
                repo.api.post(
                    b,
                    "github/projects",
                    tok,
                    JSONObject().put("action", "repos").put("refresh", refresh).put("archived", includeArchived).put("shared", includeShared),
                )
            }
            if (res == null && repo.ui.value.error?.contains("UTR-607") == true) {
                notConnected = true
                repos = emptyList()
            } else {
                repos = res?.optJSONArray("repos").toObjectList()
            }
            loading = false
        }
    }

    LaunchedEffect(includeArchived, includeShared) { load() }

    Column(modifier = modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.weight(1f).clickable { includeArchived = !includeArchived },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = includeArchived, onCheckedChange = { includeArchived = it })
                Text(t(1207), style = MaterialTheme.typography.labelSmall, color = sbInk.fg)
            }
            Row(
                modifier = Modifier.weight(1f).clickable { includeShared = !includeShared },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = includeShared, onCheckedChange = { includeShared = it })
                Text(t(1182), style = MaterialTheme.typography.labelSmall, color = sbInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            UtaruIconBtn(onClick = { load(refresh = true) }, size = 24.dp) {
                Icon(Icons.Rounded.Refresh, t(1247), tint = sbInk.muted, modifier = Modifier.size(14.dp))
            }
        }

        if (notConnected) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(t(1187), style = MaterialTheme.typography.bodySmall, color = sbInk.muted)
                UtaruActionButton(onClick = onOpenVault, accent = true) {
                    Text(t(1188), style = MaterialTheme.typography.bodySmall)
                }
            }
            return
        }

        // "All projects" entry
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(if (selectedRepo == null) p.selected else Color.Transparent)
                .border(1.dp, if (selectedRepo == null) p.border else Color.Transparent, RoundedCornerShape(6.dp))
                .clickable { onSelectRepo(null) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                t(1179),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selectedRepo == null) p.selectedInk.fg else sbInk.fg,
            )
        }

        if (loading && repos.isEmpty()) {
            Text(t(1206), style = MaterialTheme.typography.bodySmall, color = sbInk.muted, modifier = Modifier.padding(8.dp))
        } else if (repos.isEmpty()) {
            Text(t(1186), style = MaterialTheme.typography.bodySmall, color = sbInk.muted, modifier = Modifier.padding(8.dp))
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(repos, key = { it.optString("fullName").ifBlank { it.optString("name") } }) { r ->
                    // Server returns fullName ("owner/repo")!
                    val full = r.optString("fullName").ifBlank { r.optString("name") }
                    val isPriv = r.optBoolean("private")
                    val isArch = r.optBoolean("archived")
                    val isSel = selectedRepo == full
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) p.selected else Color.Transparent)
                            .border(1.dp, if (isSel) p.border else Color.Transparent, RoundedCornerShape(6.dp))
                            .clickable { onSelectRepo(full) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            full,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSel) p.selectedInk.fg else sbInk.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isPriv) Text(t(1208), style = MaterialTheme.typography.labelSmall, color = sbInk.muted)
                        if (isArch) Text(t(1207), style = MaterialTheme.typography.labelSmall, color = p.warning)
                    }
                }
            }
        }
    }
}

@Composable
fun GitHubProjectsView(
    repo: UtaruRepository,
    selectedRepo: String?,
    onSelectRepo: (String?) -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var repos by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    val overviews = remember { mutableStateMapOf<String, JSONObject>() }
    var overviewOpenOnly by remember { mutableStateOf(true) }
    var notConnected by remember { mutableStateOf(false) }

    // Per-repo 3-column/tab state
    var kind by remember(selectedRepo) { mutableStateOf("issues") }
    var statusFilter by remember(selectedRepo, kind) { mutableStateOf("all") }
    var sortByStatus by remember(selectedRepo) { mutableStateOf(false) }
    var page by remember(selectedRepo, kind) { mutableIntStateOf(1) }
    var hasMore by remember(selectedRepo, kind) { mutableStateOf(false) }
    var items by remember(selectedRepo, kind) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var loadingItems by remember(selectedRepo, kind) { mutableStateOf(false) }
    var detailPair by remember { mutableStateOf<Pair<String, JSONObject>?>(null) } // (singularKind, unwrapped item)

    LaunchedEffect(selectedRepo, overviewOpenOnly) {
        if (selectedRepo == null) {
            val res = repo.runAuthed { b, tok ->
                repo.api.post(b, "github/projects", tok, JSONObject().put("action", "repos"))
            }
            if (res == null && repo.ui.value.error?.contains("UTR-607") == true) {
                notConnected = true
                return@LaunchedEffect
            }
            val list = res?.optJSONArray("repos").toObjectList()
            repos = list
            list.take(12).forEach { r ->
                val full = r.optString("fullName").ifBlank { r.optString("name") }
                if (full.contains('/')) {
                    launch {
                        val ov = repo.runAuthed { b, tok ->
                            repo.api.post(
                                b,
                                "github/projects",
                                tok,
                                JSONObject().put("action", "overview").put("repo", full).put("state", if (overviewOpenOnly) "open" else "all"),
                            )
                        }
                        if (ov != null) overviews[full] = ov
                    }
                }
            }
        }
    }

    fun loadRepoItems(repoFull: String, k: String, nextPage: Int, append: Boolean) {
        scope.launch {
            loadingItems = true
            val res = repo.runAuthed { b, tok ->
                repo.api.post(b, "github/projects", tok, JSONObject().put("action", "items").put("repo", repoFull).put("kind", k).put("page", nextPage))
            }
            val loaded = res?.optJSONArray("items").toObjectList()
            items = if (append) items + loaded else loaded
            hasMore = res?.optBoolean("hasMore") == true
            page = nextPage
            loadingItems = false
        }
    }

    LaunchedEffect(selectedRepo, kind) {
        if (selectedRepo != null) {
            loadRepoItems(selectedRepo, kind, 1, append = false)
        }
    }

    UtaruBackgroundBox(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
        if (notConnected) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                UtaruPanelCard(modifier = Modifier.padding(24.dp), cornerRadius = 12.dp) {
                    Text(t(1187), style = MaterialTheme.typography.bodySmall, color = p.windowInk.fg)
                    UtaruActionButton(onClick = onOpenVault, accent = true) { Text(t(1188), style = MaterialTheme.typography.bodySmall) }
                }
            }
            return@UtaruBackgroundBox
        }

        if (selectedRepo == null) {
            // "All projects" overview grid
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(t(1179), style = MaterialTheme.typography.titleMedium, color = p.bgInk.fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(onClick = { overviewOpenOnly = true }, selected = overviewOpenOnly) { Text(t(1184), style = MaterialTheme.typography.labelMedium) }
                        UtaruActionButton(onClick = { overviewOpenOnly = false }, selected = !overviewOpenOnly) { Text(t(1183), style = MaterialTheme.typography.labelMedium) }
                    }
                }
                if (repos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(t(1186), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(repos, key = { it.optString("fullName").ifBlank { it.optString("name") } }) { r ->
                            val full = r.optString("fullName").ifBlank { r.optString("name") }
                            val ov = overviews[full]
                            val issCount = ov?.optJSONObject("issues")?.optInt("total", ov.optJSONObject("issues")?.optJSONArray("items")?.length() ?: 0)
                            val prCount = ov?.optJSONObject("pulls")?.optInt("total", ov.optJSONObject("pulls")?.optJSONArray("items")?.length() ?: 0)
                            val actList = ov?.optJSONObject("actions")?.optJSONArray("items").toObjectList()
                            val failedRuns = actList.count { it.optString("status") == "failed" || it.optString("conclusion") == "failure" }

                            UtaruPanelCard(
                                modifier = Modifier.clickable { onSelectRepo(full) },
                                cornerRadius = 8.dp,
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(full, style = MaterialTheme.typography.titleSmall, color = p.windowInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (r.optBoolean("private")) {
                                        Text(t(1208), style = MaterialTheme.typography.labelSmall, color = p.windowInk.muted)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CountPill("Issues", issCount?.toString() ?: "…", p.buttons, p.buttonsInk.fg)
                                    CountPill("PRs", prCount?.toString() ?: "…", p.buttons, p.buttonsInk.fg)
                                    CountPill(
                                        "Actions",
                                        if (ov == null) "…" else if (failedRuns > 0) "$failedRuns !" else "${actList.size}",
                                        if (failedRuns > 0) p.error.copy(alpha = 0.2f) else p.buttons,
                                        if (failedRuns > 0) p.error else p.buttonsInk.fg,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Single repository view: Issues | Pull Requests | Actions
            val filtered = remember(items, statusFilter, sortByStatus) {
                val base = if (statusFilter == "all") items else items.filter {
                    val st = it.optString("status", it.optString("state")).lowercase()
                    st == statusFilter
                }
                if (sortByStatus) base.sortedBy { it.optString("status", it.optString("state")) } else base
            }

            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(selectedRepo, style = MaterialTheme.typography.titleSmall, color = p.bgInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    UtaruActionButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/$selectedRepo".toUri())) }
                    }) {
                        Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(14.dp))
                        Text(t(1185), style = MaterialTheme.typography.labelMedium)
                    }
                    UtaruIconBtn(onClick = { loadRepoItems(selectedRepo, kind, 1, append = false) }) {
                        Icon(Icons.Rounded.Refresh, t(1247), tint = p.bgInk.fg, modifier = Modifier.size(16.dp))
                    }
                }

                // Kind tabs
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("issues" to "Issues", "pulls" to "Pull Requests", "actions" to "Actions").forEach { (id, label) ->
                        UtaruActionButton(onClick = { kind = id; statusFilter = "all" }, selected = kind == id) {
                            Text(label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Status filters + sort
                val statusChoices = when (kind) {
                    "issues" -> listOf("all" to t(1189), "open" to t(1190), "closed" to t(1191))
                    "pulls" -> listOf("all" to t(1189), "open" to t(1190), "draft" to t(1193), "merged" to t(1192), "closed" to t(1191))
                    else -> listOf("all" to t(1189), "success" to t(1194), "failed" to t(1195), "in_progress" to t(1196), "queued" to t(1198), "cancelled" to t(1197))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    statusChoices.forEach { (st, label) ->
                        UtaruActionButton(
                            onClick = { statusFilter = st },
                            selected = statusFilter == st,
                            padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) { Text(label, style = MaterialTheme.typography.labelSmall) }
                    }
                    UtaruActionButton(
                        onClick = { sortByStatus = !sortByStatus },
                        selected = sortByStatus,
                        padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) { Text(if (sortByStatus) t(1199) else t(1200), style = MaterialTheme.typography.labelSmall) }
                }

                if (loadingItems && items.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(t(1206), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted)
                    }
                } else if (filtered.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(t(1205), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.optLong("id", it.optInt("number").toLong()).toString() + "_" + it.optString("title") }) { item ->
                            val numOrId = item.optLong("number", item.optLong("id"))
                            val status = item.optString("status", item.optString("state")).lowercase()
                            val dotColor = ghStatusColor(status, p)
                            val title = item.optString("title", item.optString("name"))
                            val author = item.optString("author")
                            val headRef = item.optString("headRef")
                            val baseRef = item.optString("baseRef")
                            val labels = item.optJSONArray("labels").toObjectList()

                            UtaruPanelCard(
                                modifier = Modifier.clickable {
                                    val singular = when (kind) {
                                        "pulls" -> "pull"
                                        "actions" -> "action"
                                        else -> "issue"
                                    }
                                    scope.launch {
                                        val res = repo.runAuthed { b, tok ->
                                            repo.api.post(
                                                b,
                                                "github/projects",
                                                tok,
                                                JSONObject().put("action", "detail").put("repo", selectedRepo).put("kind", singular).put("id", numOrId),
                                            )
                                        }
                                        val unwrapped = res?.optJSONObject("item") ?: res
                                        if (unwrapped != null) detailPair = singular to unwrapped
                                    }
                                },
                                cornerRadius = 7.dp,
                                contentPadding = PaddingValues(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    UtaruStatusDot(color = dotColor, size = 8.dp)
                                    Text(
                                        text = if (kind == "actions") title else "#$numOrId $title",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.windowInk.fg,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (author.isNotBlank()) Text(author, style = MaterialTheme.typography.labelSmall, color = p.windowInk.muted)
                                    if (headRef.isNotBlank() && baseRef.isNotBlank()) {
                                        Text("$headRef → $baseRef", style = UtaruMonoStyle.copy(fontSize = 10.sp), color = p.link)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(status, style = MaterialTheme.typography.labelSmall, color = dotColor)
                                }
                                if (labels.isNotEmpty()) {
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        labels.forEach { lb ->
                                            val lbName = lb.optString("name")
                                            if (lbName.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(p.buttons)
                                                        .border(1.dp, p.border, RoundedCornerShape(999.dp))
                                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                                ) {
                                                    Text(lbName, style = MaterialTheme.typography.labelSmall, color = p.buttonsInk.fg)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (hasMore) {
                            item(key = "load-more") {
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                    UtaruActionButton(enabled = !loadingItems, onClick = { loadRepoItems(selectedRepo, kind, page + 1, append = true) }) {
                                        Text(t(1201), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail dialog (properly unwrapped `res.item`, including Markdown comments AND Actions jobs/steps!)
    detailPair?.let { (singularKind, d) ->
        val winInk = p.windowInk
        val url = d.optString("url", d.optString("htmlUrl"))
        val body = d.optString("body")
        val comments = d.optJSONArray("comments").toObjectList()
        val jobs = d.optJSONArray("jobs").toObjectList()

        Dialog(onDismissRequest = { detailPair = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 620.dp),
                shape = RoundedCornerShape(10.dp),
                color = p.windows,
                border = BorderStroke(1.dp, p.border),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruStatusDot(ghStatusColor(d.optString("status", d.optString("state")), p), size = 9.dp)
                        Text(
                            d.optString("title", d.optString("name")),
                            style = MaterialTheme.typography.titleSmall,
                            color = winInk.fg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (url.startsWith("https://")) {
                            UtaruIconBtn(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }) {
                                Icon(Icons.Rounded.OpenInBrowser, t(1185), tint = p.link, modifier = Modifier.size(16.dp))
                            }
                        }
                        UtaruIconBtn(onClick = { detailPair = null }) {
                            Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp))
                        }
                    }
                    UtaruDivider()
                    Column(
                        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val meta = listOfNotNull(
                            d.optString("author").takeIf { it.isNotBlank() },
                            d.optString("status", d.optString("state")).takeIf { it.isNotBlank() },
                            d.optString("headRef").takeIf { it.isNotBlank() }?.let { "$it → ${d.optString("baseRef")}" },
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = winInk.muted)

                        if (singularKind == "action" && jobs.isNotEmpty()) {
                            Text(t(1203), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                            jobs.forEach { job ->
                                val jStatus = job.optString("status", job.optString("conclusion")).lowercase()
                                val steps = job.optJSONArray("steps").toObjectList()
                                UtaruPanelCard(cornerRadius = 7.dp, contentPadding = PaddingValues(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        UtaruStatusDot(ghStatusColor(jStatus, p), size = 8.dp)
                                        Text(job.optString("name"), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                                    }
                                    steps.forEach { st ->
                                        val sStat = st.optString("status", st.optString("conclusion")).lowercase()
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(start = 10.dp)) {
                                            UtaruStatusDot(ghStatusColor(sStat, p), size = 6.dp)
                                            Text(st.optString("name"), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                                        }
                                    }
                                }
                            }
                        } else {
                            if (body.isNotBlank()) {
                                MarkdownContent(
                                    markdown = body,
                                    textColor = winInk.fg,
                                    onLinkClick = { link, _ -> if (link.startsWith("https://")) runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri())) } },
                                    copiedLabel = t(43),
                                )
                            } else {
                                Text(t(1204), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                            }
                            if (comments.isNotEmpty()) {
                                UtaruDivider()
                                Text("${t(1202)} (${comments.size})", style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                                comments.forEach { c ->
                                    UtaruPanelCard(cornerRadius = 7.dp, contentPadding = PaddingValues(9.dp)) {
                                        Text(c.optString("author"), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = p.link)
                                        MarkdownContent(markdown = c.optString("body"), textColor = winInk.fg, copiedLabel = t(43))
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

@Composable
private fun CountPill(label: String, value: String, bg: Color, fg: Color) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.78f))
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg)
    }
}

private fun ghStatusColor(status: String, p: UtaruPalette): Color = when (status.lowercase()) {
    "open", "success", "completed" -> p.success
    "merged" -> p.link
    "failed", "failure", "error" -> p.error
    "in_progress", "queued", "pending", "draft" -> p.warning
    else -> p.windowInk.muted
}
