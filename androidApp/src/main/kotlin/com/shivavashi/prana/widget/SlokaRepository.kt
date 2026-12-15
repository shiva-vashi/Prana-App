package com.shivavashi.prana.widget

import android.content.Context
import android.util.JsonReader
import androidx.core.content.edit
import com.shivavashi.prana.R
import java.io.InputStreamReader

/**
 * Reads verses from the bundled `res/raw/gita_en.json` (an object keyed
 * "chapter-verse", each value holding `translation`, `explanation` and
 * `wordMeanings`), and remembers the last verse shown so the next pick differs.
 *
 * The file is about 1 MB, so it is streamed with [JsonReader] instead of being
 * loaded whole: one pass collects the keys, a second reads only the chosen verse.
 */
class SlokaRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Picks a random verse other than the last one shown, and records it as shown. */
    fun nextSloka(): Sloka? {
        val key = SlokaPicker.pick(readKeys(), prefs.getString(KEY_LAST, null))
        val sloka = key?.let(::readSloka)
        if (sloka != null) prefs.edit { putString(KEY_LAST, key) }
        return sloka
    }

    private fun readKeys(): List<String> {
        val keys = ArrayList<String>(VERSE_COUNT)
        reader().use { json ->
            json.beginObject()
            while (json.hasNext()) {
                keys += json.nextName()
                json.skipValue()
            }
            json.endObject()
        }
        return keys
    }

    private fun readSloka(key: String): Sloka? {
        val (chapter, verse) = SlokaPicker.parseKey(key) ?: return null
        val translation = readTranslation(key)?.trim().orEmpty()
        return if (translation.isEmpty()) null else Sloka(chapter, verse, translation)
    }

    /** Streams to the entry named [key] and returns its `translation`, or `null` if there is none. */
    private fun readTranslation(key: String): String? = reader().use { json ->
        var translation: String? = null
        json.beginObject()
        while (translation == null && json.hasNext()) {
            if (json.nextName() == key) translation = readTranslationField(json) else json.skipValue()
        }
        translation
    }

    private fun readTranslationField(json: JsonReader): String? {
        var translation: String? = null
        json.beginObject()
        while (json.hasNext()) {
            if (json.nextName() == "translation") translation = json.nextString() else json.skipValue()
        }
        json.endObject()
        return translation
    }

    private fun reader(): JsonReader {
        val stream = context.resources.openRawResource(R.raw.gita_en)
        return JsonReader(InputStreamReader(stream, Charsets.UTF_8))
    }

    private companion object {
        const val PREFS = "gita_widget"
        const val KEY_LAST = "last_key"
        const val VERSE_COUNT = 701
    }
}
