package com.fahad.photojournal.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.fahad.photojournal.R

/** مسارات التنقّل في مكان واحد. */
object Routes {
    const val Journal = "journal"
    const val Calendar = "calendar"
    const val Map = "map"
    const val Stats = "stats"
    const val Settings = "settings"

    const val Editor = "editor?entryId={entryId}&tripId={tripId}"

    /** tripId: النطاق المفتوح وقت الإضافة، حتى تنتمي الذكرى للرحلة المعروضة. */
    fun editor(entryId: Long? = null, tripId: Long? = null): String =
        "editor?entryId=${entryId ?: 0L}&tripId=${tripId ?: 0L}"

    const val Detail = "detail/{entryId}"
    fun detail(entryId: Long): String = "detail/$entryId"

    /** اختيار موقع من الخريطة؛ الإحداثيات اختيارية لتوسيط الخريطة مبدئياً. */
    const val LocationPicker = "location_picker?lat={lat}&lng={lng}"
    fun locationPicker(latitude: Double?, longitude: Double?): String =
        "location_picker?lat=${latitude ?: Double.NaN}&lng=${longitude ?: Double.NaN}"
}

/** تبويبات الشريط السفلي (بحد أقصى خمسة كما في iOS). */
data class TabSpec(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

val AppTabs = listOf(
    TabSpec(Routes.Journal, R.string.tab_journal, Icons.Rounded.PhotoLibrary),
    TabSpec(Routes.Calendar, R.string.tab_calendar, Icons.Rounded.CalendarMonth),
    TabSpec(Routes.Map, R.string.tab_map, Icons.Rounded.Map),
    TabSpec(Routes.Stats, R.string.tab_stats, Icons.Rounded.Insights),
    TabSpec(Routes.Settings, R.string.tab_settings, Icons.Rounded.Settings),
)
