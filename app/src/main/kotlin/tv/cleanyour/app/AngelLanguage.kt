package tv.cleanyour.app

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/** The product starts in Brazilian Portuguese; the original language selector remains available. */
object AngelLanguage {
    private const val FILE = "angel"
    private const val KEY = "angel_locale_v3"
    @JvmStatic fun code(base: Context): String =
        when (base.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "pt")) {
            "en" -> "en"
            "es" -> "es"
            else -> "pt"
        }
    @JvmStatic fun context(base: Context): Context {
        val locale = if (code(base) == "pt") Locale.forLanguageTag("pt-BR") else Locale.forLanguageTag(code(base))
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
    @JvmStatic fun save(base: Context, code: String) {
        if (code in setOf("pt", "es", "en")) base.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putString(KEY, code).apply()
    }
}
