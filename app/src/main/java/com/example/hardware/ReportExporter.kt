package com.example.hardware

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.TestSessionEntity
import com.example.data.model.StylusTelemetrySample
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object ReportExporter {

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> {
        return runCatching {
            require(bytes.isNotEmpty()) { "Report payload is empty." }
            context.contentResolver.openOutputStream(uri, "wt")?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: error("Unable to open output stream for selected file.")
        }
    }

    fun readBytesFromUri(context: Context, uri: Uri): Result<ByteArray> {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes()
            } ?: error("Unable to read selected file stream.")
        }
    }

    fun writeReportToCache(context: Context, fileName: String, bytes: ByteArray): Result<Uri> {
        return runCatching {
            require(bytes.isNotEmpty()) { "Generated report buffer is empty." }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, safeName)
            outFile.writeBytes(bytes)
            outFile.setReadable(true, false)
            check(outFile.exists() && outFile.length() > 0L) { "Export file verification failed." }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        }
    }

    fun createShareIntent(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Intent> {
        return writeReportToCache(context, fileName, bytes).map { uri ->
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "S Pen Lab Report: $fileName")
                clipData = ClipData.newRawUri(fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    fun createOpenIntent(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Intent> {
        return writeReportToCache(context, fileName, bytes).map { uri ->
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                clipData = ClipData.newRawUri(fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun buildReadableReportText(
        session: TestSessionEntity,
        samples: List<StylusTelemetrySample>
    ): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return buildString {
            appendLine("S PEN LAB // DIAGNOSTIC FILE REPORT")
            appendLine("Session: ${session.title}")
            appendLine("Mode: ${session.testMode}")
            appendLine("Profile: ${session.matchedGeneration} (${session.deviceModel})")
            appendLine("OS: ${session.androidVersion} • Refresh: ${String.format(Locale.US, "%.1f Hz", session.displayRefreshHz)}")
            appendLine("Captured: ${dateFmt.format(Date(session.startedAtMs))} • Duration: ${session.durationMs} ms")
            appendLine("--------------------------------------------------")
            appendLine(String.format(Locale.US, "Latency Min/Avg/Max: %.2f / %.2f / %.2f ms", session.minLatencyMs, session.avgLatencyMs, session.maxLatencyMs))
            appendLine(String.format(Locale.US, "Latency P95/P99: %.2f / %.2f ms", session.p95LatencyMs, session.p99LatencyMs))
            appendLine(String.format(Locale.US, "Polling Avg/Peak: %.1f / %.1f Hz", session.avgSamplingHz, session.peakSamplingHz))
            appendLine(String.format(Locale.US, "Hover->Touch Delay: %.2f ms", session.avgHoverToTouchMs))
            appendLine(String.format(Locale.US, "Peak Pressure: %.4f (%d / 4096 unique steps)", session.peakPressure, session.uniquePressureLevels))
            appendLine("Hover / Btn / Air Events: ${session.hoverEventsCount} / ${session.buttonPressCount} / ${session.airActionCount}")
            appendLine("Sample Packets Stored: ${samples.size}")
            if (samples.isNotEmpty()) {
                appendLine("--------------------------------------------------")
                appendLine("Recent Frame Packets:")
                samples.takeLast(12).forEachIndexed { idx, s ->
                    appendLine(
                        String.format(
                            Locale.US,
                            "#%02d %-10s (%4.0f,%4.0f) Lvl:%4d Tilt:%3.0f° Lat:%.2fms %.0fHz",
                            idx + 1,
                            s.actionLabel.take(10),
                            s.x,
                            s.y,
                            s.pressureLevel4096,
                            s.tiltDeg,
                            s.inputLatencyMs,
                            s.samplingHz
                        )
                    )
                }
            }
        }
    }

    fun buildSessionPdfBytes(
        session: TestSessionEntity,
        samples: List<StylusTelemetrySample>
    ): ByteArray {
        val doc = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            drawSessionPdfPage(page.canvas, session, samples, 1, 1)
            doc.finishPage(page)

            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            val bytes = out.toByteArray()
            if (bytes.size >= 8 && bytes.decodeToString(0, 5) == "%PDF-") {
                return bytes
            }
        } catch (_: Throwable) {
            // Fall through to pure-Kotlin PDF generator if headless JVM environment cannot serialize native PdfDocument
        } finally {
            runCatching { doc.close() }
        }
        return buildFallbackPdfBytes(listOf(session to samples))
    }

    fun buildBatchPdfBytes(
        sessions: List<TestSessionEntity>,
        decodeSamples: (String) -> List<StylusTelemetrySample>
    ): ByteArray {
        val capped = sessions.take(15)
        val decodedPairs = capped.map { it to decodeSamples(it.samplesJson) }
        val doc = PdfDocument()
        try {
            val totalPages = max(1, decodedPairs.size)
            decodedPairs.forEachIndexed { idx, (session, samples) ->
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(pageInfo)
                drawSessionPdfPage(page.canvas, session, samples, idx + 1, totalPages)
                doc.finishPage(page)
            }
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            val bytes = out.toByteArray()
            if (bytes.size >= 8 && bytes.decodeToString(0, 5) == "%PDF-") {
                return bytes
            }
        } catch (_: Throwable) {
            // Fall through to pure-Kotlin PDF generator
        } finally {
            runCatching { doc.close() }
        }
        return buildFallbackPdfBytes(decodedPairs)
    }

    fun buildSessionPngBytes(
        session: TestSessionEntity,
        samples: List<StylusTelemetrySample>
    ): ByteArray {
        val width = 1080
        val height = 1620
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            drawSessionPngCanvas(canvas, width, height, session, samples)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            return out.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    fun buildBatchPngBytes(sessions: List<TestSessionEntity>): ByteArray {
        val visible = sessions.take(10)
        val width = 1080
        val height = max(960, 420 + visible.size * 118)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            drawBatchPngCanvas(canvas, width, height, sessions, visible)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            return out.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    private fun drawSessionPdfPage(
        canvas: Canvas,
        session: TestSessionEntity,
        samples: List<StylusTelemetrySample>,
        pageIndex: Int,
        totalPages: Int
    ) {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        canvas.drawRect(0f, 0f, 595f, 84f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 10f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("S PEN LAB // DIAGNOSTIC REPORT", 28f, 34f, titlePaint)
        canvas.drawText(
            "${session.title}  •  ${session.matchedGeneration}  •  ${dateFmt.format(Date(session.startedAtMs))}",
            28f,
            56f,
            subHeaderPaint
        )
        canvas.drawText(
            "Page $pageIndex/$totalPages  •  ${session.deviceModel}  •  ${session.androidVersion}  •  ${String.format(Locale.US, "%.0f Hz", session.displayRefreshHz)}",
            28f,
            72f,
            subHeaderPaint.apply { color = Color.parseColor("#CBD5E1"); textSize = 9f }
        )

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9f
            typeface = Typeface.MONOSPACE
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // 2x3 KPI Matrix
        val kpis = listOf(
            "AVG / P95 / P99 LAT" to String.format(Locale.US, "%.2f / %.2f / %.1f ms", session.avgLatencyMs, session.p95LatencyMs, session.p99LatencyMs),
            "AVG / PEAK POLLING" to String.format(Locale.US, "%.1f / %.1f Hz", session.avgSamplingHz, session.peakSamplingHz),
            "PEAK FORCE / STEPS" to String.format(Locale.US, "%.4f (%d / 4096)", session.peakPressure, session.uniquePressureLevels),
            "HOVER -> TOUCH DELAY" to String.format(Locale.US, "%.2f ms", session.avgHoverToTouchMs),
            "SAMPLES / DURATION" to "${session.sampleCount} pts / ${session.durationMs} ms",
            "HOVER / BTN / AIR" to "${session.hoverEventsCount} / ${session.buttonPressCount} / ${session.airActionCount}"
        )

        var yTop = 100f
        val cardW = 172f
        val cardH = 44f
        kpis.forEachIndexed { idx, (k, v) ->
            val col = idx % 3
            val row = idx / 3
            val x = 28f + col * (cardW + 11f)
            val y = yTop + row * (cardH + 10f)
            val rect = RectF(x, y, x + cardW, y + cardH)
            canvas.drawRoundRect(rect, 4f, 4f, boxBg)
            canvas.drawRoundRect(rect, 4f, 4f, boxBorder)
            canvas.drawText(k, x + 8f, y + 16f, labelPaint)
            canvas.drawText(v, x + 8f, y + 34f, valPaint)
        }

        // Waveform preview box
        yTop = 212f
        canvas.drawText("TELEMETRY CURVE (PRESSURE & INPUT LATENCY)", 28f, yTop, sectionPaint)
        val chartRect = RectF(28f, yTop + 8f, 567f, yTop + 128f)
        canvas.drawRoundRect(chartRect, 4f, 4f, Paint().apply { color = Color.parseColor("#0B1120") })
        drawMiniCurvesOnCanvas(canvas, chartRect, samples)

        // Sample rows table
        yTop = 360f
        canvas.drawText("RECORDED PACKET LOG (${samples.size} total, sampled rows)", 28f, yTop, sectionPaint)
        yTop += 12f
        val hdrRect = RectF(28f, yTop, 567f, yTop + 18f)
        canvas.drawRect(hdrRect, Paint().apply { color = Color.parseColor("#E2E8F0") })
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("#   ACTION      TOOL      X,Y            PRESS   TILT   LAT(ms)  HZ", 34f, yTop + 12f, tableHeaderPaint)

        yTop += 20f
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8f
            typeface = Typeface.MONOSPACE
        }
        val stride = max(1, samples.size / 26)
        val previewRows = samples.filterIndexed { index, _ -> index % stride == 0 }.take(26)
        if (previewRows.isEmpty()) {
            canvas.drawText("No per-sample motion rows recorded in this snapshot.", 34f, yTop + 14f, rowPaint)
        } else {
            previewRows.forEachIndexed { rIdx, s ->
                val ry = yTop + rIdx * 16f
                if (rIdx % 2 == 1) {
                    canvas.drawRect(28f, ry, 567f, ry + 15f, Paint().apply { color = Color.parseColor("#F8FAFC") })
                }
                val line = String.format(
                    Locale.US,
                    "%-3d %-11s %-9s %5.0f,%-5.0f    %.3f  %4.0f°   %5.2f  %5.0f",
                    rIdx + 1,
                    s.actionLabel.take(11),
                    s.toolKind.name.take(9),
                    s.x,
                    s.y,
                    s.pressure,
                    s.tiltDeg,
                    s.inputLatencyMs,
                    s.samplingHz
                )
                canvas.drawText(line, 34f, ry + 11f, rowPaint)
            }
        }
    }

    private fun drawSessionPngCanvas(
        canvas: Canvas,
        width: Int,
        height: Int,
        session: TestSessionEntity,
        samples: List<StylusTelemetrySample>
    ) {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        canvas.drawColor(Color.parseColor("#090E17"))

        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111A2B") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRect(24f, 24f, width - 24f, 180f, headerBg)
        canvas.drawRect(24f, 24f, width - 24f, 180f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 21f
            typeface = Typeface.MONOSPACE
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 18f
            typeface = Typeface.MONOSPACE
        }

        canvas.drawText("S PEN LAB // DIAGNOSTIC PNG", 48f, 76f, titlePaint)
        canvas.drawText("${session.title}  •  ${session.matchedGeneration}", 48f, 118f, subPaint)
        canvas.drawText(
            "${session.deviceModel} (${session.androidVersion}) • ${dateFmt.format(Date(session.startedAtMs))}",
            48f,
            154f,
            mutedPaint
        )

        // 4x2 KPI tiles
        val tiles = listOf(
            Triple("AVG LATENCY", String.format(Locale.US, "%.2f ms", session.avgLatencyMs), "#38BDF8"),
            Triple("P95 / P99", String.format(Locale.US, "%.1f / %.1f ms", session.p95LatencyMs, session.p99LatencyMs), "#22D3EE"),
            Triple("AVG POLLING", String.format(Locale.US, "%.1f Hz", session.avgSamplingHz), "#34D399"),
            Triple("PEAK POLLING", String.format(Locale.US, "%.0f Hz", session.peakSamplingHz), "#10B981"),
            Triple("PEAK PRESSURE", String.format(Locale.US, "%.4f", session.peakPressure), "#A78BFA"),
            Triple("FORCE STEPS", "${session.uniquePressureLevels} / 4096", "#C084FC"),
            Triple("HOVER->TOUCH", String.format(Locale.US, "%.2f ms", session.avgHoverToTouchMs), "#FBBF24"),
            Triple("SAMPLES / DUR", "${session.sampleCount} / ${session.durationMs}ms", "#F472B6")
        )

        val tileW = (width - 48f - 36f) / 2f
        val tileH = 104f
        var y = 204f
        val tileBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111A2B") }
        val tileBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24344D")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val kLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 18f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val kValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 30f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        tiles.forEachIndexed { idx, (lbl, v, hex) ->
            val c = idx % 2
            val r = idx / 2
            val rx = 24f + c * (tileW + 36f)
            val ry = y + r * (tileH + 18f)
            val rect = RectF(rx, ry, rx + tileW, ry + tileH)
            canvas.drawRoundRect(rect, 8f, 8f, tileBg)
            canvas.drawRoundRect(rect, 8f, 8f, tileBorder)
            canvas.drawText(lbl, rx + 20f, ry + 36f, kLabelPaint)
            kValPaint.color = Color.parseColor(hex)
            canvas.drawText(v, rx + 20f, ry + 80f, kValPaint)
        }

        // Waveform panel
        y = 700f
        val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("EMR FORCE & INPUT LATENCY WAVEFORM", 28f, y, sectionTitle)
        val waveRect = RectF(24f, y + 16f, width - 24f, y + 360f)
        canvas.drawRoundRect(waveRect, 8f, 8f, tileBg)
        canvas.drawRoundRect(waveRect, 8f, 8f, tileBorder)
        drawMiniCurvesOnCanvas(canvas, waveRect, samples)

        // Pressure bucket bar chart + footer event breakdown
        y = 1100f
        canvas.drawText("SAMPLE LOG PREVIEW (RECENT FRAMES)", 28f, y, sectionTitle)
        val logRect = RectF(24f, y + 16f, width - 24f, height - 32f)
        canvas.drawRoundRect(logRect, 8f, 8f, tileBg)
        canvas.drawRoundRect(logRect, 8f, 8f, tileBorder)

        val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 18f
            typeface = Typeface.MONOSPACE
        }
        val stride = max(1, samples.size / 14)
        val rows = samples.filterIndexed { index, _ -> index % stride == 0 }.take(14)
        if (rows.isEmpty()) {
            canvas.drawText("No per-sample motion packets captured in buffer.", 48f, logRect.top + 60f, rowText)
        } else {
            rows.forEachIndexed { i, s ->
                val lineY = logRect.top + 46f + i * 31f
                val line = String.format(
                    Locale.US,
                    "#%02d  %-10s %-7s (%4.0f,%4.0f)  P:%.3f  T:%3.0f°  Lat:%5.2fms  %.0fHz",
                    i + 1,
                    s.actionLabel.take(10),
                    s.toolKind.name.take(7),
                    s.x,
                    s.y,
                    s.pressure,
                    s.tiltDeg,
                    s.inputLatencyMs,
                    s.samplingHz
                )
                canvas.drawText(line, 44f, lineY, rowText)
            }
        }
    }

    private fun drawBatchPngCanvas(
        canvas: Canvas,
        width: Int,
        height: Int,
        allSessions: List<TestSessionEntity>,
        visible: List<TestSessionEntity>
    ) {
        val dateFmt = SimpleDateFormat("MMM dd HH:mm", Locale.US)
        canvas.drawColor(Color.parseColor("#090E17"))

        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111A2B") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRect(24f, 24f, width - 24f, 164f, headerBg)
        canvas.drawRect(24f, 24f, width - 24f, 164f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 21f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("S PEN LAB // BATCH SESSION BENCHMARK", 48f, 76f, titlePaint)
        val bestLat = allSessions.minOfOrNull { it.avgLatencyMs } ?: 0.0
        val peakHz = allSessions.maxOfOrNull { it.peakSamplingHz } ?: 0.0
        canvas.drawText(
            String.format(Locale.US, "%d Sessions  •  Best Avg Lat: %.2f ms  •  Peak Poll: %.0f Hz", allSessions.size, bestLat, peakHz),
            48f,
            124f,
            subPaint
        )

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111A2B") }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#24344D")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val rowTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rowStats = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 18f
            typeface = Typeface.MONOSPACE
        }

        visible.forEachIndexed { idx, s ->
            val top = 196f + idx * 114f
            val rect = RectF(24f, top, width - 24f, top + 98f)
            canvas.drawRoundRect(rect, 8f, 8f, cardBg)
            canvas.drawRoundRect(rect, 8f, 8f, cardBorder)
            canvas.drawText("${idx + 1}. ${s.title} (${dateFmt.format(Date(s.startedAtMs))})", 46f, top + 38f, rowTitle)
            canvas.drawText(
                String.format(
                    Locale.US,
                    "AVG %.2fms | P95 %.2fms | P99 %.1fms | %.0f Hz | %d/4096 lvl | %d pts",
                    s.avgLatencyMs,
                    s.p95LatencyMs,
                    s.p99LatencyMs,
                    s.avgSamplingHz,
                    s.uniquePressureLevels,
                    s.sampleCount
                ),
                46f,
                top + 74f,
                rowStats
            )
        }
    }

    private fun drawMiniCurvesOnCanvas(
        canvas: Canvas,
        rect: RectF,
        samples: List<StylusTelemetrySample>
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            strokeWidth = 1f
        }
        val pad = 16f
        val left = rect.left + pad
        val top = rect.top + pad
        val w = rect.width() - pad * 2f
        val h = rect.height() - pad * 2f
        if (w <= 0f || h <= 0f) return

        for (i in 0..4) {
            val y = top + h * i / 4f
            canvas.drawLine(left, y, left + w, y, gridPaint)
        }

        if (samples.size < 2) {
            val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 18f
                typeface = Typeface.MONOSPACE
            }
            canvas.drawText("Insufficient samples for curve", left + 12f, top + h / 2f, infoPaint)
            return
        }

        val maxLat = max(20.0, samples.maxOf { it.inputLatencyMs }).toFloat()
        val pPath = Path()
        val lPath = Path()
        val count = min(samples.size, 180)
        val step = max(1, samples.size / count)
        val slice = samples.filterIndexed { i, _ -> i % step == 0 }

        slice.forEachIndexed { idx, s ->
            val x = left + (idx.toFloat() / max(1, slice.size - 1)) * w
            val py = top + h - s.pressure.coerceIn(0f, 1f) * h
            val ly = top + h - (s.inputLatencyMs.toFloat() / maxLat).coerceIn(0f, 1f) * h
            if (idx == 0) {
                pPath.moveTo(x, py)
                lPath.moveTo(x, ly)
            } else {
                pPath.lineTo(x, py)
                lPath.lineTo(x, ly)
            }
        }

        val pressurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val latencyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawPath(pPath, pressurePaint)
        canvas.drawPath(lPath, latencyPaint)
    }

    /**
     * Minimal standards-compliant PDF 1.4 text-page fallback so unit-test or stripped environments
     * without native PDFium bindings still emit a valid openable .pdf file.
     */
    private fun buildFallbackPdfBytes(entries: List<Pair<TestSessionEntity, List<StylusTelemetrySample>>>): ByteArray {
        val lines = mutableListOf("S PEN LAB // DIAGNOSTIC PDF REPORT")
        entries.forEachIndexed { idx, (s, samples) ->
            lines.add("Session ${idx + 1}: ${s.title} (${s.matchedGeneration})")
            lines.add(
                String.format(
                    Locale.US,
                    "Avg: %.2fms | P95: %.2fms | P99: %.1fms | %.0f Hz | %d/4096 lvl | %d samples",
                    s.avgLatencyMs,
                    s.p95LatencyMs,
                    s.p99LatencyMs,
                    s.avgSamplingHz,
                    s.uniquePressureLevels,
                    samples.size
                )
            )
        }
        val streamContent = buildString {
            appendLine("BT")
            appendLine("/F1 11 Tf")
            var y = 780
            for (line in lines.take(45)) {
                val safe = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                appendLine("1 0 0 1 40 $y Tm ($safe) Tj")
                y -= 16
            }
            appendLine("ET")
        }
        val streamBytes = streamContent.toByteArray(Charsets.US_ASCII)
        val objs = listOf(
            "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n",
            "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n",
            "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj\n",
            "4 0 obj << /Length ${streamBytes.size} >> stream\n$streamContent\nendstream endobj\n",
            "5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Courier >> endobj\n"
        )
        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        for (obj in objs) {
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefPos = sb.length
        sb.append("xref\n0 ${objs.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        for (off in offsets) {
            sb.append(String.format(Locale.US, "%010d 00000 n \n", off))
        }
        sb.append("trailer << /Size ${objs.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        return sb.toString().toByteArray(Charsets.US_ASCII)
    }
}
