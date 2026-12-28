package com.northfield.vibrorpm.domain

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import kotlinx.serialization.json.Json
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Safe CSV, plain-text, bounded JSON, and branded PDF certificate exporter.
 */
object ExportFormatter {

    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_RECORDS = 500

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val formulaTriggerChars = setOf('=', '+', '-', '@', '\t', '\r')

    /**
     * Prevents spreadsheet formula injection (CWE-1236) and wraps RFC-4180 CSV fields cleanly.
     */
    fun sanitizeCsvCell(raw: String): String {
        val firstTrimmed = raw.trimStart().firstOrNull()
        val firstRaw = raw.firstOrNull()
        val safe = if (firstTrimmed in formulaTriggerChars || firstRaw in formulaTriggerChars) {
            "'$raw"
        } else {
            raw
        }
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildSpectrumCsv(
        machineName: String,
        assetTag: String,
        isoClass: IsoMachineClass,
        snapshot: DualSpectrumSnapshot,
        cursors: FaultCursorFrequencies,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Machine,AssetTag,IsoClass,IsoZone,RmsVelocityMmS,PeakAccelG,ShaftRpm,BPFO_Hz,BPFI_Hz,BSF_Hz,FTF_Hz,BPF_Hz")
        sb.appendLine(
            listOf(
                sanitizeCsvCell(machineName),
                sanitizeCsvCell(assetTag),
                sanitizeCsvCell(isoClass.code),
                sanitizeCsvCell(snapshot.isoZone.code),
                sanitizeCsvCell(String.format(Locale.US, "%.3f", snapshot.rmsVelocityMmS)),
                sanitizeCsvCell(String.format(Locale.US, "%.4f", snapshot.peakAccelG)),
                sanitizeCsvCell(String.format(Locale.US, "%.1f", cursors.rpm)),
                sanitizeCsvCell(String.format(Locale.US, "%.2f", cursors.bpfoHz)),
                sanitizeCsvCell(String.format(Locale.US, "%.2f", cursors.bpfiHz)),
                sanitizeCsvCell(String.format(Locale.US, "%.2f", cursors.bsfHz)),
                sanitizeCsvCell(String.format(Locale.US, "%.2f", cursors.ftfHz)),
                sanitizeCsvCell(String.format(Locale.US, "%.2f", cursors.bpfHz)),
            ).joinToString(","),
        )
        sb.appendLine()
        sb.appendLine("PeakRank,FrequencyHz,VelocityMmS,AcousticDb,MatchedFaultMarker")
        snapshot.topPeaks.forEachIndexed { idx, peak ->
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    String.format(Locale.US, "%.2f", peak.frequencyHz),
                    String.format(Locale.US, "%.3f", peak.velocityMmS),
                    String.format(Locale.US, "%.1f", peak.acousticDb),
                    sanitizeCsvCell(peak.matchedLabel ?: "UNMATCHED"),
                ).joinToString(","),
            )
        }
        return sb.toString()
    }

    fun buildPlainTextSummary(
        machineName: String,
        assetTag: String,
        bearingCode: String,
        isoClass: IsoMachineClass,
        snapshot: DualSpectrumSnapshot,
        cursors: FaultCursorFrequencies,
    ): String {
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(snapshot.timestampMillis))
        return buildString {
            appendLine("VibroRpm Inspection Readout ($ts)")
            appendLine("Machine: $machineName [$assetTag]")
            appendLine("Bearing: $bearingCode | ISO 10816 Class ${isoClass.code} -> Zone ${snapshot.isoZone.code}")
            appendLine(
                String.format(
                    Locale.US,
                    "Velocity RMS: %.2f mm/s | Peak Accel: %.3f g | Envelope: %.3f g",
                    snapshot.rmsVelocityMmS,
                    snapshot.peakAccelG,
                    snapshot.envelopeRmsG,
                ),
            )
            appendLine(
                String.format(
                    Locale.US,
                    "Shaft 1X: %.0f RPM (%.2f Hz) | BPFO %.1f Hz | BPFI %.1f Hz | BSF %.1f Hz | FTF %.1f Hz | BPF %.1f Hz",
                    cursors.rpm,
                    cursors.shaftHz,
                    cursors.bpfoHz,
                    cursors.bpfiHz,
                    cursors.bsfHz,
                    cursors.ftfHz,
                    cursors.bpfHz,
                ),
            )
            appendLine("Top Spectral Peaks:")
            snapshot.topPeaks.forEachIndexed { idx, p ->
                val tag = p.matchedLabel?.let { " [$it]" } ?: ""
                appendLine(
                    String.format(
                        Locale.US,
                        "  %d. %.1f Hz -> %.2f mm/s (%.1f dBFS)%s",
                        idx + 1,
                        p.frequencyHz,
                        p.velocityMmS,
                        p.acousticDb,
                        tag,
                    ),
                )
            }
        }
    }

    fun encodeBackupBundle(bundle: MachineBackupBundle): String {
        return jsonCodec.encodeToString(MachineBackupBundle.serializer(), bundle)
    }

    fun decodeBackupBundle(bytes: ByteArray): Result<MachineBackupBundle> {
        if (bytes.size > MAX_IMPORT_BYTES) {
            return Result.failure(IllegalArgumentException("Import file exceeds 2 MB safety limit"))
        }
        return runCatching {
            val decoded = jsonCodec.decodeFromString(
                MachineBackupBundle.serializer(),
                bytes.decodeToString(),
            )
            require(decoded.machines.size <= MAX_IMPORT_RECORDS) {
                "Machine import exceeds $MAX_IMPORT_RECORDS record limit"
            }
            require(decoded.customBearings.size <= MAX_IMPORT_RECORDS) {
                "Bearing import exceeds $MAX_IMPORT_RECORDS record limit"
            }
            decoded
        }
    }

    fun writeInspectionPdf(
        outputStream: OutputStream,
        machineName: String,
        assetTag: String,
        bearingCode: String,
        isoClass: IsoMachineClass,
        snapshot: DualSpectrumSnapshot,
        cursors: FaultCursorFrequencies,
        aiSummary: String?,
    ) {
        val doc = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val headerPaint = Paint().apply {
                color = Color.rgb(14, 19, 24)
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 88f, headerPaint)

            val accentPaint = Paint().apply {
                color = Color.rgb(229, 160, 13)
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 84f, 595f, 88f, accentPaint)

            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = Color.rgb(229, 160, 13)
                textSize = 11f
                isAntiAlias = true
            }
            canvas.drawText("VIBRORPM // BEARING & FFT CERTIFICATE", 36f, 40f, titlePaint)
            canvas.drawText("Northfield Software LTD • ISO 10816 / 20816 Diagnostic Report", 36f, 64f, subPaint)

            val bodyPaint = Paint().apply {
                color = Color.rgb(20, 26, 33)
                textSize = 11.5f
                isAntiAlias = true
            }
            val boldPaint = Paint(bodyPaint).apply { isFakeBoldText = true }

            var y = 120f
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(snapshot.timestampMillis))
            canvas.drawText("Asset: $machineName ($assetTag)   |   Timestamp: $ts", 36f, y, boldPaint)
            y += 20f
            canvas.drawText(
                "Bearing: $bearingCode   |   ISO Class ${isoClass.code} -> Zone ${snapshot.isoZone.code}",
                36f,
                y,
                bodyPaint,
            )
            y += 20f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "Velocity RMS: %.2f mm/s   |   Peak Accel: %.3f g   |   Shaft 1X: %.0f RPM (%.2f Hz)",
                    snapshot.rmsVelocityMmS,
                    snapshot.peakAccelG,
                    cursors.rpm,
                    cursors.shaftHz,
                ),
                36f,
                y,
                bodyPaint,
            )
            y += 20f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "Cursors: BPFO %.1f Hz | BPFI %.1f Hz | BSF %.1f Hz | FTF %.1f Hz | BPF %.1f Hz",
                    cursors.bpfoHz,
                    cursors.bpfiHz,
                    cursors.bsfHz,
                    cursors.ftfHz,
                    cursors.bpfHz,
                ),
                36f,
                y,
                bodyPaint,
            )

            // Annotated FFT Spectrum Plot Box
            val plotTop = y + 22f
            val plotBottom = plotTop + 170f
            drawPdfSpectrumPlot(canvas, snapshot.accelBinsMmS, 36f, plotTop, 559f, plotBottom)

            y = plotBottom + 28f
            canvas.drawText("Dominant Spectral Peaks:", 36f, y, boldPaint)
            y += 18f
            snapshot.topPeaks.take(6).forEachIndexed { idx, p ->
                val tag = p.matchedLabel?.let { " [$it]" } ?: ""
                canvas.drawText(
                    String.format(
                        Locale.US,
                        "%d. %.1f Hz — %.2f mm/s (%.1f dBFS)%s",
                        idx + 1,
                        p.frequencyHz,
                        p.velocityMmS,
                        p.acousticDb,
                        tag,
                    ),
                    44f,
                    y,
                    bodyPaint,
                )
                y += 17f
            }

            if (!aiSummary.isNullOrBlank()) {
                y += 14f
                canvas.drawText("AI Fault Triage Summary:", 36f, y, boldPaint)
                y += 18f
                val chunks = aiSummary.chunked(78)
                chunks.take(6).forEach { line ->
                    canvas.drawText(line, 44f, y, bodyPaint)
                    y += 16f
                }
            }

            doc.finishPage(page)
            doc.writeTo(outputStream)
        } finally {
            doc.close()
        }
    }

    private fun drawPdfSpectrumPlot(
        canvas: Canvas,
        bins: FloatArray,
        plotLeft: Float,
        plotTop: Float,
        plotRight: Float,
        plotBottom: Float,
    ) {
        val boxPaint = Paint().apply {
            color = Color.rgb(243, 245, 247)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(180, 190, 200)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(plotLeft, plotTop, plotRight, plotBottom, boxPaint)
        canvas.drawRect(plotLeft, plotTop, plotRight, plotBottom, borderPaint)

        val tracePaint = Paint().apply {
            color = Color.rgb(20, 100, 184)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        val maxVel = (bins.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val width = plotRight - plotLeft - 16f
        val height = plotBottom - plotTop - 24f
        for (i in 1 until bins.size) {
            val x1 = plotLeft + 8f + ((i - 1).toFloat() / bins.size) * width
            val y1 = plotBottom - 12f - (bins[i - 1] / maxVel) * height
            val x2 = plotLeft + 8f + (i.toFloat() / bins.size) * width
            val y2 = plotBottom - 12f - (bins[i] / maxVel) * height
            canvas.drawLine(x1, y1, x2, y2, tracePaint)
        }
    }
}
