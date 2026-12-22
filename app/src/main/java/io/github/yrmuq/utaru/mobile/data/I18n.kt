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

    fun localizeEffort(id: String): String = when (id.lowercase(Locale.ROOT)) {
        "none" -> invoke(400)
        "minimal" -> invoke(401)
        "low" -> invoke(402)
        "medium" -> invoke(403)
        "high" -> invoke(404)
        "xhigh" -> invoke(405)
        "max" -> invoke(406)
        "ultra" -> invoke(407)
        else -> id
    }

    fun localizeSummary(id: String): String = when (id.lowercase(Locale.ROOT)) {
        "auto" -> invoke(1221)
        "concise" -> invoke(1222)
        "detailed" -> invoke(1223)
        "none" -> invoke(1224)
        else -> id
    }

    fun localizePhase(phase: ChatPhase?): String {
        if (phase == null) return ""
        if (phase.title.isNotBlank()) return phase.title
        if (phase.label.isNotBlank()) return phase.label
        return when (phase.kind.lowercase(Locale.ROOT)) {
            "thinking" -> invoke(1249)
            "tool", "command" -> invoke(1316)
            "responding", "writing" -> invoke(1251)
            "retrying" -> invoke(1317)
            "subagents", "coordinating" -> invoke(1318)
            "recovering" -> invoke(1321)
            "stalled" -> invoke(1322)
            "stopping" -> invoke(1323)
            "waiting", "approval" -> invoke(1326)
            "connecting" -> invoke(1327)
            "sending" -> invoke(1334)
            "working" -> invoke(378)
            else -> phase.kind
        }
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
