package com.shivavashi.prana.widget

import android.content.Context
import android.util.JsonReader
import androidx.core.content.edit
import com.shivavashi.prana.R
import java.io.InputStreamReader
import kotlin.time.Clock

/**
 * Reads verses from the bundled `res/raw/gita_en.json` (an object keyed
 * "chapter-verse", each value holding `translation`, `explanation` and
 * `wordMeanings`), and remembers which verse is showing and when it was picked,
 * so the next pick differs and the refresh interval can be honoured.
 *
 * The file is about 1 MB, so it is streamed with [JsonReader] instead of being
 * loaded whole: one pass collects the keys, a second reads only the chosen verse.
 * Call it off the main thread.
 */
class SlokaRepository(private val context: Context, private val clock: Clock) {

    private val prefs = context.getSharedPreferences(GitaWidgetPrefs.NAME, Context.MODE_PRIVATE)

    /** Picks a random verse other than the last one shown, and records it as showing now. */
    fun nextSloka(): Sloka? {
        val key = SlokaPicker.pick(readKeys(), prefs.getString(KEY_LAST, null))
        val sloka = key?.let(::readSloka)
        if (sloka != null) {
            prefs.edit {
                putString(KEY_LAST, key)
                putLong(KEY_CHANGED_AT, clock.now().toEpochMilliseconds())
            }
        }
        return sloka
    }

    /** The verse showing now, or a new one if none has been shown yet. */
    fun currentSloka(): Sloka? = prefs.getString(KEY_LAST, null)?.let(::readSloka) ?: nextSloka()

    /** When the showing verse was picked, or `null` if that isn't known. */
    fun lastChangedMillis(): Long? = if (prefs.contains(KEY_CHANGED_AT)) prefs.getLong(KEY_CHANGED_AT, 0L) else null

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
        val fields = readFields(key).orEmpty()
        val translation = fields[FIELD_TRANSLATION]?.trim().orEmpty()
        return if (translation.isEmpty()) {
            null
        } else {
            Sloka(
                chapter = chapter,
                verse = verse,
                translation = translation,
                explanation = fields[FIELD_EXPLANATION]?.trim().orEmpty(),
                wordMeanings = fields[FIELD_WORD_MEANINGS]?.trim().orEmpty(),
            )
        }
    }

    /** Streams to the entry named [key] and returns its string fields, or `null` if there is no such entry. */
    private fun readFields(key: String): Map<String, String>? = reader().use { json ->
        var fields: Map<String, String>? = null
        json.beginObject()
        while (fields == null && json.hasNext()) {
            if (json.nextName() == key) fields = readObject(json) else json.skipValue()
        }
        fields
    }

    private fun readObject(json: JsonReader): Map<String, String> {
        val fields = HashMap<String, String>()
        json.beginObject()
        while (json.hasNext()) {
            val name = json.nextName()
            if (name in WANTED) fields[name] = json.nextString() else json.skipValue()
        }
        json.endObject()
        return fields
    }

    private fun reader(): JsonReader {
        val stream = context.resources.openRawResource(R.raw.gita_en)
        return JsonReader(InputStreamReader(stream, Charsets.UTF_8))
    }

    private companion object {
        const val KEY_LAST = "last_key"
        const val KEY_CHANGED_AT = "last_changed_at"
        const val VERSE_COUNT = 701
        const val FIELD_TRANSLATION = "translation"
        const val FIELD_EXPLANATION = "explanation"
        const val FIELD_WORD_MEANINGS = "wordMeanings"
        val WANTED = setOf(FIELD_TRANSLATION, FIELD_EXPLANATION, FIELD_WORD_MEANINGS)
    }
}
