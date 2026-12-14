package com.fahad.photojournal.ui.export

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fahad.photojournal.R
import com.fahad.photojournal.data.export.ExportRunner
import com.fahad.photojournal.ui.components.GroupedDivider
import com.fahad.photojournal.ui.components.GroupedItem
import com.fahad.photojournal.ui.components.PillButton
import com.fahad.photojournal.ui.components.Pressable
import com.fahad.photojournal.ui.components.ToggleSwitch
import com.fahad.photojournal.ui.theme.PhotoTheme
import com.fahad.photojournal.ui.theme.PhotoType
import com.fahad.photojournal.ui.theme.Radius
import com.fahad.photojournal.ui.util.Dates
import com.fahad.photojournal.ui.util.monthTitle
import com.fahad.photojournal.ui.util.yearTitle
import android.widget.Toast

/**
 * ورقة التصدير: اختيار النطاق (رحلة / شهر / سنة)، ثم ما يُضمَّن،
 * ثم ملف HTML واحد يُفتح في أي متصفح ويُطبع كمجلة.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    onDismiss: () -> Unit,
    viewModel: ExportViewModel = hiltViewModel(),
) {
    val colors = PhotoTheme.colors
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    val createFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri -> uri?.let(viewModel::start) }

    LaunchedEffect(result) {
        when (val current = result) {
            null -> Unit
            is ExportRunner.Result.Done -> {
                Toast.makeText(context, R.string.export_done, Toast.LENGTH_LONG).show()
                viewModel.consume()
                onDismiss()
            }

            ExportRunner.Result.Failed -> {
                Toast.makeText(context, R.string.export_failed, Toast.LENGTH_LONG).show()
                viewModel.consume()
            }
        }
    }

    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 36.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(colors.hairline),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.export_title),
                style = PhotoType.sectionTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
            Text(
                text = pluralStringResource(R.plurals.entry_count, state.entries.size, state.entries.size) +
                    " · " + pluralStringResource(R.plurals.photo_count, state.photoCount, state.photoCount),
                style = PhotoType.footnote,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 4.dp, bottom = 14.dp),
            )

            // ---------- النطاق ----------
            ScopeSegmented(
                kind = state.kind,
                onSelect = viewModel::setKind,
            )

            Spacer(Modifier.height(12.dp))

            when (state.kind) {
                ScopeKind.TRIP -> {
                    val trip = state.trip
                    GroupedItem(
                        title = trip?.title ?: stringResource(R.string.export_empty),
                        subtitle = trip?.let { Dates.range(it.startDate, it.endDate) },
                        icon = Icons.Rounded.Luggage,
                        showChevron = true,
                        onClick = {
                            val next = state.trips.getOrNull(
                                (state.trips.indexOfFirst { it.id == state.tripId } + 1)
                                    .mod(if (state.trips.isEmpty()) 1 else state.trips.size),
                            )
                            viewModel.setTrip(next?.id)
                        },
                    )
                }

                ScopeKind.MONTH -> StepperRow(
                    label = Dates.monthTitle(state.month),
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth,
                )

                ScopeKind.YEAR -> StepperRow(
                    label = Dates.yearTitle(state.year),
                    onPrevious = viewModel::previousYear,
                    onNext = viewModel::nextYear,
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.export_include),
                style = PhotoType.caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )

            GroupedItem(
                title = stringResource(R.string.export_include_map),
                subtitle = stringResource(R.string.export_map_only_cities),
                icon = Icons.Rounded.Map,
                trailing = {
                    ToggleSwitch(checked = state.options.includeMap, onCheckedChange = { viewModel.toggleMap() })
                },
            )
            GroupedDivider()
            GroupedItem(
                title = stringResource(R.string.export_include_stats),
                icon = Icons.Rounded.Insights,
                trailing = {
                    ToggleSwitch(checked = state.options.includeStats, onCheckedChange = { viewModel.toggleStats() })
                },
            )
            GroupedDivider()
            GroupedItem(
                title = stringResource(R.string.export_include_notes),
                icon = Icons.AutoMirrored.Rounded.Notes,
                trailing = {
                    ToggleSwitch(checked = state.options.includeNotes, onCheckedChange = { viewModel.toggleNotes() })
                },
            )

            Spacer(Modifier.height(18.dp))
            PillButton(
                text = stringResource(if (running) R.string.export_building else R.string.export_action),
                onClick = { createFile.launch(viewModel.suggestedName()) },
                enabled = state.canExport && !running,
                modifier = Modifier.fillMaxWidth(),
                fillWidth = true,
            )
            if (!state.canExport) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.export_no_entries_hint),
                    style = PhotoType.footnote,
                    color = colors.textTertiary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** مبدّل ثلاثي للنطاق، بأسلوب شرائح الإعدادات. */
@Composable
private fun ScopeSegmented(kind: ScopeKind, onSelect: (ScopeKind) -> Unit) {
    val colors = PhotoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.field))
            .background(colors.fill)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        listOf(
            ScopeKind.TRIP to R.string.export_scope_trip,
            ScopeKind.MONTH to R.string.export_scope_month,
            ScopeKind.YEAR to R.string.export_scope_year,
        ).forEach { (option, label) ->
            val selected = kind == option
            Pressable(
                onClick = { onSelect(option) },
                shape = RoundedCornerShape(Radius.chip),
                pressedScale = 0.97f,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.chip))
                        .background(if (selected) colors.surface else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(label),
                        style = PhotoType.footnote,
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperRow(label: String, onPrevious: () -> Unit, onNext: () -> Unit) {
    val colors = PhotoTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.field))
            .background(colors.fill)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pressable(onClick = onPrevious, shape = CircleShape, pressedScale = 0.9f) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.export_prev),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            text = label,
            style = PhotoType.body,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Pressable(onClick = onNext, shape = CircleShape, pressedScale = 0.9f) {
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.export_next),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
