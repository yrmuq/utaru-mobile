package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.material.icons.rounded.Code
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListScope
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.I18n
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.UtaruException
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

sealed class GitHubOverviewEntry {
    data object Loading : GitHubOverviewEntry()
    data class Ready(
        val issues: List<JSONObject>,
        val pulls: List<JSONObject>,
        val actions: List<JSONObject>,
        val actionsError: String? = null,
    ) : GitHubOverviewEntry()
    data class Error(val message: String) : GitHubOverviewEntry()
}

data class GitHubColumnState(
    val items: List<JSONObject> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val loaded: Boolean = false,
    val error: String? = null,
    val statusFilter: String = "all",
    val sortBy: String = "date", // "date" | "status"
)

data class GitHubDetailTarget(
    val repoName: String,
    val singularKind: String, // "issue" | "pull" | "action"
    val summary: JSONObject,
)

@Stable
class GitHubProjectsController(
    private val repo: UtaruRepository,
    private val scope: CoroutineScope,
) {
    var includeArchived by mutableStateOf(false)
        private set
    var includeShared by mutableStateOf(false)
        private set
    var overviewAllStatuses by mutableStateOf(false)
        private set

    var login by mutableStateOf("")
        private set
    var repos by mutableStateOf<List<JSONObject>>(emptyList())
        private set
    var reposLoaded by mutableStateOf(false)
        private set
    var reposLoading by mutableStateOf(false)
        private set
    var notConnected by mutableStateOf(false)
        private set
    var reposError by mutableStateOf<String?>(null)
        private set

    val overviewCache = mutableStateMapOf<String, GitHubOverviewEntry>()
    val expandedOverviewSections = mutableStateMapOf<String, Boolean>()
    val repoColumns = mutableStateMapOf<String, Map<String, GitHubColumnState>>()

    private var overviewGen = 0
    private var overviewJob: Job? = null
    private var overviewRunningState: String? = null
    private val epoch = repo.ui.value.serverEpoch
    private val server = repo.ui.value.activeServer
    private var listGen = 0
    private val columnRequests = mutableMapOf<Pair<String, String>, Job>()

    fun displayRepoName(r: JSONObject): String {
        val full = r.optString("fullName").ifBlank { r.optString("name") }
        val name = r.optString("name").ifBlank { full.substringAfter('/') }
        val owner = r.optString("owner").ifBlank { full.substringBefore('/', "") }
        return if (includeShared && login.isNotBlank() && owner.isNotBlank() && !owner.equals(login, ignoreCase = true)) {
            full
        } else {
            name
        }
    }

    fun displayRepoName(fullName: String): String {
        val found = repos.firstOrNull { it.optString("fullName") == fullName }
        if (found != null) return displayRepoName(found)
        val owner = fullName.substringBefore('/', "")
        val name = fullName.substringAfter('/', fullName)
        return if (includeShared && login.isNotBlank() && owner.isNotBlank() && !owner.equals(login, ignoreCase = true)) {
            fullName
        } else {
            name
        }
    }

    fun overviewKey(fullName: String): String =
        "$fullName:${if (overviewAllStatuses) "all" else "open"}"

    fun isSectionOpen(fullName: String, kind: String): Boolean =
        expandedOverviewSections["$fullName:$kind"] == true

    fun toggleSection(fullName: String, kind: String) {
        val key = "$fullName:$kind"
        expandedOverviewSections[key] = expandedOverviewSections[key] != true
    }

    fun getColumn(fullName: String, kind: String): GitHubColumnState =
        repoColumns[fullName]?.get(kind) ?: GitHubColumnState()

    private fun updateColumn(fullName: String, kind: String, transform: (GitHubColumnState) -> GitHubColumnState) {
        val existing = repoColumns[fullName].orEmpty().toMutableMap()
        existing[kind] = transform(existing[kind] ?: GitHubColumnState())
        repoColumns[fullName] = existing
    }

    fun setColumnFilter(fullName: String, kind: String, status: String) {
        updateColumn(fullName, kind) { it.copy(statusFilter = status) }
    }

    fun toggleColumnSort(fullName: String, kind: String) {
        updateColumn(fullName, kind) {
            it.copy(sortBy = if (it.sortBy == "status") "date" else "status")
        }
    }

    fun setIncludeArchived(value: Boolean, selectedRepo: String?, onResetSelection: () -> Unit) {
        if (includeArchived == value) return
        includeArchived = value
        loadRepos(refresh = false, selectedRepo = selectedRepo, onResetSelection = onResetSelection)
    }

    fun setIncludeShared(value: Boolean, selectedRepo: String?, onResetSelection: () -> Unit) {
        if (includeShared == value) return
        includeShared = value
        loadRepos(refresh = false, selectedRepo = selectedRepo, onResetSelection = onResetSelection)
    }

    fun toggleOverviewStatuses() {
        overviewAllStatuses = !overviewAllStatuses
        startOverviewQueue(refresh = false)
    }

    private val visibleViews = mutableMapOf<Any, String?>()
    private val lastChecked = mutableMapOf<String, Long>()

    fun observeView(selectedRepo: String?): () -> Unit {
        val token = Any()
        visibleViews[token] = selectedRepo
        return { visibleViews.remove(token) }
    }

    private fun errorAt(key: String, message: String): String {
        val at = lastChecked[key] ?: return message
        return message + "\n" + repo.i18n(2443, "time" to DateFormat.getDateTimeInstance().format(Date(at)))
    }

    private suspend fun postGitHub(body: JSONObject): Result<JSONObject> {
        val target = when (body.optString("action")) {
            "overview" -> null
            "items" -> body.optString("repo")
            else -> ""
        }
        val screens = visibleViews.filterValues { target == "" || it == target }.keys
        val first = readGitHub(body)
        val partial = first.getOrNull()?.optString("actionsError")
        val fault = first.exceptionOrNull() as? UtaruException
        val code = fault?.code ?: partial
        if (code !in setOf("UTR-609", "UTR-610") || fault?.status == 400 || screens.isEmpty()) return first
        delay(600)
        if (screens.none { it in visibleViews }) return first
        val second = readGitHub(body.put("refresh", true))
        // Retain already fetched issues and pull requests if the retry itself fails.
        return if (!partial.isNullOrBlank() && second.isFailure) first else second
    }

    private suspend fun readGitHub(body: JSONObject): Result<JSONObject> = withContext(Dispatchers.IO) {
        if (epoch != repo.ui.value.serverEpoch) throw CancellationException("Server switched")
        val base = server?.baseUrl
        val tok = server?.let { repo.store.loadToken(it.id) }
        if (base.isNullOrBlank() || tok.isNullOrBlank()) {
            return@withContext Result.failure(UtaruException("UTM-005", "Not signed in."))
        }
        val result: Result<JSONObject> = try {
            Result.success(repo.api.post(base, "github/projects", tok, body))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
        if (epoch != repo.ui.value.serverEpoch) throw CancellationException("Server switched")
        result
    }

    private fun formatErr(err: Throwable): String = when (err) {
        is UtaruException -> err.detail?.takeIf { it.isNotBlank() } ?: err.message
        else -> err.message ?: "Error"
    }

    fun ensureLoaded(selectedRepo: String?, onResetSelection: () -> Unit) {
        if (!reposLoaded || notConnected || reposError != null) {
            loadRepos(refresh = false, selectedRepo = selectedRepo, onResetSelection = onResetSelection)
        } else if (selectedRepo != null) {
            loadSingleRepo(selectedRepo, refresh = false)
        } else {
            startOverviewQueue(refresh = false)
        }
    }

    fun refreshCurrent(selectedRepo: String?, onResetSelection: () -> Unit) {
        if (!reposLoaded || reposError != null || notConnected || selectedRepo == null) {
            loadRepos(refresh = true, selectedRepo = selectedRepo, onResetSelection = onResetSelection)
        } else {
            loadSingleRepo(selectedRepo, refresh = true)
        }
    }

    fun loadRepos(refresh: Boolean, selectedRepo: String?, onResetSelection: () -> Unit) {
        val gen = ++listGen
        overviewGen++
        overviewJob?.cancel()
        scope.launch {
            reposLoading = true
            reposError = null
            notConnected = false
            if (refresh) {
                overviewCache.clear()
                columnRequests.values.forEach { it.cancel() }
                columnRequests.clear()
                repoColumns.clear()
            }
            val body = JSONObject()
                .put("action", "repos")
                .put("archived", includeArchived)
                .put("shared", includeShared)
                .put("refresh", refresh)
            val result = postGitHub(body)
            if (gen != listGen || epoch != repo.ui.value.serverEpoch) return@launch
            result.onSuccess { res ->
                lastChecked["repos"] = System.currentTimeMillis()
                login = res.optString("login")
                repos = res.optJSONArray("repos").toObjectList()
                reposLoaded = true
                if (selectedRepo != null && repos.none { it.optString("fullName") == selectedRepo }) {
                    onResetSelection()
                }
            }.onFailure { err ->
                if (err is UtaruException && err.code == "UTR-607") {
                    notConnected = true
                    repos = emptyList()
                } else {
                    reposError = errorAt("repos", formatErr(err))
                }
            }
            reposLoading = false

            if (!notConnected && reposError == null) {
                val activeSel = if (selectedRepo != null && repos.any { it.optString("fullName") == selectedRepo }) selectedRepo else null
                if (activeSel != null) {
                    loadSingleRepo(activeSel, refresh)
                } else {
                    startOverviewQueue(refresh)
                }
            }
        }
    }

    fun startOverviewQueue(refresh: Boolean) {
        val stateParam = if (overviewAllStatuses) "all" else "open"
        if (!refresh && overviewJob?.isActive == true && overviewRunningState == stateParam) {
            return
        }
        val gen = ++overviewGen
        overviewJob?.cancel()
        overviewRunningState = stateParam
        val targets = repos.map { it.optString("fullName").ifBlank { it.optString("name") } }
            .filter { full ->
                full.contains('/') && (refresh || overviewCache["$full:$stateParam"] !is GitHubOverviewEntry.Ready)
            }
        targets.forEach { full ->
            overviewCache["$full:$stateParam"] = GitHubOverviewEntry.Loading
        }
        if (targets.isEmpty()) {
            overviewRunningState = null
            return
        }

        overviewJob = scope.launch {
            try {
                val nextIdx = AtomicInteger(0)
                val rateLimited = AtomicBoolean(false)
                val workerCount = minOf(2, targets.size)
                coroutineScope {
                    List(workerCount) {
                        async {
                            while (gen == overviewGen && !rateLimited.get()) {
                                val idx = nextIdx.getAndIncrement()
                                if (idx >= targets.size) break
                                val fullName = targets[idx]
                                val cacheKey = "$fullName:$stateParam"
                                val res = postGitHub(
                                    JSONObject()
                                        .put("action", "overview")
                                        .put("repo", fullName)
                                        .put("state", stateParam)
                                        .put("refresh", refresh),
                                )
                                if (gen != overviewGen) return@async
                                res.onSuccess { ov ->
                                    val actionsError = (ov.opt("actionsError") as? String)?.takeIf(String::isNotBlank)
                                    if (actionsError == null) {
                                        lastChecked[cacheKey] = System.currentTimeMillis()
                                        lastChecked["$fullName:actions"] = System.currentTimeMillis()
                                    }
                                    overviewCache[cacheKey] = GitHubOverviewEntry.Ready(
                                        issues = ov.optJSONArray("issues").toObjectList(),
                                        pulls = ov.optJSONArray("pulls").toObjectList(),
                                        actions = ov.optJSONArray("actions").toObjectList(),
                                        actionsError = actionsError?.let { errorAt("$fullName:actions", repo.i18n(2442) + " · " + it) },
                                    )
                                    val rl = ov.optJSONObject("rateLimit")
                                    val remaining = if (rl != null && rl.has("remaining") && !rl.isNull("remaining")) rl.optInt("remaining", 999) else 999
                                    delay(if (remaining < 60) 600L else 160L)
                                }.onFailure { err ->
                                    overviewCache[cacheKey] = GitHubOverviewEntry.Error(errorAt(cacheKey, formatErr(err)))
                                    if (err is UtaruException && (err.code == "UTR-608" || err.code == "UTR-607")) {
                                        rateLimited.set(true)
                                        if (err.code == "UTR-607") notConnected = true
                                        else reposError = formatErr(err)
                                        return@async
                                    }
                                    delay(250L)
                                }
                            }
                        }
                    }.awaitAll()
                }
            } finally {
                if (gen == overviewGen) overviewRunningState = null
            }
        }
    }

    fun loadSingleRepo(fullName: String, refresh: Boolean) {
        listOf("issues", "pulls", "actions").forEach { kind ->
            val col = getColumn(fullName, kind)
            if (refresh || !col.loaded) {
                loadColumnPage(fullName, kind, page = 1, refresh = refresh)
            }
        }
    }

    fun loadColumnPage(
        fullName: String,
        kind: String,
        page: Int = 1,
        refresh: Boolean = false,
    ) {
        val requestKey = fullName to kind
        if (columnRequests[requestKey]?.isActive == true && !refresh) return
        columnRequests[requestKey]?.cancel()
        updateColumn(fullName, kind) {
            it.copy(
                loading = true,
                error = null,
                items = if (page == 1 && !refresh) emptyList() else it.items,
                hasMore = if (page == 1) false else it.hasMore,
            )
        }
        columnRequests[requestKey] = scope.launch {
            val res = postGitHub(
                JSONObject()
                    .put("action", "items")
                    .put("repo", fullName)
                    .put("kind", kind)
                    .put("page", page)
                    .put("refresh", refresh),
            )
            res.onSuccess { obj ->
                if (page == 1) lastChecked["$fullName:$kind"] = System.currentTimeMillis()
                val incoming = obj.optJSONArray("items").toObjectList()
                updateColumn(fullName, kind) { col ->
                    val base = if (page == 1) emptyList() else col.items
                    val seen = LinkedHashSet<String>()
                    val merged = ArrayList<JSONObject>(base.size + incoming.size)
                    for (item in base) {
                        val key = ghItemUniqueKey(kind, item)
                        if (seen.add(key)) merged.add(item)
                    }
                    for (item in incoming) {
                        val key = ghItemUniqueKey(kind, item)
                        if (seen.add(key)) merged.add(item)
                    }
                    col.copy(
                        items = merged,
                        page = obj.optInt("page", page),
                        hasMore = obj.optBoolean("hasMore"),
                        loaded = true,
                        loading = false,
                        error = null,
                    )
                }
            }.onFailure { err ->
                updateColumn(fullName, kind) {
                    val message = if (kind == "actions") repo.i18n(2442) + " · " + formatErr(err) else formatErr(err)
                    it.copy(loading = false, error = errorAt("$fullName:$kind", message))
                }
            }
        }
    }

    suspend fun loadDetail(repoName: String, singularKind: String, summary: JSONObject): Result<JSONObject> {
        val idVal: Any = if (singularKind == "action") {
            summary.optLong("id")
        } else {
            summary.optLong("number", summary.optLong("id"))
        }
        return postGitHub(
            JSONObject()
                .put("action", "detail")
                .put("repo", repoName)
                .put("kind", singularKind)
                .put("id", idVal),
        ).map { res -> res.optJSONObject("item") ?: res }
    }
}

@Composable
fun rememberGitHubProjectsController(repo: UtaruRepository): GitHubProjectsController {
    // Disposing this key cancels every list, overview and column load for the old server.
    return key(repo, repo.ui.value.serverEpoch) {
        val scope = rememberCoroutineScope()
        remember { GitHubProjectsController(repo, scope) }
    }
}

// ==================== SIDEBAR REPO LIST ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubSidebarList(
    repo: UtaruRepository,
    controller: GitHubProjectsController,
    selectedRepo: String?,
    onSelectRepo: (String?) -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier,
        folders: LazyListScope.() -> Unit = {},
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val sbInk = p.sidebarInk

    DisposableEffect(controller, selectedRepo) {
        val remove = controller.observeView(selectedRepo)
        onDispose { remove() }
    }
    LaunchedEffect(controller) {
        controller.ensureLoaded(selectedRepo) { onSelectRepo(null) }
    }

    PullToRefreshBox(
        isRefreshing = controller.reposLoading && controller.reposLoaded,
        onRefresh = { controller.loadRepos(refresh = true, selectedRepo = selectedRepo) { onSelectRepo(null) } },
        modifier = modifier,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                Text("GitHub", fontWeight = FontWeight.SemiBold, color = p.bgInk.fg, modifier = Modifier.padding(4.dp))
                if (controller.notConnected) {
                    UtaruPanelCard(
                        backgroundColor = p.windows,
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(t(1187), style = MaterialTheme.typography.bodySmall, color = p.windowInk.muted)
                        UtaruActionButton(onClick = onOpenVault, accent = true) {
                            Text(t(1188), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selectedRepo == null) p.selected else p.windows.copy(alpha = 0.55f))
                            .border(
                                1.dp,
                                if (selectedRepo == null) p.link.copy(alpha = 0.65f) else p.border,
                                RoundedCornerShape(16.dp),
                            )
                            .clickable { onSelectRepo(null) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            t(1179),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selectedRepo == null) p.selectedInk.fg else sbInk.fg,
                        )
                        if (controller.repos.isNotEmpty()) {
                            Text(
                                "${controller.repos.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selectedRepo == null) p.selectedInk.muted else sbInk.muted,
                            )
                        }
                    }

                    if (controller.reposLoading && !controller.reposLoaded) {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = p.link)
                                Text(t(1206), style = MaterialTheme.typography.bodySmall, color = sbInk.muted)
                            }
                        }
                    } else if (controller.repos.isEmpty()) {
                        UtaruPanelCard(cornerRadius = 10.dp, contentPadding = PaddingValues(14.dp)) {
                            Text(
                                controller.reposError ?: t(1186),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (controller.reposError != null) p.error else p.windowInk.muted,
                            )
                            UtaruActionButton(
                                onClick = { controller.loadRepos(refresh = true, selectedRepo = selectedRepo) { onSelectRepo(null) } },
                            ) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Text(t(1061), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            if (!controller.notConnected) {
                items(controller.repos, key = { it.optString("fullName").ifBlank { it.optString("name") } }) { r ->
                    val full = r.optString("fullName").ifBlank { r.optString("name") }
                    val label = controller.displayRepoName(r)
                    val isPriv = r.optBoolean("private")
                    val isArch = r.optBoolean("archived")
                    val isSel = selectedRepo == full
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (isSel) p.selected else p.sidebar)
                            .border(1.dp, if (isSel) p.link else p.border.copy(alpha = 0.6f), RoundedCornerShape(15.dp))
                            .clickable { onSelectRepo(full) }
                            .heightIn(min = 54.dp).padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Code, null, modifier = Modifier.size(31.dp)
                                .background(p.link.copy(alpha = 0.13f), RoundedCornerShape(10.dp)).padding(6.dp), tint = p.link)
                            Text(
                            label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSel) p.selectedInk.fg else sbInk.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isArch) {
                            GhTagPill(t(1207), p.warning.copy(alpha = 0.14f), p.warning)
                        } else if (isPriv) {
                            GhTagPill(t(1208), p.buttons, p.buttonsInk.muted)
                        }
                    Icon(Icons.Rounded.KeyboardArrowRight, null, tint = sbInk.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            folders()
        }
    }
}

