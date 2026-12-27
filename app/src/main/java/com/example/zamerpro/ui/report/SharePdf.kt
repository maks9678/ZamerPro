package com.example.zamerpro.ui.report

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri

fun sharePdf(context: Context, uri: Uri, fileName: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(fileName, uri)
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        putExtra(Intent.EXTRA_TEXT, "Отчёт ZamerPro: $fileName")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(intent, "Поделиться отчётом")
    )
}
