package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import java.util.Locale

class I18n(
    private val english: Map<Int, String>,
    private val active: Map<Int, String>,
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

    companion object {
        fun parseCatalog(raw: String): Map<Int, String> {
            val text = raw.removePrefix("\uFEFF")
            val map = LinkedHashMap<Int, String>()
            for (line in text.lineSequence()) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(";") || trimmed.startsWith("#")) continue
                val firstEq = trimmed.indexOf('=')
                if (firstEq <= 0) continue
                val id = trimmed.substring(0, firstEq).trim().toIntOrNull() ?: continue
                val rest = trimmed.substring(firstEq + 1)
                val secondEq = rest.indexOf('=')
                val value = (if (secondEq >= 0) rest.substring(secondEq + 1) else rest).trim()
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
            return I18n(en, active)
        }
    }
}
