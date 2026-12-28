package com.northfield.vibrorpm.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.northfield.vibrorpm.domain.BearingGeometry
import com.northfield.vibrorpm.domain.DualSpectrumSnapshot
import com.northfield.vibrorpm.domain.ExportFormatter
import com.northfield.vibrorpm.domain.FaultCursorFrequencies
import com.northfield.vibrorpm.domain.IsoMachineClass
import java.io.ByteArrayOutputStream
import java.io.File

internal object WorkbenchExportHelper {

    fun readBoundedBytes(app: Application, uri: Uri, maxBytes: Int): ByteArray? {
        return runCatching {
            app.contentResolver.openInputStream(uri)?.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        out.write(buf, 0, read - (total - maxBytes - 1))
                        return@use out.toByteArray()
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    fun writeAndCreateShareIntent(
        app: Application,
        fileName: String,
        mimeType: String,
        content: String,
    ): Intent {
        val dir = File(app.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(dir, fileName)
        outFile.writeText(content)
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, content.take(400))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(intent, fileName)
    }

    fun writePdfAndCreateShareIntent(
        app: Application,
        machineName: String,
        assetTag: String,
        bearing: BearingGeometry,
        isoClass: IsoMachineClass,
        snapshot: DualSpectrumSnapshot,
        cursors: FaultCursorFrequencies,
        aiSummary: String?,
    ): Intent {
        val dir = File(app.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(dir, "vibrorpm_certificate_${System.currentTimeMillis()}.pdf")
        outFile.outputStream().use { stream ->
            ExportFormatter.writeInspectionPdf(
                outputStream = stream,
                machineName = machineName,
                assetTag = assetTag,
                bearingCode = bearing.code,
                isoClass = isoClass,
                snapshot = snapshot,
                cursors = cursors,
                aiSummary = aiSummary,
            )
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(intent, "VibroRpm PDF")
    }

    fun decodeBitmapBounded(app: Application, uri: Uri): Bitmap? {
        return runCatching {
            val resolver = app.contentResolver
            val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > 1024) {
                        decoder.setTargetSampleSize((maxDim / 1024).coerceAtLeast(2))
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(resolver, uri)
            }
            decoded.copy(Bitmap.Config.ARGB_8888, false)
        }.getOrNull()
    }
}
