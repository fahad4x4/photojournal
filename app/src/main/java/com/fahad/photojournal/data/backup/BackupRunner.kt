package com.fahad.photojournal.data.backup

import android.net.Uri
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ينفّذ النسخ والاستعادة في نطاق التطبيق لا في نطاق الشاشة.
 * السبب: النظام يفتح منتقي الملفات فوق التطبيق، وتُغادر الشاشة التراكيب —
 * ثم يعود المستخدم وقد أُقفل التطبيق. لو كان العمل في نطاق الشاشة لأُلغي في منتصفه
 * ولبقي ملف النسخة فارغاً. هنا يكتمل العمل، وتُعرض النتيجة عند العودة.
 */
@Singleton
class BackupRunner @Inject constructor(
    private val backupManager: BackupManager,
) {
    sealed interface Result {
        data class Exported(val count: Int) : Result
        data object ExportFailed : Result
        data class Restored(val count: Int) : Result
        data object RestoreFailed : Result
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running

    private val _result = MutableStateFlow<Result?>(null)
    val result: StateFlow<Result?> = _result

    fun export(target: Uri) = scope.launch {
        _running.value = true
        _result.value = backupManager.export(target).fold(
            onSuccess = { Result.Exported(it) },
            onFailure = { Result.ExportFailed },
        )
        _running.value = false
    }

    fun restore(source: Uri) = scope.launch {
        _running.value = true
        _result.value = backupManager.import(source).fold(
            onSuccess = { Result.Restored(it) },
            onFailure = { Result.RestoreFailed },
        )
        _running.value = false
    }

    /** تُستهلك النتيجة مرة واحدة حتى لا يتكرّر التنبيه عند كل عودة للشاشة. */
    fun consume() {
        _result.value = null
    }
}
