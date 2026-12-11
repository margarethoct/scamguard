package com.scamguard.app.ui

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.scamguard.app.R
import com.scamguard.app.data.ScanRecord
import com.scamguard.app.domain.Risk
import java.text.DateFormat
import java.util.Date

fun ScanRecord.displayTitle(context: Context): String {
    val tool = Tool.valueOf(type)
    val title = if (tool == Tool.PASSWORD) "Password Analysis" else context.getString(tool.title)
    return if (starred) "★ $title" else title
}

fun ScanRecord.displaySummary(): String {
    val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(createdAt))
    if (type == Tool.DOMAIN.name) return "RDAP · " + statusLabel(rdap) + " · " + date
    if (type == Tool.PASSWORD.name) return "Strength · ${historyLevel()} · ${historyIndex()}/100 · $date"
    if (risk == Risk.UNKNOWN.name) return "Inconclusive · $date"
    return "${historyLevel()} · ${historyIndex()}/100 · $date"
}

fun Risk.passwordStrength() = when (this) {
    Risk.HIGH -> "Weak"
    Risk.MEDIUM -> "Fair"
    Risk.LOW -> "Strong"
    Risk.UNKNOWN -> "Inconclusive"
}

fun ScanRecord.historyLevel() = Risk.valueOf(risk).let {
    if (type == Tool.PASSWORD.name) it.passwordStrength() else it.label
}
fun ScanRecord.historyIndex() = if (type == Tool.PASSWORD.name) 100 - score else combined ?: score

fun confirmHistoryClear(context: Context, onConfirm: () -> Unit) {
    MaterialAlertDialogBuilder(context)
        .setTitle(R.string.clear_scan_history)
        .setMessage("Remove all saved assessments from this device?")
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.delete_scan) { _, _ -> onConfirm() }
        .show()
}
