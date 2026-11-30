package com.fahad.photojournal.data.local

import androidx.room.TypeConverter
import com.fahad.photojournal.domain.model.Mood

/** تحويلات بسيطة: قائمة المسارات كنص، والمزاج باسمه. */
class Converters {

    @TypeConverter
    fun pathsToString(paths: List<String>?): String = paths.orEmpty().joinToString(SEPARATOR)

    @TypeConverter
    fun stringToPaths(value: String?): List<String> =
        value?.takeIf { it.isNotBlank() }?.split(SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()

    @TypeConverter
    fun moodToString(mood: Mood?): String = (mood ?: Mood.CALM).name

    @TypeConverter
    fun stringToMood(value: String?): Mood =
        Mood.entries.firstOrNull { it.name == value } ?: Mood.CALM

    private companion object {
        // المسارات لا تحتوي أسطراً جديدة، فالفاصل آمن.
        const val SEPARATOR = "\n"
    }
}
