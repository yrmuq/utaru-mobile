package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import java.util.Locale

class I18n(
    private val english: Map<Int, String>,
    private val active: Map<Int, String>,
    val code: String = "en",
) {
    operator fun invoke(id: Int, vararg args: Pair<String, Any?>): String {
        val template = active[id]?.takeIf { it.isNotBlank() } ?: english[id] ?: return ""
        if (args.isEmpty()) return template
        var out = template
        for ((key, value) in args) {
            out = out.replace("{$key}", value?.toString().orEmpty())
        }
        return out
    }

    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> invoke(72, "hours" to hours, "minutes" to mins)
            mins > 0L -> if (secs > 0L) "${invoke(73, "minutes" to mins)} ${invoke(1328, "seconds" to secs)}" else invoke(73, "minutes" to mins)
            else -> invoke(1328, "seconds" to secs)
        }
    }

    fun formatResetCountdown(resetAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diffMin = ((resetAtMs - nowMs) / 60_000L).coerceAtLeast(0L)
        val days = diffMin / (60L * 24L)
        val hours = (diffMin % (60L * 24L)) / 60L
        val mins = diffMin % 60L
        return when {
            days > 0L -> invoke(71, "days" to days, "hours" to hours)
            hours > 0L -> invoke(72, "hours" to hours, "minutes" to mins)
            else -> invoke(73, "minutes" to mins.coerceAtLeast(1L))
        }
    }

    fun usageReason(issue: String) = invoke(when (issue) {
        "network" -> 1682
        "flags" -> 265
        "auth", "setup" -> 268
        "rate-limit" -> 269
        "service" -> 270
        "no-quota" -> 271
        "invalid-response" -> 272
        else -> 267
    })

    fun usageErrorText(usage: UsageSnapshot): String {
        val issue = usage.issue?.takeIf { it.isNotBlank() } ?: return ""
        return listOfNotNull(issue, usageReason(issue), usage.detail?.takeIf { it.isNotBlank() }).joinToString("\n")
    }

    fun localizeMode(option: SelectOption): String {
        val key = when (option.id.lowercase(Locale.ROOT)) {
            "ask", "default", "on-request" -> 501
            "auto-review", "auto" -> 502
            "never", "unrestricted" -> 503
            "accept-edits", "acceptedits", "auto-edit", "edits" -> 538
            "plan" -> 539
            "turbo" -> 693
            "read-only" -> 31
            else -> null
        }
        return key?.let { invoke(it) }?.takeIf { it.isNotBlank() } ?: option.label.ifBlank { option.id }
    }

    fun localizeEffort(id: String): String = when (id.lowercase(Locale.ROOT)) {
        "none" -> invoke(400)
        "minimal" -> invoke(401)
        "low" -> invoke(402)
        "medium" -> invoke(403)
        "high" -> invoke(404)
        "xhigh" -> invoke(405)
        "max" -> invoke(406)
        "ultra" -> invoke(407)
        "persistent" -> invoke(1675)
        else -> id
    }

    fun localizePhase(phase: ChatPhase?): String {
        if (phase == null) return ""
        val kind = phase.kind.lowercase(Locale.ROOT).trim()
        val detail = phase.title.trim()
        if (kind == "mcp") {
            if (detail.isEmpty()) return invoke(1250)
            return when (detail.lowercase(Locale.ROOT)) {
                "working" -> invoke(378)
                "waiting for input" -> invoke(1326)
                else -> detail.take(56)
            }
        }
        if (kind == "tool" || kind == "command") {
            localizeToolDetail(detail)?.let { return it }
            val base = invoke(if (kind == "command") 1316 else 1250)
            if (detail.isEmpty()) return base
            if (kind == "command") {
                val cmd = detail.replace(Regex("""^(?:[\w./-]+/)?(?:bash|zsh|sh)\s+-[il]*c\s+["']?"""), "").trimStart()
                val exe = Regex("""^[\w./+-]+(?=\s|$)""").find(cmd)?.value?.substringAfterLast('/')
                localizeToolDetail(exe.orEmpty())?.let { return it }
                return if (!exe.isNullOrBlank()) "$base · ${exe.take(28)}" else base
            }
            // Avoid leaking raw English camelCase/snake_case tool identifiers in Russian UI
            val isRawAsciiIdent = detail.matches(Regex("""^[A-Za-z][A-Za-z0-9_.:/-]*$"""))
            return if (code == "ru" && isRawAsciiIdent) base else "$base · ${detail.take(36)}"
        }
        val label = when (kind) {
            "thinking" -> invoke(1249)
            "responding", "writing" -> invoke(1251)
            "retry", "retrying" -> if (code == "ru") "Повтор запроса…" else "Retrying request…"
            "agents", "subagents", "coordinating" -> invoke(1318)
            "offline" -> invoke(1319)
            "reconnecting" -> invoke(1320)
            "recovering" -> if (code == "ru") "Восстанавливаю сессию…" else "Recovering session…"
            "silent", "stalled" -> if (code == "ru") "Модель ещё думает…" else "Still thinking…"
            "stopping" -> invoke(1323)
            "error" -> invoke(1324)
            "quota" -> invoke(1325)
            "waiting", "approval" -> invoke(1326)
            "connecting" -> invoke(1327)
            "sending" -> invoke(1334)
            "working" -> invoke(378)
            else -> ""
        }
        if (label.isEmpty()) return invoke(378)
        return if (kind == "quota" && detail.isNotEmpty()) "$label · ${detail.take(36)}" else label
    }

    private fun localizeToolDetail(raw: String): String? {
        val norm = raw.trim().lowercase(Locale.ROOT).replace(Regex("[\\s-]+"), "_")
        if (norm.isEmpty()) return null
        val id = when (norm) {
            "read", "read_file", "view_file", "cat", "head", "tail" -> 357
            "search", "websearch", "web_search", "search_web", "grep", "rg", "find", "grep_search", "find_by_name" -> 358
            "list", "listfiles", "list_files", "list_dir", "ls" -> 359
            "edit", "write", "edit_file", "write_file", "write_to_file", "apply_patch", "replace_file_content", "multi_replace_file_content" -> 360
            "delete", "remove", "rm" -> 361
            "move", "mv", "rename" -> 362
            "fetch", "curl", "wget", "read_url_content" -> 363
            "contextcompaction", "context_compaction", "compact" -> 364
            "imageview", "image_view", "imagegeneration", "image_generation", "generate_image" -> 365
            "git" -> 366
            "pytest", "test", "tests" -> 367
            "make", "build", "gradle", "gradlew" -> 368
            "execute", "run_command", "shell", "bash", "sh", "zsh" -> 1316
            "think", "thought", "reasoning" -> 1249
            "other", "tool", "mcp" -> 1250
            else -> null
        } ?: return null
        return invoke(id).takeIf { it.isNotBlank() }
    }

    companion object {
        private val linePattern = Regex("""^(\d+)\s*=\s*(.*)$""")

        fun parseCatalog(raw: String): Map<Int, String> {
            val text = raw.removePrefix("\uFEFF")
            val map = LinkedHashMap<Int, String>()
            for (line in text.lineSequence()) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(";") || trimmed.startsWith("#")) continue
                val match = linePattern.matchEntire(trimmed) ?: continue
                val id = match.groupValues[1].toIntOrNull() ?: continue
                val rest = match.groupValues[2]
                // Format is: <id> = <English original> = <translated text>
                val sepIdx = rest.indexOf(" = ")
                val value = if (sepIdx >= 0) {
                    rest.substring(sepIdx + 3).trim()
                } else {
                    val eqIdx = rest.indexOf('=')
                    if (eqIdx >= 0) rest.substring(eqIdx + 1).trim() else rest.trim()
                }
                if (value.isNotEmpty()) map[id] = value
            }
            return map
        }

        fun resolveLanguage(preference: String, systemLocale: Locale = Locale.getDefault()): String {
            return when (preference.lowercase(Locale.ROOT)) {
                "ru" -> "ru"
                "en" -> "en"
                else -> if (systemLocale.language.lowercase(Locale.ROOT).startsWith("ru")) "ru" else "en"
            }
        }

        fun load(context: Context, preference: String): I18n {
            val enText = runCatching {
                context.assets.open("English.ini").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("")
            val en = parseCatalog(enText)
            val resolved = resolveLanguage(preference)
            val active = if (resolved == "ru") {
                runCatching {
                    context.assets.open("Russian.ini").bufferedReader(Charsets.UTF_8).use { it.readText() }
                }.map(::parseCatalog).getOrDefault(en)
            } else {
                en
            }
            return I18n(en, active, resolved)
        }
    }
}
