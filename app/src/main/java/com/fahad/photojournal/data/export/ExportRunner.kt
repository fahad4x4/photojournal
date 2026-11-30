package com.fahad.photojournal.data.export

import android.content.Context
import android.net.Uri
import com.fahad.photojournal.domain.model.Entry
import com.fahad.photojournal.domain.model.Trip
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ينفّذ بناء المجلة خارج نطاق الشاشة:
 * منتقي الملفات يُخرج التطبيق من التركيب، وبناء مجلة بمئة صورة يستغرق ثوانيَ —
 * لو أُلغي في منتصفه لخرج الملف ناقصاً.
 */
@Singleton
class ExportRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val builder: MagazineBuilder,
) {
    sealed interface Result {
        data class Done(val uri: Uri) : Result
        data object Failed : Result
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running

    private val _result = MutableStateFlow<Result?>(null)
    val result: StateFlow<Result?> = _result

    fun export(
        target: Uri,
        entries: List<Entry>,
        exportScope: ExportScope,
        trip: Trip?,
        options: ExportOptions,
    ) = scope.launch {
        _running.value = true
        runCatching {
            val html = builder.build(entries, exportScope, trip, options)
            context.contentResolver.openOutputStream(target)?.use { stream ->
                stream.write(html.toByteArray(Charsets.UTF_8))
            } ?: error("تعذّر فتح الملف")
            Result.Done(target)
        }.fold(
            onSuccess = { _result.value = it },
            onFailure = { _result.value = Result.Failed },
        )
        _running.value = false
    }

    fun consume() {
        _result.value = null
    }
}
