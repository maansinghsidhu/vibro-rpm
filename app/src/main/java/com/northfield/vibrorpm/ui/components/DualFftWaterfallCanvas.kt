package com.northfield.vibrorpm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.vibrorpm.R
import com.northfield.vibrorpm.domain.DualSpectrumSnapshot
import com.northfield.vibrorpm.domain.FaultCursorFrequencies
import com.northfield.vibrorpm.domain.FaultCursorVisibility
import com.northfield.vibrorpm.ui.theme.CursorBpfColor
import com.northfield.vibrorpm.ui.theme.CursorBpfiColor
import com.northfield.vibrorpm.ui.theme.CursorBpfoColor
import com.northfield.vibrorpm.ui.theme.CursorBsfColor
import com.northfield.vibrorpm.ui.theme.CursorFtfColor
import com.northfield.vibrorpm.ui.theme.FlukeYellow
import com.northfield.vibrorpm.ui.theme.OscilloscopeBlue
import com.northfield.vibrorpm.ui.theme.RobotoMonoFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Bespoke split tri-axis accelerometer + acoustic FFT waterfall canvas with draggable 1X RPM
 * harmonic comb and color-coded BPFO / BPFI / BSF / FTF / BPF bearing & fan fault cursors.
 */
@Composable
fun DualFftWaterfallCanvas(
    snapshot: DualSpectrumSnapshot,
    waterfallHistory: List<FloatArray>,
    cursors: FaultCursorFrequencies,
    cursorVisibility: FaultCursorVisibility,
    maxDisplayHz: Double = 400.0,
    onRpmDragged: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val textMeasurer = rememberTextMeasurer()

    val canvasBg = if (isDark) Color(0xFF0A0F14) else Color(0xFF10171F)
    var lastDetentRpm by remember { mutableFloatStateOf(cursors.rpm.toFloat()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(canvasBg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(8.dp),
    ) {
        CanvasHeaderRow(cursors = cursors)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .padding(top = 4.dp)
                .testTag("canvas_dual_fft_waterfall")
                .pointerInput(maxDisplayHz, cursors.rpm) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val hzPerPx = maxDisplayHz / size.width.coerceAtLeast(1)
                        val nextHz = (cursors.rpm / 60.0) + (dragAmount * hzPerPx)
                        val nextRpm = (nextHz * 60.0).coerceIn(300.0, 6000.0)
                        if (abs(nextRpm - lastDetentRpm) >= 15.0) {
                            lastDetentRpm = nextRpm.toFloat()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onRpmDragged(nextRpm)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 4f || size.height <= 4f) return@Canvas
                val accelH = size.height * 0.43f
                val waterfallTop = accelH + 4f
                val waterfallH = size.height * 0.22f
                val acousticTop = waterfallTop + waterfallH + 6f
                val acousticH = size.height - acousticTop
                val maxVel = (snapshot.accelBinsMmS.maxOrNull() ?: 1f).coerceAtLeast(2.5f)

                drawFrequencyGrid(maxDisplayHz, accelH, acousticTop)
                drawVelocityTrace(snapshot, maxDisplayHz, accelH, maxVel)
                drawWaterfallHeatmap(waterfallHistory, waterfallTop, waterfallH, maxVel)
                drawAcousticTrace(snapshot, maxDisplayHz, acousticTop, acousticH)
                drawHarmonicComb(cursors, maxDisplayHz, accelH, textMeasurer)
                drawFaultCursors(cursors, cursorVisibility, maxDisplayHz, textMeasurer)
            }
        }
        CanvasFooterRow()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasHeaderRow(cursors: FaultCursorFrequencies) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.label_canvas_accel_band),
            style = MaterialTheme.typography.labelSmall,
            color = FlukeYellow,
        )
        val hzStr = String.format(Locale.US, "%.1f", cursors.shaftHz)
        Text(
            text = "1X=${cursors.rpm.roundToInt()} RPM ($hzStr Hz)",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFE2E8F0),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasFooterRow() {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.label_canvas_acoustic_band),
            style = MaterialTheme.typography.labelSmall,
            color = OscilloscopeBlue,
        )
        Text(
            text = stringResource(R.string.label_drag_rpm_hint),
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF94A3B8),
        )
    }
}

