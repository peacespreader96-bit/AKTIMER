package com.akhm.study.data

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.akhm.study.domain.StudyArchive
import com.akhm.study.domain.StudyStatsEngine
import com.akhm.study.domain.StudyTime
import java.io.OutputStream

/**
 * Pure native Android A4 PDF report generator with dark navy header banner,
 * zebra-striped tables, FNV-1a verification checksum, and exact pagination.
 */
object PdfReportExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val MARGIN_TOP = 44f
    private const val CONTENT_WIDTH = 515f
    private const val CONTENT_BOTTOM = 796f
    private const val CELL_PAD_H = 6f
    private const val CELL_PAD_V = 4.5f

    fun exportToStream(
        archive: StudyArchive,
        outputStream: OutputStream,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val stats = StudyStatsEngine.compute(archive, nowMs)
        StudyStatsEngine.assertConsistent(stats)

        val bannerBg = Paint().apply {
            color = Color.rgb(16, 24, 56)
            style = Paint.Style.FILL
        }
        val bannerAccent = Paint().apply {
            color = Color.rgb(0, 240, 255)
            style = Paint.Style.FILL
        }
        val bannerTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bannerSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 226, 255)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 30, 62)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 28, 52)
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 110, 140)
            textSize = 8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(36, 48, 118)
            style = Paint.Style.FILL
        }
        val zebraBgPaint = Paint().apply {
            color = Color.rgb(244, 247, 255)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(214, 220, 236)
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }

        val doc = PdfDocument()
        var pageNum = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = MARGIN_TOP

        fun drawFooter(c: Canvas, num: Int) {
            c.drawText(
                "Verified: ${stats.blocks.size} blocks · Total ${StudyTime.formatDuration(stats.totalMs)} · Checksum ${stats.digestHex}",
                MARGIN_X,
                PAGE_HEIGHT - 20f,
                footerPaint
            )
            val pageLabel = "Page $num"
            val labelW = footerPaint.measureText(pageLabel)
            c.drawText(pageLabel, PAGE_WIDTH - MARGIN_X - labelW, PAGE_HEIGHT - 20f, footerPaint)
        }

        fun startPage(withBanner: Boolean = false) {
            page?.let {
                canvas?.let { c -> drawFooter(c, pageNum) }
                doc.finishPage(it)
            }
            pageNum++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
            page = doc.startPage(info)
            canvas = page!!.canvas
            if (withBanner) {
                val c = canvas!!
                c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, bannerBg)
                c.drawRect(0f, 94f, PAGE_WIDTH.toFloat(), 96f, bannerAccent)
                c.drawText(archive.profile?.timerName ?: "AKHM Study Report", MARGIN_X, 38f, bannerTitle)
                c.drawText("Study record of ${archive.profile?.name ?: "Student"}", MARGIN_X, 58f, bannerSub)
                c.drawText(
                    "Generated ${StudyTime.formatIndiaDate(nowMs)} · ${StudyTime.formatIndiaTime(nowMs)} IST",
                    MARGIN_X,
                    76f,
                    bannerSub
                )
                y = 114f
            } else {
                y = MARGIN_TOP
            }
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > CONTENT_BOTTOM) startPage(withBanner = false)
        }

        fun drawRow(cells: List<String>, colWidths: FloatArray, isHeader: Boolean, zebra: Boolean) {
            val paint = if (isHeader) headerTextPaint else cellTextPaint
            val layouts = cells.mapIndexed { idx, text ->
                val innerW = (colWidths[idx] - 2 * CELL_PAD_H).toInt().coerceAtLeast(10)
                StaticLayout.Builder.obtain(text, 0, text.length, paint, innerW)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .build()
            }
            val rowH = (layouts.maxOfOrNull { it.height } ?: 10) + 2 * CELL_PAD_V
            val c = canvas!!
            var x = MARGIN_X
            for (i in colWidths.indices) {
                val w = colWidths[i]
                if (isHeader) c.drawRect(x, y, x + w, y + rowH, headerBgPaint)
                else if (zebra) c.drawRect(x, y, x + w, y + rowH, zebraBgPaint)
                c.drawRect(x, y, x + w, y + rowH, borderPaint)
                c.save()
                c.translate(x + CELL_PAD_H, y + CELL_PAD_V)
                layouts[i].draw(c)
                c.restore()
                x += w
            }
            y += rowH
        }

        fun drawTable(title: String, headers: List<String>, rows: List<List<String>>, colWidths: FloatArray) {
            ensureSpace(58f)
            y += 10f
            canvas!!.drawText("// $title", MARGIN_X, y, sectionPaint)
            y += 10f
            drawRow(headers, colWidths, isHeader = true, zebra = false)
            if (rows.isEmpty()) {
                val emptyRow = List(headers.size) { if (it == 0) "No records yet" else "—" }
                drawRow(emptyRow, colWidths, isHeader = false, zebra = false)
                return
            }
            rows.forEachIndexed { rowIdx, row ->
                val estH = row.mapIndexed { idx, text ->
                    val innerW = (colWidths[idx] - 2 * CELL_PAD_H).toInt().coerceAtLeast(10)
                    StaticLayout.Builder.obtain(text, 0, text.length, cellTextPaint, innerW)
                        .setIncludePad(false)
                        .build()
                        .height
                }.maxOrNull()?.plus(2 * CELL_PAD_V) ?: 18f

                if (y + estH > CONTENT_BOTTOM) {
                    startPage(withBanner = false)
                    drawRow(headers, colWidths, isHeader = true, zebra = false)
                }
                drawRow(row, colWidths, isHeader = false, zebra = rowIdx % 2 == 1)
            }
        }

        try {
            startPage(withBanner = true)
            val twoCol = floatArrayOf(285f, 230f)
            val summaryRows = listOf(
                listOf("Total study time", StudyTime.formatDuration(stats.totalMs)),
                listOf("Study blocks", stats.blocks.size.toString()),
                listOf("Days studied", stats.studiedDaysCount.toString()),
                listOf("Average per studied day", StudyTime.formatDuration(stats.averagePerStudiedDayMs)),
                listOf("Longest block", StudyTime.formatDuration(stats.longestBlockMs)),
                listOf("Current streak", "${stats.currentStreakDays} days"),
                listOf("Longest streak", "${stats.longestStreakDays} days"),
                listOf("First block", stats.blocks.firstOrNull()?.let { StudyTime.formatIndiaDate(it.startMs) } ?: "None yet")
            )
            drawTable("Summary", listOf("Measure", "Value"), summaryRows, twoCol)

            val monthRows = stats.months.entries
                .sortedBy { it.key }
                .map { (ym, ms) -> listOf(StudyTime.formatMonthYear(ym), StudyTime.formatDuration(ms)) }
            drawTable("Monthly totals", listOf("Month", "Study time"), monthRows, twoCol)

            val subjectRows = stats.subjects.entries
                .sortedByDescending { it.value }
                .map { (sub, ms) -> listOf(sub, StudyTime.formatDuration(ms)) }
            drawTable("Subject totals", listOf("Subject", "Study time"), subjectRows, twoCol)

            val dayRows = stats.days.entries
                .sortedBy { it.key }
                .map { (day, ms) -> listOf(StudyTime.formatIndiaDate(day), StudyTime.formatDuration(ms)) }
            drawTable("Daily totals (split at midnight IST)", listOf("Date", "Study time"), dayRows, twoCol)

            val blockCols = floatArrayOf(115f, 65f, 75f, 95f, 165f)
            val blockRows = stats.blocks.map { b ->
                val endLabel = buildString {
                    append(StudyTime.formatIndiaTime(b.endMs, includeSeconds = false))
                    if (StudyTime.dayKey(b.endMs) != StudyTime.dayKey(b.startMs)) {
                        append("\n").append(StudyTime.formatIndiaDateShort(b.endMs))
                    }
                }
                listOf(
                    StudyTime.formatIndiaDate(b.startMs),
                    StudyTime.formatIndiaTime(b.startMs, includeSeconds = false),
                    endLabel,
                    StudyTime.formatDuration(b.totalDurationMs),
                    b.subject.ifBlank { "No subject" }
                )
            }
            drawTable(
                "Every study block",
                listOf("Start date", "Start", "End", "Duration", "Subject"),
                blockRows,
                blockCols
            )

            page?.let {
                canvas?.let { c -> drawFooter(c, pageNum) }
                doc.finishPage(it)
            }
            doc.writeTo(outputStream)
            outputStream.flush()
            return stats.digestHex
        } finally {
            doc.close()
        }
    }
}
