package com.cashu.me.Core

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import java.util.Locale

internal object BahaLocale {
    val persian: Locale = Locale.forLanguageTag("fa-IR")

    @Volatile
    private var application: Context? = null

    @Volatile
    private var activeLocale: Locale? = null

    @Volatile
    private var stringResources: Pair<Locale, Resources>? = null

    private const val Preferences = "baha_language"
    private const val Language = "language"

    fun initialize(context: Context) {
        application = context.applicationContext
        activeLocale = selected(context)
        stringResources = null
    }

    val current: Locale
        get() = activeLocale ?: Locale.getDefault()

    fun selected(context: Context): Locale {
        val language = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales?.get(0)?.language
        } else {
            context.getSharedPreferences(Preferences, Context.MODE_PRIVATE).getString(Language, null)
        }
        return if (language == "en") Locale.US else persian
    }

    fun select(activity: Activity, locale: Locale) {
        val needsRecreation = current != locale || activity.resources.configuration.locales[0] != locale
        if (selected(activity) != locale) persist(activity, locale)
        // The activity base context has an explicit locale. A platform locale
        // change can leave that override intact until the activity is rebuilt.
        if (needsRecreation) activity.recreate()
    }

    fun persist(context: Context, locale: Locale) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales = LocaleList(locale)
        } else {
            context.getSharedPreferences(Preferences, Context.MODE_PRIVATE)
                .edit().putString(Language, locale.language).apply()
        }
    }

    fun wrapActivity(context: Context): Context {
        val locale = selected(context)
        activeLocale = locale
        return wrap(context, locale)
    }

    private fun wrap(context: Context, locale: Locale): Context {
        val configuration = Configuration()
        configuration.setLocales(LocaleList(locale))
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }

    fun text(@StringRes id: Int, vararg arguments: Any): String {
        val context = checkNotNull(application)
        val locale = current
        val resources = stringResources?.takeIf { it.first == locale }?.second
            ?: wrap(context, locale).resources.also { stringResources = locale to it }
        return if (arguments.isEmpty()) resources.getString(id) else resources.getString(id, *arguments)
    }
}

internal fun bahaString(@StringRes id: Int, vararg arguments: Any): String =
    BahaLocale.text(id, *arguments)

internal fun String.localizedDigits(locale: Locale = BahaLocale.current): String {
    if (locale.language != "fa") return this
    return map { digit -> if (digit in '0'..'9') '۰' + (digit - '0') else digit }.joinToString("")
}
