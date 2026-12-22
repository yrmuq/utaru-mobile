package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import org.json.JSONObject

data class DevMetricDef(
    val key: String,
    val groupRu: String,
    val groupEn: String,
    val labelRu: String,
    val labelEn: String,
    val unit: String, // "sp" or "dp"
    val defaultValue: Int,
    val minValue: Int,
    val maxValue: Int,
    val get: (DevMetrics) -> Int,
)

@Immutable
data class DevMetrics(
    // TopBar
    val topBarHeight: Int = 54,
    val topBarLogo: Int = 36,
    val topBarBrandText: Int = 18,
    val topBarToggleBtn: Int = 38,
    val topBarQuotaAvatar: Int = 22,
    val topBarQuotaName: Int = 13,
    val topBarQuotaText: Int = 12,
    // Sidebar
    val sidebarHeaderTitle: Int = 18,
    val sidebarHeaderIcon: Int = 22,
    val sidebarAccountAvatar: Int = 26,
    val sidebarAccountText: Int = 16,
    val sidebarProjectText: Int = 15,
    val sidebarChatText: Int = 15,
    val sidebarRowIcon: Int = 20,
    val sidebarBotAvatar: Int = 34,
    val sidebarBotText: Int = 15,
    val sidebarFooterText: Int = 14,
    // Chat
    val chatCapsuleText: Int = 14,
    val chatCapsuleAvatar: Int = 22,
    val chatCapsuleIcon: Int = 21,
    val chatBodyText: Int = 15,
    val chatCodeText: Int = 13,
    val chatMetaText: Int = 13,
    val chatOverlayText: Int = 13,
    val chatJumpBtn: Int = 40,
    val chatImageHeight: Int = 260,
    // Composer (already enlarged earlier — preserved as defaults)
    val composerInputText: Int = 15,
    val composerIcon: Int = 24,
    val composerModelText: Int = 14,
    val composerSendBtn: Int = 38,
    // General UI typography, icons & buttons
    val uiTitleLarge: Int = 20,
    val uiTitleMedium: Int = 17,
    val uiTitleSmall: Int = 15,
    val uiBodyLarge: Int = 16,
    val uiBodyMedium: Int = 15,
    val uiBodySmall: Int = 14,
    val uiLabelText: Int = 12,
    val uiControlIcon: Int = 20,
    val uiIconBtnTouch: Int = 36,
    val uiButtonPadV: Int = 10,
) {
    fun isModified(key: String): Boolean {
        val def = Definitions.firstOrNull { it.key == key } ?: return false
        return def.get(this) != def.defaultValue
    }

    fun modifiedCount(): Int = Definitions.count { it.get(this) != it.defaultValue }

    fun withValue(key: String, raw: Int): DevMetrics {
        val def = Definitions.firstOrNull { it.key == key } ?: return this
        val v = raw.coerceIn(def.minValue, def.maxValue)
        return when (key) {
            "topBarHeight" -> copy(topBarHeight = v)
            "topBarLogo" -> copy(topBarLogo = v)
            "topBarBrandText" -> copy(topBarBrandText = v)
            "topBarToggleBtn" -> copy(topBarToggleBtn = v)
            "topBarQuotaAvatar" -> copy(topBarQuotaAvatar = v)
            "topBarQuotaName" -> copy(topBarQuotaName = v)
            "topBarQuotaText" -> copy(topBarQuotaText = v)
            "sidebarHeaderTitle" -> copy(sidebarHeaderTitle = v)
            "sidebarHeaderIcon" -> copy(sidebarHeaderIcon = v)
            "sidebarAccountAvatar" -> copy(sidebarAccountAvatar = v)
            "sidebarAccountText" -> copy(sidebarAccountText = v)
            "sidebarProjectText" -> copy(sidebarProjectText = v)
            "sidebarChatText" -> copy(sidebarChatText = v)
            "sidebarRowIcon" -> copy(sidebarRowIcon = v)
            "sidebarBotAvatar" -> copy(sidebarBotAvatar = v)
            "sidebarBotText" -> copy(sidebarBotText = v)
            "sidebarFooterText" -> copy(sidebarFooterText = v)
            "chatCapsuleText" -> copy(chatCapsuleText = v)
            "chatCapsuleAvatar" -> copy(chatCapsuleAvatar = v)
            "chatCapsuleIcon" -> copy(chatCapsuleIcon = v)
            "chatBodyText" -> copy(chatBodyText = v)
            "chatCodeText" -> copy(chatCodeText = v)
            "chatMetaText" -> copy(chatMetaText = v)
            "chatOverlayText" -> copy(chatOverlayText = v)
            "chatJumpBtn" -> copy(chatJumpBtn = v)
            "chatImageHeight" -> copy(chatImageHeight = v)
            "composerInputText" -> copy(composerInputText = v)
            "composerIcon" -> copy(composerIcon = v)
            "composerModelText" -> copy(composerModelText = v)
            "composerSendBtn" -> copy(composerSendBtn = v)
            "uiTitleLarge" -> copy(uiTitleLarge = v)
            "uiTitleMedium" -> copy(uiTitleMedium = v)
            "uiTitleSmall" -> copy(uiTitleSmall = v)
            "uiBodyLarge" -> copy(uiBodyLarge = v)
            "uiBodyMedium" -> copy(uiBodyMedium = v)
            "uiBodySmall" -> copy(uiBodySmall = v)
            "uiLabelText" -> copy(uiLabelText = v)
            "uiControlIcon" -> copy(uiControlIcon = v)
            "uiIconBtnTouch" -> copy(uiIconBtnTouch = v)
            "uiButtonPadV" -> copy(uiButtonPadV = v)
            else -> this
        }
    }

    fun toStorageJson(): String {
        val obj = JSONObject()
        Definitions.forEach { def ->
            val cur = def.get(this)
            if (cur != def.defaultValue) obj.put(def.key, cur)
        }
        return obj.toString()
    }

    fun toExportJson(): String {
        val changed = JSONObject()
        val all = JSONObject()
        Definitions.forEach { def ->
            val cur = def.get(this)
            all.put(def.key, cur)
            if (cur != def.defaultValue) changed.put(def.key, cur)
        }
        return JSONObject()
            .put("changed", changed)
            .put("all", all)
            .toString(2)
    }

    companion object {
        val Defaults = DevMetrics()

        val Definitions: List<DevMetricDef> = listOf(
            // TopBar
            DevMetricDef("topBarHeight", "Верхняя панель", "Top bar", "Высота верхней панели", "Top bar height", "dp", Defaults.topBarHeight, 36, 96) { it.topBarHeight },
            DevMetricDef("topBarLogo", "Верхняя панель", "Top bar", "Логотип Utaru", "Utaru logo", "dp", Defaults.topBarLogo, 20, 64) { it.topBarLogo },
            DevMetricDef("topBarBrandText", "Верхняя панель", "Top bar", "Надпись Utaru", "Utaru brand label", "sp", Defaults.topBarBrandText, 12, 30) { it.topBarBrandText },
            DevMetricDef("topBarToggleBtn", "Верхняя панель", "Top bar", "Кнопка сайдбара", "Sidebar toggle button", "dp", Defaults.topBarToggleBtn, 26, 60) { it.topBarToggleBtn },
            DevMetricDef("topBarQuotaAvatar", "Верхняя панель", "Top bar", "Аватар в квотах", "Quota card avatar", "dp", Defaults.topBarQuotaAvatar, 14, 42) { it.topBarQuotaAvatar },
            DevMetricDef("topBarQuotaName", "Верхняя панель", "Top bar", "Имя аккаунта в квотах", "Quota account name", "sp", Defaults.topBarQuotaName, 9, 22) { it.topBarQuotaName },
            DevMetricDef("topBarQuotaText", "Верхняя панель", "Top bar", "Цифры и подписи квот", "Quota numbers & labels", "sp", Defaults.topBarQuotaText, 8, 20) { it.topBarQuotaText },

            // Sidebar
            DevMetricDef("sidebarHeaderTitle", "Боковая панель", "Sidebar", "Заголовок режима (Чаты/Боты/GitHub)", "Mode title (Chats/Bots/GitHub)", "sp", Defaults.sidebarHeaderTitle, 12, 28) { it.sidebarHeaderTitle },
            DevMetricDef("sidebarHeaderIcon", "Боковая панель", "Sidebar", "Значки шапки сайдбара", "Sidebar header icons", "dp", Defaults.sidebarHeaderIcon, 14, 34) { it.sidebarHeaderIcon },
            DevMetricDef("sidebarAccountAvatar", "Боковая панель", "Sidebar", "Аватар аккаунта в списке", "Account avatar", "dp", Defaults.sidebarAccountAvatar, 16, 48) { it.sidebarAccountAvatar },
            DevMetricDef("sidebarAccountText", "Боковая панель", "Sidebar", "Название аккаунта / группы", "Account / group title", "sp", Defaults.sidebarAccountText, 11, 26) { it.sidebarAccountText },
            DevMetricDef("sidebarProjectText", "Боковая панель", "Sidebar", "Название проекта", "Project title", "sp", Defaults.sidebarProjectText, 11, 24) { it.sidebarProjectText },
            DevMetricDef("sidebarChatText", "Боковая панель", "Sidebar", "Название чата в списке", "Chat row title", "sp", Defaults.sidebarChatText, 11, 24) { it.sidebarChatText },
            DevMetricDef("sidebarRowIcon", "Боковая панель", "Sidebar", "Значки в строках дерева", "Tree row icons", "dp", Defaults.sidebarRowIcon, 12, 32) { it.sidebarRowIcon },
            DevMetricDef("sidebarBotAvatar", "Боковая панель", "Sidebar", "Портрет бота в списке", "Bot portrait", "dp", Defaults.sidebarBotAvatar, 20, 64) { it.sidebarBotAvatar },
            DevMetricDef("sidebarBotText", "Боковая панель", "Sidebar", "Название бота", "Bot name", "sp", Defaults.sidebarBotText, 11, 24) { it.sidebarBotText },
            DevMetricDef("sidebarFooterText", "Боковая панель", "Sidebar", "Подвал (Настройки и версии CLI)", "Footer (Settings & CLI versions)", "sp", Defaults.sidebarFooterText, 10, 22) { it.sidebarFooterText },

            // Chat
            DevMetricDef("chatCapsuleText", "Чат", "Chat", "Плавающая шапка чата — текст", "Floating header text", "sp", Defaults.chatCapsuleText, 10, 22) { it.chatCapsuleText },
            DevMetricDef("chatCapsuleAvatar", "Чат", "Chat", "Плавающая шапка чата — аватар", "Floating header avatar", "dp", Defaults.chatCapsuleAvatar, 14, 38) { it.chatCapsuleAvatar },
            DevMetricDef("chatCapsuleIcon", "Чат", "Chat", "Плавающая шапка чата — значки", "Floating header icons", "dp", Defaults.chatCapsuleIcon, 14, 34) { it.chatCapsuleIcon },
            DevMetricDef("chatBodyText", "Чат", "Chat", "Текст сообщений чата", "Chat message text", "sp", Defaults.chatBodyText, 10, 26) { it.chatBodyText },
            DevMetricDef("chatCodeText", "Чат", "Chat", "Код и рабочие блоки", "Code & work blocks", "sp", Defaults.chatCodeText, 9, 22) { it.chatCodeText },
            DevMetricDef("chatMetaText", "Чат", "Chat", "Метаданные и время в чате", "Chat metadata & timestamps", "sp", Defaults.chatMetaText, 9, 20) { it.chatMetaText },
            DevMetricDef("chatOverlayText", "Чат", "Chat", "Полоса статуса и таймера", "Status & timer bar text", "sp", Defaults.chatOverlayText, 9, 20) { it.chatOverlayText },
            DevMetricDef("chatJumpBtn", "Чат", "Chat", "Кнопка стрелки вниз", "Scroll-to-bottom button", "dp", Defaults.chatJumpBtn, 26, 58) { it.chatJumpBtn },
            DevMetricDef("chatImageHeight", "Чат", "Chat", "Макс. высота картинок в чате", "Max chat image height", "dp", Defaults.chatImageHeight, 120, 520) { it.chatImageHeight },

            // Composer
            DevMetricDef("composerInputText", "Панель ввода", "Composer", "Текст в поле ввода", "Input field text", "sp", Defaults.composerInputText, 11, 26) { it.composerInputText },
            DevMetricDef("composerIcon", "Панель ввода", "Composer", "Значки (+, часы, щиток)", "Toolbar icons (+, clock, shield)", "dp", Defaults.composerIcon, 16, 36) { it.composerIcon },
            DevMetricDef("composerModelText", "Панель ввода", "Composer", "Подпись модели и чипов", "Model & chip labels", "sp", Defaults.composerModelText, 10, 22) { it.composerModelText },
            DevMetricDef("composerSendBtn", "Панель ввода", "Composer", "Кнопка отправки / микрофона", "Send / Mic button", "dp", Defaults.composerSendBtn, 28, 56) { it.composerSendBtn },

            // General UI
            DevMetricDef("uiTitleLarge", "Общий интерфейс", "General UI", "Заголовки экранов и настроек", "Screen & settings titles", "sp", Defaults.uiTitleLarge, 14, 30) { it.uiTitleLarge },
            DevMetricDef("uiTitleMedium", "Общий интерфейс", "General UI", "Заголовки разделов и вкладок", "Section & tab titles", "sp", Defaults.uiTitleMedium, 12, 26) { it.uiTitleMedium },
            DevMetricDef("uiTitleSmall", "Общий интерфейс", "General UI", "Подзаголовки и карточки", "Subtitles & card titles", "sp", Defaults.uiTitleSmall, 11, 24) { it.uiTitleSmall },
            DevMetricDef("uiBodyLarge", "Общий интерфейс", "General UI", "Крупный текст", "Large body text", "sp", Defaults.uiBodyLarge, 11, 24) { it.uiBodyLarge },
            DevMetricDef("uiBodyMedium", "Общий интерфейс", "General UI", "Основной текст и поля ввода", "Body text & inputs", "sp", Defaults.uiBodyMedium, 11, 24) { it.uiBodyMedium },
            DevMetricDef("uiBodySmall", "Общий интерфейс", "General UI", "Текст списков и кнопок", "List & button text", "sp", Defaults.uiBodySmall, 10, 22) { it.uiBodySmall },
            DevMetricDef("uiLabelText", "Общий интерфейс", "General UI", "Мелкие подписи и бейджи", "Captions & badges", "sp", Defaults.uiLabelText, 9, 20) { it.uiLabelText },
            DevMetricDef("uiControlIcon", "Общий интерфейс", "General UI", "Значки в настройках и окнах", "Settings & modal icons", "dp", Defaults.uiControlIcon, 14, 34) { it.uiControlIcon },
            DevMetricDef("uiIconBtnTouch", "Общий интерфейс", "General UI", "Область нажатия кнопок-значков", "Icon button touch target", "dp", Defaults.uiIconBtnTouch, 24, 56) { it.uiIconBtnTouch },
            DevMetricDef("uiButtonPadV", "Общий интерфейс", "General UI", "Вертикальный отступ кнопок", "Button vertical padding", "dp", Defaults.uiButtonPadV, 4, 20) { it.uiButtonPadV },
        )

        fun fromStorageJson(raw: String?): DevMetrics {
            if (raw.isNullOrBlank()) return Defaults
            return runCatching {
                val obj = JSONObject(raw)
                var acc = Defaults
                Definitions.forEach { def ->
                    if (obj.has(def.key)) {
                        acc = acc.withValue(def.key, obj.optInt(def.key, def.defaultValue))
                    }
                }
                acc
            }.getOrDefault(Defaults)
        }
    }
}

val LocalUtaruMetrics = staticCompositionLocalOf { DevMetrics.Defaults }
