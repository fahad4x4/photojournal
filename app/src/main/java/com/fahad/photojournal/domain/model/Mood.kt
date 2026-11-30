package com.fahad.photojournal.domain.model

import androidx.annotation.StringRes
import com.fahad.photojournal.R

/**
 * المزاج: يُخزَّن باسمه (name) في قاعدة البيانات،
 * وترتيبه هنا هو ترتيب ظهوره في المنتقي.
 */
enum class Mood(@StringRes val labelRes: Int) {
    HAPPY(R.string.mood_happy),
    EXCITED(R.string.mood_excited),
    CALM(R.string.mood_calm),
    GRATEFUL(R.string.mood_grateful),
    TIRED(R.string.mood_tired),
    SAD(R.string.mood_sad),
}