// ==================== MAIN WORKSPACE VIEW ====================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GitHubProjectsView(
    repo: UtaruRepository,
    controller: GitHubProjectsController,
    selectedRepo: String?,
    wideLayout: Boolean,
    onSelectRepo: (String?) -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val context = LocalContext.current

    var activeKind by remember(controller, selectedRepo) { mutableStateOf("issues") }
    var detailTarget by remember(controller) { mutableStateOf<GitHubDetailTarget?>(null) }

    DisposableEffect(controller, selectedRepo) {
        val remove = controller.observeView(selectedRepo)
        onDispose { remove() }
    }
    LaunchedEffect(controller, selectedRepo) {
        if (!controller.reposLoaded) {
            controller.ensureLoaded(selectedRepo) { onSelectRepo(null) }
        } else if (selectedRepo != null) {
            controller.loadSingleRepo(selectedRepo, refresh = false)
        } else {
            controller.startOverviewQueue(refresh = false)
        }
    }

    UtaruBackgroundBox(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
        if (controller.notConnected) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                UtaruPanelCard(cornerRadius = 14.dp, contentPadding = PaddingValues(16.dp)) {
                    Text(t(1187), style = MaterialTheme.typography.bodyMedium, color = p.windowInk.fg)
                    UtaruActionButton(onClick = onOpenVault, accent = true) {
                        Text(t(1188), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            return@UtaruBackgroundBox
        }

        if (selectedRepo == null) {
            // ==================== ALL PROJECTS OVERVIEW ====================
            val isRefreshing = controller.reposLoading && controller.reposLoaded
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { controller.refreshCurrent(null) { onSelectRepo(null) } },
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (wideLayout) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                t(1179),
                                style = MaterialTheme.typography.titleMedium,
                                color = p.bgInk.fg,
                                modifier = Modifier.weight(1f),
                            )
                            UtaruActionButton(
                                onClick = { controller.toggleOverviewStatuses() },
                                selected = controller.overviewAllStatuses,
                                padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    if (controller.overviewAllStatuses) t(1189) else t(1184),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            UtaruIconBtn(
                                onClick = { controller.refreshCurrent(null) { onSelectRepo(null) } },
                                size = 38.dp,
                            ) {
                                Icon(Icons.Rounded.Refresh, t(1061), tint = p.bgInk.fg, modifier = Modifier.size(19.dp))
                            }
                        }
                    }

                    controller.reposError?.let { errMsg ->
                        UtaruPanelCard(
                            backgroundColor = p.error.copy(alpha = 0.14f),
                            borderColor = p.error.copy(alpha = 0.55f),
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(10.dp),
                        ) {
                            Text(errMsg, style = MaterialTheme.typography.bodySmall, color = p.error)
                        }
                    }

                    if (controller.reposLoading && !controller.reposLoaded) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = p.link)
                                Text(t(1206), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted)
                            }
                        }
                    } else if (controller.repos.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            UtaruPanelCard(cornerRadius = 12.dp, contentPadding = PaddingValues(16.dp)) {
                                Text(t(1186), style = MaterialTheme.typography.bodySmall, color = p.windowInk.muted)
                                UtaruActionButton(onClick = { controller.refreshCurrent(null) { onSelectRepo(null) } }) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                    Text(t(1061), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 20.dp),
                        ) {
                            items(
                                controller.repos,
                                key = { it.optString("fullName").ifBlank { it.optString("name") } },
                            ) { r ->
                                val full = r.optString("fullName").ifBlank { r.optString("name") }
                                val displayName = controller.displayRepoName(r)
                                val entry = controller.overviewCache[controller.overviewKey(full)]
                                    ?: GitHubOverviewEntry.Loading
                                GitHubOverviewRepoCard(
                                    repoFullName = full,
                                    displayName = displayName,
                                    isPrivate = r.optBoolean("private"),
                                    isArchived = r.optBoolean("archived"),
                                    entry = entry,
                                    controller = controller,
                                    t = t,
                                    onOpenRepo = { onSelectRepo(full) },
                                    onOpenDetail = { singular, item ->
                                        detailTarget = GitHubDetailTarget(full, singular, item)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // ==================== SINGLE REPOSITORY VIEW ====================
            val issuesCol = controller.getColumn(selectedRepo, "issues")
            val pullsCol = controller.getColumn(selectedRepo, "pulls")
            val actionsCol = controller.getColumn(selectedRepo, "actions")
            val currentCol = when (activeKind) {
                "pulls" -> pullsCol
                "actions" -> actionsCol
                else -> issuesCol
            }
            val singularKind = when (activeKind) {
                "pulls" -> "pull"
                "actions" -> "action"
                else -> "issue"
            }

            val visibleItems = remember(currentCol.items, activeKind, currentCol.statusFilter, currentCol.sortBy) {
                filterAndSortGitHubItems(currentCol.items, activeKind, currentCol.statusFilter, currentCol.sortBy)
            }

            PullToRefreshBox(
                isRefreshing = currentCol.loading && currentCol.items.isNotEmpty(),
                onRefresh = { controller.loadSingleRepo(selectedRepo, refresh = true) },
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (wideLayout) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                selectedRepo,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.bgInk.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            UtaruIconBtn(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/$selectedRepo".toUri()))
                                    }
                                },
                                size = 38.dp,
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, t(1185), tint = p.link, modifier = Modifier.size(19.dp))
                            }
                            UtaruIconBtn(
                                onClick = { controller.loadSingleRepo(selectedRepo, refresh = true) },
                                size = 38.dp,
                            ) {
                                Icon(Icons.Rounded.Refresh, t(1061), tint = p.bgInk.fg, modifier = Modifier.size(19.dp))
                            }
                        }
                    }

                    // Arc Floating Dock segmented tabs with count badges
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(p.buttons)
                            .border(1.dp, p.border, CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        val tabs = listOf(
                            Triple("issues", "Issues", issuesCol),
                            Triple("pulls", "PRs", pullsCol),
                            Triple("actions", "Actions", actionsCol),
                        )
                        tabs.forEach { (id, label, col) ->
                            val selected = activeKind == id
                            val tone = if (col.error != null) GhBadgeTone.DANGER else ghCountTone(id, col.items, col.loaded)
                            val countText = if (col.error != null) "!" else if (col.loaded) "${col.items.size}" else "…"
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) p.link else Color.Transparent)
                                    .clickable { activeKind = id }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = if (selected) p.linkInk.fg else p.buttonsInk.muted,
                                    maxLines = 1,
                                )
                                GhCountBadge(countText, tone)
                            }
                        }
                    }

                    // Status filter chips + Sort toggle
                    val statusChoices = when (activeKind) {
                        "issues" -> listOf("all" to t(1189), "open" to t(1190), "closed" to t(1191))
                        "pulls" -> listOf(
                            "all" to t(1189),
                            "open" to t(1190),
                            "draft" to t(1193),
                            "merged" to t(1192),
                            "closed" to t(1191),
                        )
                        else -> listOf(
                            "all" to t(1189),
                            "in_progress" to t(1196),
                            "queued" to t(1198),
                            "success" to t(1194),
                            "failure" to t(1195),
                            "cancelled" to t(1197),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UtaruActionButton(
                            onClick = { controller.toggleColumnSort(selectedRepo, activeKind) },
                            selected = currentCol.sortBy == "status",
                            padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(15.dp))
                            Text(
                                if (currentCol.sortBy == "status") t(1199) else t(1200),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        statusChoices.forEach { (st, label) ->
                            UtaruActionButton(
                                onClick = { controller.setColumnFilter(selectedRepo, activeKind, st) },
                                selected = currentCol.statusFilter == st,
                                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // A failed refresh must remain visible even when the previous page is still available.
                    if (currentCol.error != null && currentCol.items.isNotEmpty()) {
                        Text(currentCol.error, style = MaterialTheme.typography.bodySmall, color = p.error)
                    }
                    when {
                        currentCol.error != null && currentCol.items.isEmpty() -> {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                UtaruPanelCard(cornerRadius = 12.dp, contentPadding = PaddingValues(14.dp)) {
                                    Text(currentCol.error, style = MaterialTheme.typography.bodySmall, color = p.error)
                                    UtaruActionButton(
                                        onClick = { controller.loadColumnPage(selectedRepo, activeKind, page = 1, refresh = true) },
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                        Text(t(1061), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        currentCol.loading && currentCol.items.isEmpty() -> {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = p.link)
                                    Text(t(1206), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted)
                                }
                            }
                        }
                        visibleItems.isEmpty() -> {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(t(1205), style = MaterialTheme.typography.bodySmall, color = p.bgInk.muted)
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 20.dp),
                            ) {
                                items(visibleItems, key = { ghItemUniqueKey(activeKind, it) }) { item ->
                                    GitHubItemCard(
                                        item = item,
                                        kind = activeKind,
                                        t = t,
                                        onClick = { detailTarget = GitHubDetailTarget(selectedRepo, singularKind, item) },
                                    )
                                }
                                if (currentCol.hasMore) {
                                    item(key = "load-more-$activeKind") {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            UtaruActionButton(
                                                enabled = !currentCol.loading,
                                                onClick = {
                                                    controller.loadColumnPage(
                                                        selectedRepo,
                                                        activeKind,
                                                        page = currentCol.page + 1,
                                                        refresh = false,
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    if (currentCol.loading) t(1206) else t(1201),
                                                    style = MaterialTheme.typography.bodySmall,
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
    }

    detailTarget?.let { target ->
        GitHubDetailModal(
            target = target,
            controller = controller,
            t = t,
            onDismiss = { detailTarget = null },
        )
    }
}

// ==================== OVERVIEW REPO CARD ====================

@Composable
private fun GitHubOverviewRepoCard(
    repoFullName: String,
    displayName: String,
    isPrivate: Boolean,
    isArchived: Boolean,
    entry: GitHubOverviewEntry,
    controller: GitHubProjectsController,
    t: I18n,
    onOpenRepo: () -> Unit,
    onOpenDetail: (singularKind: String, item: JSONObject) -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk

    UtaruPanelCard(
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(12.dp),
    ) {
        // Card header — tap to open repository view
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenRepo)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = p.link,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isArchived) {
                GhTagPill(t(1207), p.warning.copy(alpha = 0.14f), p.warning)
            } else if (isPrivate) {
                GhTagPill(t(1208), p.buttons, p.buttonsInk.muted)
            }
            Icon(
                Icons.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = winInk.muted,
                modifier = Modifier.size(18.dp),
            )
        }

        val ready = entry as? GitHubOverviewEntry.Ready
        val err = entry as? GitHubOverviewEntry.Error
        val sections = listOf(
            Triple("issues", "Issues", "issue" to (ready?.issues ?: emptyList())),
            Triple("pulls", "Pull Requests", "pull" to (ready?.pulls ?: emptyList())),
            Triple("actions", "Actions", "action" to (ready?.actions ?: emptyList())),
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sections.forEach { (kind, heading, pair) ->
                val (detailKind, items) = pair
                val expanded = controller.isSectionOpen(repoFullName, kind)
                val actionsError = ready?.actionsError?.takeIf { kind == "actions" }
                val badgeText = if (actionsError != null) "!" else when (entry) {
                    is GitHubOverviewEntry.Loading -> "…"
                    is GitHubOverviewEntry.Error -> "!"
                    is GitHubOverviewEntry.Ready -> "${items.size}"
                }
                val tone = if (actionsError != null) GhBadgeTone.DANGER else when (entry) {
                    is GitHubOverviewEntry.Error -> GhBadgeTone.DANGER
                    is GitHubOverviewEntry.Ready -> ghCountTone(kind, items, ready = true)
                    else -> GhBadgeTone.NEUTRAL
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.buttons.copy(alpha = 0.5f))
                        .border(1.dp, p.border.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { controller.toggleSection(repoFullName, kind) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = winInk.muted,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            heading,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = winInk.fg,
                            modifier = Modifier.weight(1f),
                        )
                        GhCountBadge(badgeText, tone)
                    }

                    if (actionsError != null) {
                        Text(actionsError, style = MaterialTheme.typography.labelSmall, color = p.error, modifier = Modifier.padding(8.dp))
                    } else if (expanded) {
                        UtaruDivider(alpha = 0.55f)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            when {
                                entry is GitHubOverviewEntry.Loading -> {
                                    Text(t(1206), style = MaterialTheme.typography.labelSmall, color = winInk.muted, modifier = Modifier.padding(4.dp))
                                }
                                err != null -> {
                                    Text(err.message, style = MaterialTheme.typography.labelSmall, color = p.error, modifier = Modifier.padding(4.dp))
                                }
                                items.isEmpty() -> {
                                    Text(t(1205), style = MaterialTheme.typography.labelSmall, color = winInk.muted, modifier = Modifier.padding(4.dp))
                                }
                                else -> {
                                    items.forEach { item ->
                                        val st = item.optString("status", item.optString("state")).lowercase()
                                        val title = item.optString("title").ifBlank { item.optString("name") }
                                        val num = item.optLong("number", 0L)
                                        val display = if (detailKind == "action" || num <= 0L) title else "#$num $title"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onOpenDetail(detailKind, item) }
                                                .padding(horizontal = 6.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            UtaruStatusDot(ghStatusColor(st, p), size = 8.dp)
                                            Text(
                                                display,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = winInk.fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (detailKind == "action" && item.optString("branch").isNotBlank()) {
                                                Text(
                                                    item.optString("branch"),
                                                    style = UtaruMonoStyle.copy(fontSize = 10.sp),
                                                    color = winInk.muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            } else if (detailKind != "action" && st != "open") {
                                                GhStatusBadge(st, t)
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
    }
}

// ==================== SINGLE REPO ITEM CARD ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GitHubItemCard(
    item: JSONObject,
    kind: String,
    t: I18n,
    onClick: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val status = item.optString("status", item.optString("state")).lowercase()
    val number = item.optLong("number", 0L)
    val title = item.optString("title").ifBlank { item.optString("name") }
    val name = item.optString("name")
    val timeText = formatGitHubWhen(item.optString("updatedAt").ifBlank { item.optString("createdAt") })
    val labels = item.optJSONArray("labels").toObjectList().take(4)

    val subParts = buildList {
        if (kind == "actions") {
            if (name.isNotBlank() && name != title) add(name)
            item.optString("branch").takeIf { it.isNotBlank() }?.let(::add)
            item.optString("actor").takeIf { it.isNotBlank() }?.let(::add)
        } else {
            item.optString("author").takeIf { it.isNotBlank() }?.let(::add)
            if (kind == "pulls") {
                val head = item.optString("headRef")
                val base = item.optString("baseRef")
                if (head.isNotBlank() && base.isNotBlank()) add("$head → $base")
            }
        }
    }

    UtaruPanelCard(
        modifier = Modifier.clickable(onClick = onClick),
        cornerRadius = 11.dp,
        contentPadding = PaddingValues(12.dp),
    ) {
        // Top row: status badge + #number + timestamp
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            GhStatusBadge(status, t)
            if (number > 0L) {
                Text(
                    "#$number",
                    style = UtaruMonoStyle.copy(fontSize = 11.sp),
                    color = winInk.muted,
                )
            }
            Spacer(Modifier.weight(1f))
            if (timeText.isNotBlank()) {
                Text(
                    timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = winInk.muted,
                    maxLines = 1,
                )
            }
        }

        // Title
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = winInk.fg,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        // Sub metadata
        if (subParts.isNotEmpty()) {
            Text(
                subParts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = winInk.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Labels (wrapped cleanly with FlowRow)
        if (labels.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                labels.forEach { lb ->
                    val lbName = lb.optString("name")
                    if (lbName.isNotBlank()) {
                        GhTagPill(lbName, p.buttons, p.buttonsInk.fg)
                    }
                }
            }
        }
    }
}

// ==================== INSTANT-OPEN DETAIL MODAL ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GitHubDetailModal(
    target: GitHubDetailTarget,
    controller: GitHubProjectsController,
    t: I18n,
    onDismiss: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current

    var loading by remember(target) { mutableStateOf(true) }
    var detail by remember(target) { mutableStateOf<JSONObject?>(null) }
    var errorMsg by remember(target) { mutableStateOf<String?>(null) }
    val expandedJobs = remember(target) { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(target) {
        loading = true
        errorMsg = null
        val res = controller.loadDetail(target.repoName, target.singularKind, target.summary)
        res.onSuccess { item ->
            detail = item
            if (target.singularKind == "action") {
                val jobs = item.optJSONArray("jobs").toObjectList()
                jobs.forEachIndexed { idx, job ->
                    val js = job.optString("status", job.optString("conclusion")).lowercase()
                    expandedJobs[idx] = js == "failure" || js == "in_progress"
                }
            }
        }.onFailure { err ->
            errorMsg = err.message ?: "Error"
        }
        loading = false
    }

    val activeObj = detail ?: target.summary
    val status = activeObj.optString("status", activeObj.optString("state")).lowercase()
    val number = activeObj.optLong("number", 0L)
    val rawTitle = activeObj.optString("title").ifBlank { activeObj.optString("name") }
    val dialogTitle = if (number > 0L) "#$number $rawTitle" else rawTitle.ifBlank { target.repoName }
    val url = activeObj.optString("url").ifBlank { activeObj.optString("htmlUrl") }

    UtaruModalDialog(
        title = dialogTitle,
        onDismiss = onDismiss,
        closeContentDescription = t(918),
        maxHeight = 660.dp,
        headerLeading = { GhStatusBadge(status, t) },
        footer = {
            if (url.startsWith("https://github.com/")) {
                UtaruActionButton(
                    accent = true,
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                    Text(t(1185), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            UtaruActionButton(
                onClick = onDismiss,
                modifier = if (url.startsWith("https://github.com/")) Modifier.weight(1f) else Modifier,
            ) {
                Text(t(918), style = MaterialTheme.typography.bodySmall)
            }
        },
    ) {
        when {
            loading -> {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = p.link)
                        Text(t(1206), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    }
                }
            }
            errorMsg != null -> {
                Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.error)
            }
            detail != null -> {
                val d = detail!!
                val metaParts = buildList {
                    add(target.repoName)
                    if (target.singularKind == "action") {
                        d.optString("name").takeIf { it.isNotBlank() }?.let(::add)
                        d.optString("branch").takeIf { it.isNotBlank() }?.let(::add)
                        d.optString("sha").takeIf { it.isNotBlank() }?.let(::add)
                        d.optString("event").takeIf { it.isNotBlank() }?.let(::add)
                        d.optString("actor").takeIf { it.isNotBlank() }?.let(::add)
                    } else {
                        d.optString("author").takeIf { it.isNotBlank() }?.let(::add)
                        if (target.singularKind == "pull") {
                            val head = d.optString("headRef")
                            val base = d.optString("baseRef")
                            if (head.isNotBlank() && base.isNotBlank()) add("$head → $base")
                            val adds = d.optInt("additions", 0)
                            val dels = d.optInt("deletions", 0)
                            val files = d.optInt("changedFiles", 0)
                            if (adds > 0 || dels > 0 || files > 0) add("+$adds / -$dels ($files)")
                        }
                    }
                    formatGitHubWhen(d.optString("createdAt")).takeIf { it.isNotBlank() }?.let(::add)
                }
                if (metaParts.isNotEmpty()) {
                    Text(metaParts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }

                val labels = d.optJSONArray("labels").toObjectList()
                if (labels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        labels.forEach { lb ->
                            val lbName = lb.optString("name")
                            if (lbName.isNotBlank()) GhTagPill(lbName, p.buttons, p.buttonsInk.fg)
                        }
                    }
                }

                if (target.singularKind == "action") {
                    val jobs = d.optJSONArray("jobs").toObjectList()
                    Text("${t(1203)} (${jobs.size})", style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    if (jobs.isEmpty()) {
                        Text(t(1205), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    } else {
                        jobs.forEachIndexed { idx, job ->
                            val jStatus = job.optString("status", job.optString("conclusion")).lowercase()
                            val steps = job.optJSONArray("steps").toObjectList()
                            val isOpen = expandedJobs[idx] == true
                            UtaruPanelCard(
                                backgroundColor = p.buttons.copy(alpha = 0.45f),
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedJobs[idx] = !isOpen }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        if (isOpen) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = winInk.muted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    UtaruStatusDot(ghStatusColor(jStatus, p), size = 8.dp)
                                    Text(
                                        job.optString("name"),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = winInk.fg,
                                        modifier = Modifier.weight(1f),
                                    )
                                    GhStatusBadge(jStatus, t)
                                }
                                if (isOpen && steps.isNotEmpty()) {
                                    UtaruDivider(alpha = 0.55f)
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        steps.forEach { st ->
                                            val sStat = st.optString("status", st.optString("conclusion")).lowercase()
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            ) {
                                                UtaruStatusDot(ghStatusColor(sStat, p), size = 6.dp)
                                                Text(
                                                    st.optString("name"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = winInk.muted,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val body = d.optString("body").trim()
                    val openUrl: (String, String) -> Unit = { link, _ ->
                        if (link.startsWith("https://") || link.startsWith("http://")) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri())) }
                        }
                    }
                    UtaruPanelCard(
                        backgroundColor = p.buttons.copy(alpha = 0.4f),
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(11.dp),
                    ) {
                        if (body.isNotEmpty()) {
                            MarkdownContent(
                                markdown = body,
                                textColor = winInk.fg,
                                onLinkClick = openUrl,
                                copiedLabel = t(43),
                            )
                        } else {
                            Text(t(1204), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                        }
                    }

                    val comments = d.optJSONArray("comments").toObjectList()
                    if (comments.isNotEmpty()) {
                        Text("${t(1202)} (${comments.size})", style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                        comments.forEach { c ->
                            UtaruPanelCard(
                                backgroundColor = p.buttons.copy(alpha = 0.4f),
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(11.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        c.optString("author"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.link,
                                    )
                                    val ct = formatGitHubWhen(c.optString("createdAt"))
                                    if (ct.isNotBlank()) {
                                        Text(ct, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                                    }
                                }
                                MarkdownContent(
                                    markdown = c.optString("body"),
                                    textColor = winInk.fg,
                                    onLinkClick = openUrl,
                                    copiedLabel = t(43),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== HELPERS & BADGES ====================

private enum class GhBadgeTone { NEUTRAL, WARN, DANGER }

private fun ghCountTone(kind: String, items: List<JSONObject>, ready: Boolean): GhBadgeTone {
    if (!ready) return GhBadgeTone.NEUTRAL
    return when (kind) {
        "actions" -> {
            val latest = items.maxByOrNull { parseIsoMillis(it.optString("createdAt").ifBlank { it.optString("updatedAt") }) }
            val st = latest?.optString("status", latest.optString("conclusion")).orEmpty().lowercase()
            if (st == "failure" || st == "failed") GhBadgeTone.DANGER else GhBadgeTone.NEUTRAL
        }
        "issues", "pulls" -> if (items.isNotEmpty()) GhBadgeTone.WARN else GhBadgeTone.NEUTRAL
        else -> GhBadgeTone.NEUTRAL
    }
}

@Composable
private fun GhCountBadge(text: String, tone: GhBadgeTone) {
    val p = LocalUtaruColors.current
    val (bg, fg) = when (tone) {
        GhBadgeTone.DANGER -> p.error.copy(alpha = 0.18f) to p.error
        GhBadgeTone.WARN -> p.warning.copy(alpha = 0.18f) to p.warning
        GhBadgeTone.NEUTRAL -> p.buttons to p.buttonsInk.fg
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg)
    }
}

@Composable
private fun GhTagPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, LocalUtaruColors.current.border.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
    }
}

@Composable
private fun GhStatusBadge(status: String, t: I18n) {
    val p = LocalUtaruColors.current
    val color = ghStatusColor(status, p)
    val label = ghStatusLabel(status, t)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        UtaruStatusDot(color, size = 6.dp)
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1)
    }
}

private fun ghStatusLabel(status: String, t: I18n): String = when (status.lowercase()) {
    "open" -> t(1190)
    "closed" -> t(1191)
    "merged" -> t(1192)
    "draft" -> t(1193)
    "success", "completed" -> t(1194)
    "failure", "failed" -> t(1195)
    "in_progress" -> t(1196)
    "cancelled" -> t(1197)
    "queued" -> t(1198)
    else -> status.ifBlank { "—" }
}

private fun ghStatusColor(status: String, p: UtaruPalette): Color = when (status.lowercase()) {
    "open", "success", "completed" -> p.success
    "merged" -> if (p.isDark) Color(0xFFC084FC) else Color(0xFF9333EA)
    "failed", "failure", "error" -> p.error
    "in_progress", "queued", "pending" -> p.warning
    "draft", "closed", "cancelled" -> p.windowInk.muted
    else -> p.windowInk.muted
}

private fun ghItemUniqueKey(kind: String, item: JSONObject): String {
    val id = item.optLong("id", 0L)
    if (id > 0L) return "$kind:$id"
    val num = item.optLong("number", 0L)
    if (num > 0L) return "$kind:#$num"
    return "$kind:${item.optString("title")}:${item.optString("createdAt")}"
}

private fun parseIsoMillis(iso: String?): Long {
    if (iso.isNullOrBlank()) return 0L
    return runCatching { Instant.parse(iso).toEpochMilli() }.getOrElse {
        runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).parse(iso)?.time ?: 0L
        }.getOrDefault(0L)
    }
}

private fun formatGitHubWhen(iso: String?): String {
    val ms = parseIsoMillis(iso)
    if (ms <= 0L) return ""
    return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()).format(Date(ms))
}

private val ghStatusOrder = mapOf(
    "issues" to mapOf("open" to 0, "closed" to 1),
    "pulls" to mapOf("open" to 0, "draft" to 1, "merged" to 2, "closed" to 3),
    "actions" to mapOf("in_progress" to 0, "queued" to 1, "failure" to 2, "success" to 3, "cancelled" to 4, "other" to 5),
)

private fun filterAndSortGitHubItems(
    items: List<JSONObject>,
    kind: String,
    statusFilter: String,
    sortBy: String,
): List<JSONObject> {
    val filtered = if (statusFilter == "all") {
        items
    } else {
        items.filter { it.optString("status", it.optString("state")).lowercase() == statusFilter }
    }
    return if (sortBy == "status") {
        val order = ghStatusOrder[kind].orEmpty()
        filtered.sortedWith(
            compareBy<JSONObject> { order[it.optString("status", it.optString("state")).lowercase()] ?: 99 }
                .thenByDescending { parseIsoMillis(it.optString("updatedAt").ifBlank { it.optString("createdAt") }) },
        )
    } else {
        filtered.sortedByDescending { parseIsoMillis(it.optString("updatedAt").ifBlank { it.optString("createdAt") }) }
    }
}
