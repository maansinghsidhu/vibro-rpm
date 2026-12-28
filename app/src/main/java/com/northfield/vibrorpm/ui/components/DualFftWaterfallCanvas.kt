package com.northfield.vibrorpm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import com.northfield.vibrorpm.ui.theme.CursorBpfColor
import com.northfield.vibrorpm.ui.theme.CursorBpfiColor
import com.northfield.vibrorpm.ui.theme.CursorBpfoColor
import com.northfield.vibrorpm.ui.theme.CursorBsfColor
import com.northfield.vibrorpm.ui.theme.CursorFtfColor
import com.northfield.vibrorpm.ui.theme.FlukeYellow
import com.northfield.vibrorpm.ui.theme.OscilloscopeBlue
import com.northfield.vibrorpm.ui.theme.RobotoMonoFamily
import kotlin.math.roundToInt

data class FaultCursorVisibility(
    val showBpfo: Boolean = true,
    val showBpfi: Boolean = true,
    val showBsf: Boolean = false,
    val showFtf: Boolean = false,
    val showBpf: Boolean = true,
)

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
    val gridColor = Color(0xFF23303D)
    val accelLabel = stringResource(R.string.label_canvas_accel_band)
    val acousticLabel = stringResource(R.string.label_canvas_acoustic_band)
    val dragHint = stringResource(R.string.label_drag_rpm_hint)

    var lastDetentRpm by remember { mutableFloatStateOf(cursors.rpm.toFloat()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(canvasBg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = accelLabel,
                style = MaterialTheme.typography.labelSmall,
                color = FlukeYellow,
            )
            Text(
                text = "1X=${cursors.rpm.roundToInt()} RPM (${String.format("%.1f", cursors.shaftHz)} Hz)",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFE2E8F0),
            )
        }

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
                        val deltaHz = dragAmount * hzPerPx
                        val currentHz = (cursors.rpm / 60.0) + deltaHz
                        val nextRpm = (currentHz * 60.0).coerceIn(300.0, 6000.0)
                        if (kotlin.math.abs(nextRpm - lastDetentRpm) >= 15.0) {
                            lastDetentRpm = nextRpm.toFloat()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onRpmDragged(nextRpm)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 4f || h <= 4f) return@Canvas

                val accelHeight = h * 0.43f
                val waterfallTop = accelHeight + 4f
                val waterfallHeight = h * 0.22f
                val acousticTop = waterfallTop + waterfallHeight + 6f
                val acousticHeight = h - acousticTop

                // Frequency gridlines (every 100 Hz)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (hz in 50..350 step 50) {
                    val x = ((hz / maxDisplayHz) * w).toFloat()
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = if (hz % 100 == 0) 1.4f else 0.7f,
                        pathEffect = if (hz % 100 == 0) null else dashEffect,
                    )
                }

                // Band separator lines
                drawLine(
                    color = gridColor,
                    start = Offset(0f, accelHeight),
                    end = Offset(w, accelHeight),
                    strokeWidth = 1.5f,
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, acousticTop - 2f),
                    end = Offset(w, acousticTop - 2f),
                    strokeWidth = 1.5f,
                )

                // 1. Accelerometer Velocity FFT Trace (mm/s)
                val accelBins = snapshot.accelBinsMmS
                val accelDf = snapshot.accelFreqResolutionHz.coerceAtLeast(0.1)
                val maxVel = (accelBins.maxOrNull() ?: 1f).coerceAtLeast(2.5f)
                if (accelBins.size > 2) {
                    val linePath = Path()
                    val fillPath = Path()
                    var started = false
                    var lastX = 0f
                    for (k in 1 until accelBins.size) {
                        val freq = k * accelDf
                        if (freq > maxDisplayHz) break
                        val x = ((freq / maxDisplayHz) * w).toFloat()
                        val normY = (accelBins[k] / maxVel).coerceIn(0f, 1f)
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
                        drawPath(
                            path = linePath,
                            color = FlukeYellow,
                            style = Stroke(width = 2.4f, cap = StrokeCap.Round),
                        )
                    }
                }

                // 2. Scrolling Waterfall Heatmap
                val rows = waterfallHistory.take(14)
                if (rows.isNotEmpty()) {
                    val rowH = waterfallHeight / 14f
                    rows.forEachIndexed { rowIdx, bins ->
                        val cols = bins.size.coerceAtLeast(1)
                        val colW = w / cols
                        val y = waterfallTop + rowIdx * rowH
                        for (c in 0 until cols) {
                            val intensity = (bins[c] / maxVel).coerceIn(0f, 1f)
                            val cellColor = when {
                                intensity > 0.65f -> Color(0xFFEF4444).copy(alpha = 0.85f)
                                intensity > 0.35f -> FlukeYellow.copy(alpha = 0.75f)
                                intensity > 0.12f -> OscilloscopeBlue.copy(alpha = 0.55f)
                                else -> Color(0xFF13202E)
                            }
                            drawRect(
                                color = cellColor,
                                topLeft = Offset(c * colW, y),
                                size = Size(colW + 0.5f, rowH),
                            )
                        }
                    }
                }

                // 3. Acoustic Mic FFT Trace (dBFS, 0..2000 Hz mapped cleanly)
                val acBins = snapshot.acousticBinsDb
                val acDf = snapshot.acousticFreqResolutionHz.coerceAtLeast(0.1)
                val acMaxHz = maxDisplayHz * 5.0 // 2000 Hz full acoustic band
                if (acBins.size > 2) {
                    val acPath = Path()
                    var acStarted = false
                    for (k in 1 until acBins.size) {
                        val freq = k * acDf
                        if (freq > acMaxHz) break
                        val x = ((freq / acMaxHz) * w).toFloat()
                        val normDb = ((acBins[k] + 96f) / 96f).coerceIn(0f, 1f)
                        val y = acousticTop + acousticHeight - 4f - normDb * (acousticHeight - 10f)
                        if (!acStarted) {
                            acPath.moveTo(x, y)
                            acStarted = true
                        } else {
                            acPath.lineTo(x, y)
                        }
                    }
                    if (acStarted) {
                        drawPath(
                            path = acPath,
                            color = OscilloscopeBlue,
                            style = Stroke(width = 2.0f, cap = StrokeCap.Round),
                        )
                    }
                }

                // 4. Draggable 1X–5X Shaft Harmonic Comb
                cursors.harmonicsHz.forEachIndexed { idx, harmonicHz ->
                    if (harmonicHz in 1.0..maxDisplayHz) {
                        val hx = ((harmonicHz / maxDisplayHz) * w).toFloat()
                        val isFundamental = idx == 0
                        drawLine(
                            color = if (isFundamental) FlukeYellow else FlukeYellow.copy(alpha = 0.55f),
                            start = Offset(hx, 0f),
                            end = Offset(hx, accelHeight),
                            strokeWidth = if (isFundamental) 2.4f else 1.2f,
                            pathEffect = if (isFundamental) null else dashEffect,
                        )
                        if (isFundamental) {
                            drawCircle(
                                color = FlukeYellow,
                                radius = 6f,
                                center = Offset(hx, 10f),
                            )
                        }
                        drawMarkerBadge(
                            textMeasurer = textMeasurer,
                            label = "${idx + 1}X",
                            x = hx,
                            y = 4f,
                            color = FlukeYellow,
                            maxWidth = w,
                        )
                    }
                }

                // 5. Bearing & Blade-Pass Fault Cursors
                val activeCursors = buildList {
                    if (cursorVisibility.showBpfo) add("BPFO" to (cursors.bpfoHz to CursorBpfoColor))
                    if (cursorVisibility.showBpfi) add("BPFI" to (cursors.bpfiHz to CursorBpfiColor))
                    if (cursorVisibility.showBsf) add("BSF" to (cursors.bsfHz to CursorBsfColor))
                    if (cursorVisibility.showFtf) add("FTF" to (cursors.ftfHz to CursorFtfColor))
                    if (cursorVisibility.showBpf) add("BPF" to (cursors.bpfHz to CursorBpfColor))
                }

                activeCursors.forEachIndexed { index, (label, pair) ->
                    val (freqHz, color) = pair
                    if (freqHz in 1.0..maxDisplayHz) {
                        val cx = ((freqHz / maxDisplayHz) * w).toFloat()
                        drawLine(
                            color = color.copy(alpha = 0.85f),
                            start = Offset(cx, 18f),
                            end = Offset(cx, h),
                            strokeWidth = 1.6f,
                            pathEffect = dashEffect,
                        )
                        val rowY = 22f + (index % 2) * 18f
                        drawMarkerBadge(
                            textMeasurer = textMeasurer,
                            label = label,
                            x = cx,
                            y = rowY,
                            color = color,
                            maxWidth = w,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = acousticLabel,
                style = MaterialTheme.typography.labelSmall,
                color = OscilloscopeBlue,
            )
            Text(
                text = dragHint,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMarkerBadge(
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
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
    )
    drawText(
        textLayoutResult = result,
        topLeft = Offset(clampedX + padX, y + 1f),
    )
}
