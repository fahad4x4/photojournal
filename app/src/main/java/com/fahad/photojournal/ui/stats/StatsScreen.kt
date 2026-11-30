package com.fahad.photojournal.ui.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.stats.EntryStats
import com.fahad.photojournal.ui.components.EmptyState
import com.fahad.photojournal.ui.components.LocalBottomSpace
import com.fahad.photojournal.ui.components.PhotoScreen
import com.fahad.photojournal.ui.components.TopBarHeight
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.theme.rememberSpring

/** الإحصائيات: أيام، سلاسل، توزيع مزاج، أماكن، ونشاط آخر ١٢ أسبوعاً. */
@Composable
fun StatsScreen(
    modifier: Modifier = Modifier,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val colors = PhotoTheme.colors
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomSpace = LocalBottomSpace.current

    val tripsViewModel: com.fahad.photojournal.ui.trips.TripsViewModel =
        androidx.hilt.navigation.compose.hiltViewModel()
    val tripCards by tripsViewModel.cards.collectAsStateWithLifecycle()
    val tripId by viewModel.tripId.collectAsStateWithLifecycle()

    PhotoScreen(
        title = stringResource(R.string.tab_stats),
        progress = 1f,
        modifier = modifier,
    ) {
        when (val current = stats) {
            null -> Box(Modifier.fillMaxSize())

            else -> if (current.isEmpty) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = topInset + TopBarHeight),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    EmptyState(
                        icon = Icons.Rounded.Insights,
                        title = stringResource(R.string.stats_empty_title),
                        body = stringResource(R.string.stats_empty_body),
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = topInset + TopBarHeight + 10.dp,
                        )
                        .padding(bottom = bottomSpace + 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    com.fahad.photojournal.ui.trips.ScopeBar(
                        tripId = tripId,
                        trips = tripCards.map { it.trip },
                        onSelect = viewModel::selectTrip,
                    )
                    Text(
                        text = stringResource(R.string.tab_stats),
                        style = PhotoType.largeTitle,
                        color = colors.textPrimary,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            value = current.recordedDays.toString(),
                            label = stringResource(R.string.stats_days),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = current.totalEntries.toString(),
                            label = stringResource(R.string.stats_entries),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            value = current.totalPhotos.toString(),
                            label = stringResource(R.string.stats_photos),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = current.distinctPlaces.toString(),
                            label = stringResource(R.string.stats_places),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            value = current.longestStreak.toString(),
                            label = stringResource(R.string.stats_longest_streak),
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            value = current.currentStreak.toString(),
                            label = stringResource(R.string.stats_current_streak),
                            highlight = current.currentStreak > 0,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    ActivityCard(counts = current.activity)

                    MoodCard(stats = current)

                    if (current.topPlaces.isNotEmpty()) {
                        PlacesCard(stats = current)
                    }
                }
            }
        }
    }
}

/** بطاقة رقم واحدة: القيمة كبيرة، والتسمية صغيرة. */
@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    highlight: Boolean = false,
) {
    val colors = PhotoTheme.colors
    Column(
        modifier
            .clip(RoundedCornerShape(Radius.card))
            .background(if (highlight) colors.primary.copy(alpha = 0.12f) else colors.surface)
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Text(
            text = value,
            style = PhotoType.number,
            color = if (highlight) colors.primary else colors.textPrimary,
        )
        Text(text = label, style = PhotoType.caption, color = colors.textSecondary)
        if (hint != null) {
            Text(text = hint, style = PhotoType.footnote, color = colors.textTertiary)
        }
    }
}

/** شبكة نشاط ١٢ أسبوعاً بألوان متدرّجة دافئة. */
@Composable
private fun ActivityCard(counts: List<Int>) {
    val colors = PhotoTheme.colors
    val max = remember(counts) { counts.maxOrNull()?.coerceAtLeast(1) ?: 1 }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    // 7 أعمدة (أيام الأسبوع) × ١٢ صفاً؛ نحسب حجم الخانة من عرض الشاشة
    val available = (screenWidth - 40.dp - 32.dp - 44.dp).value
    val cell = (available / 12f).coerceIn(12f, 26f).dp

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.card))
            .background(colors.surface)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.stats_activity_title),
            style = PhotoType.headline,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(12.dp))
        // الشبكة: ١٢ عموداً (أسبوع لكل عمود) × ٧ صفوف (أيام الأسبوع).
        // نُثبّت الاتجاه صراحةً حتى يكون الأحدث دائماً على اليمين كما في واجهات iOS العربية.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0 until 12).forEach { weekReversed ->
                val week = 11 - weekReversed
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0 until 7).forEach { day ->
                        val index = week * 7 + day
                        val count = counts.getOrElse(index) { 0 }
                        val ratio = count.toFloat() / max
                        Box(
                            Modifier
                                .size(cell)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (count == 0) {
                                        colors.fill
                                    } else {
                                        colors.primary.copy(alpha = 0.22f + 0.72f * ratio)
                                    },
                                ),
                        )
                    }
                }
            }
        }
        }
    }
}

/** توزيع المزاج بأشرطة أفقية، كل شريط بلون مزاجه. */
@Composable
private fun MoodCard(stats: EntryStats) {
    val colors = PhotoTheme.colors
    val total = stats.moodCounts.sumOf { it.second }.coerceAtLeast(1)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.card))
            .background(colors.surface)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.stats_moods_title),
            style = PhotoType.headline,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(12.dp))
        stats.moodCounts.forEach { (mood, count) ->
            val accent = colors.moodColor(mood)
            val fraction by animateFloatAsState(
                targetValue = count.toFloat() / total,
                animationSpec = rememberSpring(0.45f),
                label = "mood-bar",
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = stringResource(mood.labelRes),
                    style = PhotoType.footnote,
                    color = colors.textSecondary,
                    modifier = Modifier.width(52.dp),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(colors.fill),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(fraction)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = count.toString(),
                    style = PhotoType.footnote,
                    color = colors.textTertiary,
                )
            }
        }
    }
}

@Composable
private fun PlacesCard(stats: EntryStats) {
    val colors = PhotoTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.card))
            .background(colors.surface)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.stats_top_places),
            style = PhotoType.headline,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(8.dp))
        stats.topPlaces.forEach { (place, count) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = place,
                    style = PhotoType.bodySecondary,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = count.toString(),
                    style = PhotoType.footnote,
                    color = colors.textTertiary,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}