private fun DrawScope.drawFrequencyGrid(
    maxDisplayHz: Double,
    accelHeight: Float,
    acousticTop: Float,
) {
    val gridColor = Color(0xFF23303D)
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    for (hz in 50..350 step 50) {
        val x = ((hz / maxDisplayHz) * size.width).toFloat()
        drawLine(
            color = gridColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (hz % 100 == 0) 1.4f else 0.7f,
            pathEffect = if (hz % 100 == 0) null else dash,
        )
    }
    drawLine(gridColor, Offset(0f, accelHeight), Offset(size.width, accelHeight), strokeWidth = 1.5f)
    drawLine(gridColor, Offset(0f, acousticTop - 2f), Offset(size.width, acousticTop - 2f), strokeWidth = 1.5f)
}

private fun DrawScope.drawVelocityTrace(
    snapshot: DualSpectrumSnapshot,
    maxDisplayHz: Double,
    accelHeight: Float,
    maxVel: Float,
) {
    val bins = snapshot.accelBinsMmS
    val df = snapshot.accelFreqResolutionHz.coerceAtLeast(0.1)
    if (bins.size <= 2) return
    val linePath = Path()
    val fillPath = Path()
    var started = false
    var lastX = 0f
    for (k in 1 until bins.size) {
        val freq = k * df
        if (freq > maxDisplayHz) break
        val x = ((freq / maxDisplayHz) * size.width).toFloat()
        val normY = (bins[k] / maxVel).coerceIn(0f, 1f)
        val y = accelHeight - 6f - normY * (accelHeight - 14f)
        if (!started) {
            linePath.moveTo(x, y)
            fillPath.moveTo(x, accelHeight)
            fillPath.lineTo(x, y)
            started = true
        } else {
            linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
        }
        lastX = x
    }
    if (started) {
        fillPath.lineTo(lastX, accelHeight)
        fillPath.close()
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(FlukeYellow.copy(alpha = 0.40f), FlukeYellow.copy(alpha = 0.03f)),
                startY = 0f,
                endY = accelHeight,
            ),
        )
        drawPath(linePath, color = FlukeYellow, style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawWaterfallHeatmap(
    waterfallHistory: List<FloatArray>,
    waterfallTop: Float,
    waterfallHeight: Float,
    maxVel: Float,
) {
    val rows = waterfallHistory.take(14)
    if (rows.isEmpty()) return
    val rowH = waterfallHeight / 14f
    rows.forEachIndexed { rowIdx, bins ->
        val cols = bins.size.coerceAtLeast(1)
        val colW = size.width / cols
        val y = waterfallTop + rowIdx * rowH
        for (c in 0 until cols) {
            val intensity = (bins[c] / maxVel).coerceIn(0f, 1f)
            val color = when {
                intensity > 0.65f -> Color(0xFFEF4444).copy(alpha = 0.85f)
                intensity > 0.35f -> FlukeYellow.copy(alpha = 0.75f)
                intensity > 0.12f -> OscilloscopeBlue.copy(alpha = 0.55f)
                else -> Color(0xFF13202E)
            }
            drawRect(color = color, topLeft = Offset(c * colW, y), size = Size(colW + 0.5f, rowH))
        }
    }
}

private fun DrawScope.drawAcousticTrace(
    snapshot: DualSpectrumSnapshot,
    maxDisplayHz: Double,
    acousticTop: Float,
    acousticHeight: Float,
) {
    val acBins = snapshot.acousticBinsDb
    val acDf = snapshot.acousticFreqResolutionHz.coerceAtLeast(0.1)
    val acMaxHz = maxDisplayHz * 5.0
    if (acBins.size <= 2) return
    val acPath = Path()
    var started = false
    for (k in 1 until acBins.size) {
        val freq = k * acDf
        if (freq > acMaxHz) break
        val x = ((freq / acMaxHz) * size.width).toFloat()
        val normDb = ((acBins[k] + 96f) / 96f).coerceIn(0f, 1f)
        val y = acousticTop + acousticHeight - 4f - normDb * (acousticHeight - 10f)
        if (!started) {
            acPath.moveTo(x, y)
            started = true
        } else {
            acPath.lineTo(x, y)
        }
    }
    if (started) {
        drawPath(acPath, color = OscilloscopeBlue, style = Stroke(width = 2.0f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawHarmonicComb(
    cursors: FaultCursorFrequencies,
    maxDisplayHz: Double,
    accelHeight: Float,
    textMeasurer: TextMeasurer,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    cursors.harmonicsHz.forEachIndexed { idx, harmonicHz ->
        if (harmonicHz in 1.0..maxDisplayHz) {
            val hx = ((harmonicHz / maxDisplayHz) * size.width).toFloat()
            val isFund = idx == 0
            drawLine(
                color = if (isFund) FlukeYellow else FlukeYellow.copy(alpha = 0.55f),
                start = Offset(hx, 0f),
                end = Offset(hx, accelHeight),
                strokeWidth = if (isFund) 2.4f else 1.2f,
                pathEffect = if (isFund) null else dash,
            )
            if (isFund) {
                drawCircle(color = FlukeYellow, radius = 6f, center = Offset(hx, 10f))
            }
            drawMarkerBadge(textMeasurer, "${idx + 1}X", hx, 4f, FlukeYellow, size.width)
        }
    }
}

private fun DrawScope.drawFaultCursors(
    cursors: FaultCursorFrequencies,
    visibility: FaultCursorVisibility,
    maxDisplayHz: Double,
    textMeasurer: TextMeasurer,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
    val items = buildList {
        if (visibility.showBpfo) add("BPFO" to (cursors.bpfoHz to CursorBpfoColor))
        if (visibility.showBpfi) add("BPFI" to (cursors.bpfiHz to CursorBpfiColor))
        if (visibility.showBsf) add("BSF" to (cursors.bsfHz to CursorBsfColor))
        if (visibility.showFtf) add("FTF" to (cursors.ftfHz to CursorFtfColor))
        if (visibility.showBpf) add("BPF" to (cursors.bpfHz to CursorBpfColor))
    }
    val badgeSampleHeight = textMeasurer.measure(
        text = "BPFO",
        style = TextStyle(fontFamily = RobotoMonoFamily, fontSize = 9.sp, fontWeight = FontWeight.Medium),
    ).size.height + 4f
    items.forEachIndexed { idx, (label, pair) ->
        val (freqHz, color) = pair
        if (freqHz in 1.0..maxDisplayHz) {
            val cx = ((freqHz / maxDisplayHz) * size.width).toFloat()
            drawLine(
                color = color.copy(alpha = 0.85f),
                start = Offset(cx, badgeSampleHeight),
                end = Offset(cx, size.height),
                strokeWidth = 1.6f,
                pathEffect = dash,
            )
            val rowY = badgeSampleHeight + 4f + (idx % 2) * (badgeSampleHeight + 2f)
            drawMarkerBadge(textMeasurer, label, cx, rowY, color, size.width)
        }
    }
}

private fun DrawScope.drawMarkerBadge(
    textMeasurer: TextMeasurer,
    label: String,
    x: Float,
    y: Float,
    color: Color,
    maxWidth: Float,
) {
    val result = textMeasurer.measure(
        text = label,
        style = TextStyle(
            fontFamily = RobotoMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF0A0F14),
        ),
    )
    val padX = 4f
    val boxW = result.size.width + padX * 2
    val boxH = result.size.height + 2f
    val clampedX = (x - boxW / 2f).coerceIn(2f, (maxWidth - boxW - 2f).coerceAtLeast(2f))
    drawRoundRect(
        color = color,
        topLeft = Offset(clampedX, y),
        size = Size(boxW, boxH),
        cornerRadius = CornerRadius(4f, 4f),
    )
    drawText(textLayoutResult = result, topLeft = Offset(clampedX + padX, y + 1f))
}
