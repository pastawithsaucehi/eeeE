package com.example.ui.screens

import android.view.MotionEvent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Pen3DAttitudeState
import com.example.data.model.StylusTelemetrySample
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Pen3DAttitudeLabScreen(
    state: Pen3DAttitudeState,
    currentSample: StylusTelemetrySample,
    onMotionEvent: (MotionEvent) -> Unit,
    onToggleAutoOrbit: () -> Unit,
    onReset: () -> Unit,
    onSaveReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface

    val orbitTransition = rememberInfiniteTransition(label = "pen_3d_orbit")
    val orbitDeg by orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pen_orbit_angle"
    )

    val effectiveAzimuth = if (state.sampleCount == 0 && state.autoOrbitEnabled) orbitDeg else state.azimuthDeg
    val effectiveTilt = if (state.sampleCount == 0 && state.autoOrbitEnabled) 26f else state.tiltDeg

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(10.dp)
            .testTag("pen_3d_attitude_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = surface,
            border = BorderStroke(1.4.dp, VioletTilt.copy(alpha = 0.78f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VioletTilt.copy(alpha = 0.16f),
                                surface,
                                primary.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = VioletTilt, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "3D Pen Attitude & Hover Arena",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusBadge(
                        text = "${state.sectorsVisited.size}/12 SEC",
                        color = VioletTilt,
                        compact = true
                    )
                }

                ModeTelemetryMatrixRow(
                    cells = listOf(
                        CockpitCellData("TILT", String.format(Locale.US, "%.1f°", state.tiltDeg), VioletTilt),
                        CockpitCellData("AZIMUTH", String.format(Locale.US, "%.0f°", state.azimuthDeg), primary),
                        CockpitCellData("HOVER Z", String.format(Locale.US, "%.1fmm", state.hoverMm), secondary),
                        CockpitCellData("MAX TILT", String.format(Locale.US, "%.1f°", state.maxTiltObservedDeg), tertiary)
                    ),
                    accentColor = VioletTilt,
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }

        // 3D Volumetric Stylus Stage
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.4.dp, primary.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .testTag("pen_3d_stage_pad")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.64f
                    val planeRx = minOf(size.width, size.height) * 0.38f
                    val planeRy = planeRx * 0.44f
                    val dash = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)

                    // 1. Perspective Glass Digitizer Pad Ellipse + 12 Azimuth Sectors
                    for (ring in 1..3) {
                        val f = ring / 3f
                        drawOval(
                            color = outline.copy(alpha = 0.22f * f),
                            topLeft = Offset(cx - planeRx * f, cy - planeRy * f),
                            size = androidx.compose.ui.geometry.Size(planeRx * 2f * f, planeRy * 2f * f),
                            style = Stroke(1.2.dp.toPx(), pathEffect = if (ring == 2) dash else null)
                        )
                    }
                    for (sec in 0 until 12) {
                        val aRad = sec * (PI / 6.0)
                        val ex = cx + (cos(aRad) * planeRx).toFloat()
                        val ey = cy + (sin(aRad) * planeRy).toFloat()
                        val hit = state.sectorsVisited.contains(sec)
                        drawLine(
                            color = if (hit) secondary.copy(alpha = 0.65f) else outline.copy(alpha = 0.16f),
                            start = Offset(cx, cy),
                            end = Offset(ex, ey),
                            strokeWidth = if (hit) 2.dp.toPx() else 1.dp.toPx()
                        )
                    }

                    // 2. Nib Hover Height Elevation Lift
                    val hoverLiftPx = (state.hoverMm.coerceIn(0f, 18f) * 3.2.dp.toPx())
                    val nibPos = Offset(cx, cy - hoverLiftPx)

                    // Ground shadow Directly below nib
                    drawCircle(
                        color = onSurface.copy(alpha = 0.26f),
                        radius = (7.dp.toPx() + currentSample.pressure * 8.dp.toPx()),
                        center = Offset(cx, cy)
                    )
                    if (hoverLiftPx > 2f) {
                        drawLine(
                            color = primary.copy(alpha = 0.6f),
                            start = Offset(cx, cy),
                            end = nibPos,
                            strokeWidth = 1.6.dp.toPx(),
                            pathEffect = dash
                        )
                    }

                    // 3. 3D Stylus Barrel Extrusion from Tilt & Azimuth
                    val tiltRad = (effectiveTilt.coerceIn(0f, 75f) * PI / 180.0)
                    val azRad = (effectiveAzimuth * PI / 180.0)
                    val barrelLen = minOf(size.width, size.height) * 0.44f
                    val radialSpan = (sin(tiltRad) * barrelLen).toFloat()
                    val verticalSpan = (cos(tiltRad) * barrelLen * 0.85f).toFloat()

                    val topX = nibPos.x + (cos(azRad) * radialSpan).toFloat()
                    val topY = nibPos.y - verticalSpan + (sin(azRad) * radialSpan * 0.44f).toFloat()
                    val barrelTop = Offset(topX, topY)

                    // Collar joint (conical nib neck)
                    val neck = Offset(
                        nibPos.x + (barrelTop.x - nibPos.x) * 0.16f,
                        nibPos.y + (barrelTop.y - nibPos.y) * 0.16f
                    )

                    // Drop shadow on floor
                    val shadowTip = Offset(topX, cy + (sin(azRad) * radialSpan * 0.44f).toFloat())
                    drawLine(
                        color = onSurface.copy(alpha = 0.16f),
                        start = Offset(cx, cy),
                        end = shadowTip,
                        strokeWidth = 10.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Outer Metallic Barrel Body + Glowing Rim + Pocket Clip
                    drawLine(
                        color = VioletTilt.copy(alpha = 0.45f),
                        start = neck,
                        end = barrelTop,
                        strokeWidth = 18.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = surface,
                        start = neck,
                        end = barrelTop,
                        strokeWidth = 12.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = primary,
                        start = neck,
                        end = barrelTop,
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Nib Cone
                    val dx = barrelTop.x - nibPos.x
                    val dy = barrelTop.y - nibPos.y
                    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
                    val perpX = -dy / len
                    val perpY = dx / len
                    val conePath = Path().apply {
                        moveTo(nibPos.x, nibPos.y)
                        lineTo(neck.x + perpX * 6.dp.toPx(), neck.y + perpY * 6.dp.toPx())
                        lineTo(neck.x - perpX * 6.dp.toPx(), neck.y - perpY * 6.dp.toPx())
                        close()
                    }
                    drawPath(conePath, color = secondary)
                    drawCircle(tertiary, radius = 4.dp.toPx(), center = nibPos)
                    drawCircle(primary, radius = 5.dp.toPx(), center = barrelTop)
                }

                RawStylusCaptureOverlay(
                    onMotionEvent = onMotionEvent,
                    modifier = Modifier.fillMaxSize()
                )

                Text(
                    text = if (state.sampleCount == 0) "Touch, hover & tilt S Pen in circles above" else "Tracking 3D Nib Attitude (${state.sampleCount} pts)",
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = primary,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Idle 3D Demo Orbit", style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = state.autoOrbitEnabled,
                    onCheckedChange = { onToggleAutoOrbit() },
                    modifier = Modifier.testTag("pen_3d_orbit_switch")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(1f).testTag("pen_3d_reset_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
            Button(
                onClick = onSaveReport,
                modifier = Modifier.weight(1f).testTag("pen_3d_save_button"),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save 3D Log")
            }
        }
    }
}
