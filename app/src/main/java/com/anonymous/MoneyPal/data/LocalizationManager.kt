package com.anonymous.MoneyPal.data

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class LocalizationManager(
    private val localeJsonLoader: (String) -> String?
) {
    constructor(context: Context) : this({ lang ->
        try {
            context.applicationContext.assets
                .open("locales/$lang.json")
                .bufferedReader()
                .use { it.readText() }
        } catch (_: Exception) {
            null
        }
    })

    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, JsonObject>()

    fun t(
        key: String,
        lang: String = "en",
        args: Map<String, String> = emptyMap()
    ): String {
        val raw = lookup(key, lang)
            ?: (if (lang != "en") lookup(key, "en") else null)
            ?: key
        if (args.isEmpty()) return raw
        var result = raw
        for ((k, v) in args) {
            result = result.replace("{{$k}}", v)
        }
        return result
    }

    fun todayLabel(lang: String): String = when (lang) {
        "id" -> "Hari Ini"
        "ja" -> "今日"
        "zh" -> "今天"
        "tl" -> "Ohin"
        "mm" -> "ယနေ့"
        "jv" -> "Dina Iki"
        "sn" -> "Dinten Ieu"
        else -> "Today"
    }

    companion object {
        fun localeForLanguage(lang: String): Locale = when (lang) {
            "id" -> Locale("id", "ID")
            "ja" -> Locale.JAPANESE
            "zh" -> Locale.SIMPLIFIED_CHINESE
            "jv" -> Locale("jv", "ID")
            "sn" -> Locale("su", "ID")
            "mm" -> Locale("my", "MM")
            "tl" -> Locale("tet", "TL")
            else -> Locale.ENGLISH
        }
    }

    private fun loadLocale(lang: String): JsonObject? {
        cache[lang]?.let { return it }
        val text = localeJsonLoader(lang) ?: return null
        val parsed = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: return null
        cache[lang] = parsed
        return parsed
    }

    private fun lookup(key: String, lang: String): String? {
        val root = loadLocale(lang) ?: return null
        // Check direct top-level key first (handles keys with spaces/punctuation)
        (root[key] as? JsonPrimitive)?.contentOrNull?.let { return it }

        val parts = key.split('.')
        var current: JsonElement = root
        for (part in parts) {
            val obj = current as? JsonObject ?: return null
            current = obj[part] ?: return null
        }
        return (current as? JsonPrimitive)?.contentOrNull
    }
}
