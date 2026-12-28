package com.northfield.vibrorpm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.vibrorpm.R
import com.northfield.vibrorpm.domain.IsoMachineClass
import com.northfield.vibrorpm.domain.IsoSeverityZone
import com.northfield.vibrorpm.ui.theme.IsoZoneAGreenDark
import com.northfield.vibrorpm.ui.theme.IsoZoneAGreenLight
import com.northfield.vibrorpm.ui.theme.IsoZoneBBlueDark
import com.northfield.vibrorpm.ui.theme.IsoZoneBBlueLight
import com.northfield.vibrorpm.ui.theme.IsoZoneCAmberDark
import com.northfield.vibrorpm.ui.theme.IsoZoneCAmberLight
import com.northfield.vibrorpm.ui.theme.IsoZoneDRedDark
import com.northfield.vibrorpm.ui.theme.IsoZoneDRedLight
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IsoSeverityMeterBar(
    rmsVelocityMmS: Double,
    peakAccelG: Float,
    detectedRpm: Double,
    effectiveRpm: Double,
    isRpmLocked: Boolean,
    isoZone: IsoSeverityZone,
    isoClass: IsoMachineClass,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val zoneColor = isoZoneColor(isoZone, isDark)
    val zoneLabel = when (isoZone) {
        IsoSeverityZone.ZONE_A_GOOD -> stringResource(R.string.zone_a_good)
        IsoSeverityZone.ZONE_B_SATISFACTORY -> stringResource(R.string.zone_b_satisfactory)
        IsoSeverityZone.ZONE_C_UNSATISFACTORY -> stringResource(R.string.zone_c_unsatisfactory)
        IsoSeverityZone.ZONE_D_UNACCEPTABLE -> stringResource(R.string.zone_d_unacceptable)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.label_iso_severity),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = String.format(Locale.US, "%.2f mm/s RMS", rmsVelocityMmS),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("txt_rms_velocity"),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.5.dp, zoneColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "$zoneLabel · ${isoClass.code}",
                    style = MaterialTheme.typography.labelLarge,
                    color = zoneColor,
                    modifier = Modifier.testTag("txt_iso_zone"),
                )
            }
        }

        // 4-band ISO 10816 severity bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val activeIndex = isoZone.ordinal
            val colors = listOf(
                isoZoneColor(IsoSeverityZone.ZONE_A_GOOD, isDark),
                isoZoneColor(IsoSeverityZone.ZONE_B_SATISFACTORY, isDark),
                isoZoneColor(IsoSeverityZone.ZONE_C_UNSATISFACTORY, isDark),
                isoZoneColor(IsoSeverityZone.ZONE_D_UNACCEPTABLE, isDark),
            )
            colors.forEachIndexed { idx, bandColor ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (idx <= activeIndex) bandColor else bandColor.copy(alpha = 0.18f)),
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${stringResource(R.string.label_shaft_rpm)}: ${effectiveRpm.toInt()} ${if (isRpmLocked) "LOCK" else "AUTO"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("txt_effective_rpm"),
            )
            val accelStr = String.format(Locale.US, "%.3f", peakAccelG)
            Text(
                text = "${stringResource(R.string.label_peak_accel)}: $accelStr g (est ${detectedRpm.toInt()})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun isoZoneColor(zone: IsoSeverityZone, isDark: Boolean): Color = when (zone) {
    IsoSeverityZone.ZONE_A_GOOD -> if (isDark) IsoZoneAGreenDark else IsoZoneAGreenLight
    IsoSeverityZone.ZONE_B_SATISFACTORY -> if (isDark) IsoZoneBBlueDark else IsoZoneBBlueLight
    IsoSeverityZone.ZONE_C_UNSATISFACTORY -> if (isDark) IsoZoneCAmberDark else IsoZoneCAmberLight
    IsoSeverityZone.ZONE_D_UNACCEPTABLE -> if (isDark) IsoZoneDRedDark else IsoZoneDRedLight
}
