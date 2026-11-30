package com.fahad.photojournal.ui.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.fahad.photojournal.R
import com.fahad.photojournal.domain.model.Entry
import java.io.File

/**
 * مشاركة الذكرى: النص دائماً، والصور عبر FileProvider (بلا أذونات تخزين).
 * صورة واحدة → SEND، وأكثر من صورة → SEND_MULTIPLE.
 */
fun shareEntry(context: Context, entry: Entry) {
    val uris = entry.photoPaths.mapNotNull { path ->
        val file = File(path)
        if (!file.exists()) return@mapNotNull null
        runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull()
    }

    val text = buildString {
        append(entry.title)
        entry.note?.takeIf { it.isNotBlank() }?.let { append("\n\n").append(it) }
        append("\n\n").append(Dates.full(entry.date))
    }

    val intent = when {
        uris.size > 1 -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            putExtra(Intent.EXTRA_TEXT, text)
        }

        uris.size == 1 -> Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uris.first())
            putExtra(Intent.EXTRA_TEXT, text)
        }

        else -> Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    context.startActivity(
        Intent.createChooser(intent, context.getString(R.string.share_chooser)),
    )
}
