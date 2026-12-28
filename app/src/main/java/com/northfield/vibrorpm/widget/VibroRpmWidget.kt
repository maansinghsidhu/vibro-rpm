package com.northfield.vibrorpm.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.northfield.vibrorpm.MainActivity
import com.northfield.vibrorpm.R
import com.northfield.vibrorpm.data.local.VibroRpmDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class VibroRpmWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val latest = withContext(Dispatchers.IO) {
            runCatching {
                VibroRpmDatabase.getInstance(context).vibroDao().getRecentInspections().firstOrNull()
            }.getOrNull()
        }

        val appName = context.getString(R.string.app_name)
        val emptyTitle = context.getString(R.string.widget_empty_title)
        val openLabel = context.getString(R.string.widget_open_workbench)

        provideContent {
            GlanceTheme {
                WidgetContent(
                    context = context,
                    appName = appName,
                    emptyTitle = emptyTitle,
                    openLabel = openLabel,
                    machineName = latest?.machineName,
                    rmsMmS = latest?.rmsVelocityMmS,
                    rpm = latest?.shaftRpm,
                    zoneCode = latest?.isoZoneCode,
                )
            }
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    appName: String,
    emptyTitle: String,
    openLabel: String,
    machineName: String?,
    rmsMmS: Double?,
    rpm: Double?,
    zoneCode: String?,
) {
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(android.graphics.Color.rgb(14, 19, 24)))
            .clickable(actionStartActivity(launchIntent))
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Horizontal.Start,
        ) {
            Text(
                text = appName,
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.rgb(229, 160, 13)),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                ),
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        if (machineName != null && rmsMmS != null && rpm != null && zoneCode != null) {
            Text(
                text = machineName,
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.rgb(238, 242, 246)),
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = String.format(Locale.US, "%.2f mm/s · Zone %s", rmsMmS, zoneCode),
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.rgb(79, 168, 245)),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                ),
            )
            Text(
                text = String.format(Locale.US, "1X: %.0f RPM", rpm),
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.rgb(168, 181, 196)),
                    fontSize = 12.sp,
                ),
            )
        } else {
            Text(
                text = emptyTitle,
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.rgb(238, 242, 246)),
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                ),
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = openLabel,
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.rgb(79, 168, 245)),
                    fontSize = 12.sp,
                ),
            )
        }
    }
}
