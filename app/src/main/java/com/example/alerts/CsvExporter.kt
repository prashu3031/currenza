package com.example.alerts

import android.content.Context
import android.content.Intent
import com.example.data.local.PairHistoricalRateEntity
import com.example.domain.CurrencyPair
import java.util.Locale

object CsvExporter {
    fun buildHistoryCsv(
        pair: CurrencyPair,
        history: List<PairHistoricalRateEntity>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("pair,date_utc,closing_rate,change_vs_prev_pct,source")
        val sorted = history.sortedBy { it.dateIso }
        sorted.forEachIndexed { idx, row ->
            val prev = if (idx > 0) sorted[idx - 1].rate else row.rate
            val pct = if (prev > 0.0) ((row.rate - prev) / prev) * 100.0 else 0.0
            sb.append(escapeCsv(pair.slashLabel)).append(',')
                .append(escapeCsv(row.dateIso)).append(',')
                .append(String.format(Locale.US, "%.6f", row.rate)).append(',')
                .append(String.format(Locale.US, "%.4f", pct)).append(',')
                .appendLine(escapeCsv(row.source))
        }
        return sb.toString()
    }

    fun shareCsvText(context: Context, pair: CurrencyPair, csvContent: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "RupeePulse ${pair.slashLabel} Historical Rates")
            putExtra(Intent.EXTRA_TEXT, csvContent)
        }
        val chooser = Intent.createChooser(sendIntent, "Export ${pair.slashLabel} History CSV")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
