package com.lilyly.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import org.json.JSONObject
import java.util.Locale

/** Visible and searchable language, deliberately separate from the values kept in logs. */
internal data class ObservationLanguage(
    val labels: Map<String,String> = emptyMap(),
    val searchWords: Map<String,String> = emptyMap(),
    val groupTitles: Map<String,String> = emptyMap()
) {
    fun label(canonical: String) = labels[canonical] ?: canonical
    fun title(catalog: String, group: TrackingGroup) = groupTitles["$catalog:${group.id}"] ?: group.title
    fun matches(canonical: String, query: String): Boolean =
        matchesObservation(canonical,query) ||
            ((canonical in labels || canonical in searchWords) &&
                matchesObservationText(label(canonical)+" "+searchWords[canonical].orEmpty(),query))
}

private val packTag=Regex("[A-Za-z0-9-]{2,64}")
internal fun observationLanguageTags(locale:Locale): List<String> =
    listOf(locale.stripExtensions().toLanguageTag(),locale.language)
        .map { it.lowercase(Locale.ROOT) }
        .filter { it!="und" && packTag.matches(it) }
        .distinct()

/** App-bundled dictionaries only. No fetching and no translation of care messages here. */
internal fun readObservationLanguage(raw:String):ObservationLanguage = runCatching {
    val data=JSONObject(raw)
    require(data.optInt("format")==1)
    val knownLabels=(cycleTrackingGroups+mindTrackingGroups).flatMap {it.choices}.toSet()
    val knownGroups=(cycleTrackingGroups.map {"cycle:${it.id}"}+mindTrackingGroups.map {"sanctuary:${it.id}"}).toSet()
    fun read(field:String,allowed:Set<String>):Map<String,String> {
        val part=data.optJSONObject(field) ?: return emptyMap()
        return part.keys().asSequence().mapNotNull { key ->
            val value=(part.opt(key) as? String)?.trim()?.takeIf {
                it.isNotEmpty() && it.length<=250 && it.none(Char::isISOControl)
            }
            if(key in allowed && value!=null) key to value else null
        }.toMap()
    }
    ObservationLanguage(read("labels",knownLabels),read("search",knownLabels),read("groupTitles",knownGroups))
}.getOrDefault(ObservationLanguage())

// UI fixtures may inject a test vocabulary. The production APK contains no such dictionary.
internal val LocalObservationLanguageOverride=staticCompositionLocalOf<ObservationLanguage?> {null}

@Composable
internal fun observationLanguage(): ObservationLanguage {
    LocalObservationLanguageOverride.current?.let { return it }
    val context=LocalContext.current
    val locales=LocalConfiguration.current.locales
    val locale=if(locales.isEmpty) Locale.getDefault() else locales[0]
    return remember(context,locale) {
        val directory="observation-languages"
        val bundled=runCatching { context.assets.list(directory).orEmpty().toSet() }.getOrDefault(emptySet())
        val file=observationLanguageTags(locale).map {"$it.json"}.firstOrNull {it in bundled}
        file?.let {
            runCatching {
                context.assets.open("$directory/$it").bufferedReader(Charsets.UTF_8).use { reader ->
                    readObservationLanguage(reader.readText())
                }
            }.getOrNull()
        } ?: ObservationLanguage()
    }
}
