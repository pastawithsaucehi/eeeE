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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArcadeCityMap
import com.example.data.model.ArcadeSubMode
import com.example.data.model.PenArcadeState
import com.example.data.model.StylusTelemetrySample
import com.example.hardware.CityRaceMaps
import com.example.ui.components.CockpitCellData
import com.example.ui.components.ModeTelemetryMatrixRow
import com.example.ui.components.RawStylusCaptureOverlay
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale

/**
 * Bottom-Bar Mode ("Arcade"): S Pen Reflex Arcade, Particle FX Synth & Random Dare Roulette.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PenArcadeScreen(
    arcadeState: PenArcadeState,
    currentSample: StylusTelemetrySample,
    hqPinpointGuideEnabled: Boolean = true,
    onSelectSubMode: (ArcadeSubMode) -> Unit,
    onSelectCity: (ArcadeCityMap) -> Unit = {},
    onRollRandomDare: () -> Unit,
    onMotionEvent: (width: Float, height: Float, event: MotionEvent) -> Unit,
    onResetArcade: () -> Unit,
    onSaveScore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline
    val errorColor = MaterialTheme.colorScheme.error
    val bgColor = MaterialTheme.colorScheme.background

    val modeAccent = when (arcadeState.subMode) {
        ArcadeSubMode.TARGET_BLITZ -> primary
        ArcadeSubMode.FORCE_RIBBON -> VioletTilt
        ArcadeSubMode.DARE_ROULETTE -> tertiary
        ArcadeSubMode.HOVER_DEFUSE -> errorColor
        ArcadeSubMode.TILT_SLALOM -> secondary
        ArcadeSubMode.CITY_HQ_RACE -> primary
    }

    val pulseTransition = rememberInfiniteTransition(label = "arcade_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_ring"
    )

    var padW by remember { mutableFloatStateOf(0f) }
    var padH by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("pen_arcade_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Cyber-Arcade Hero Banner & Mode Switcher
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, modeAccent.copy(alpha = 0.85f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VioletTilt.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.surface,
                                primary.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "S Pen Reflex Arcade",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = arcadeState.statusBanner,
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = modeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (arcadeState.highScore > 0) {
                            StatusBadge(
                                text = "BEST ${arcadeState.highScore}",
                                color = VioletTilt,
                                compact = true
                            )
                        }
                        StatusBadge(
                            text = "${arcadeState.score} PTS",
                            color = secondary
                        )
                    }
                }

                // 5 Interactive Arcade Sub-Modes (all visible in 2-row grid without horizontal clipping)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArcadeSubMode.entries.forEach { mode ->
                        val active = arcadeState.subMode == mode
                        val chipColor = when (mode) {
                            ArcadeSubMode.TARGET_BLITZ -> primary
                            ArcadeSubMode.FORCE_RIBBON -> VioletTilt
                            ArcadeSubMode.DARE_ROULETTE -> tertiary
                            ArcadeSubMode.HOVER_DEFUSE -> errorColor
                            ArcadeSubMode.TILT_SLALOM -> secondary
                            ArcadeSubMode.CITY_HQ_RACE -> primary
                        }
                        val chipIcon = when (mode) {
                            ArcadeSubMode.TARGET_BLITZ -> Icons.Filled.GpsFixed
                            ArcadeSubMode.FORCE_RIBBON -> Icons.Filled.AutoAwesome
                            ArcadeSubMode.DARE_ROULETTE -> Icons.Filled.Casino
                            ArcadeSubMode.HOVER_DEFUSE -> Icons.Filled.Layers
                            ArcadeSubMode.TILT_SLALOM -> Icons.Filled.Explore
                            ArcadeSubMode.CITY_HQ_RACE -> Icons.Filled.Explore
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) chipColor.copy(alpha = 0.24f) else MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) chipColor else chipColor.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectSubMode(mode) }
                                .testTag("arcade_submode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = chipIcon,
                                    contentDescription = null,
                                    tint = if (active) chipColor else chipColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = if (active) chipColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (arcadeState.subMode == ArcadeSubMode.DARE_ROULETTE) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tertiary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, tertiary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = arcadeState.activeDare.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = tertiary
                                )
                                Text(
                                    text = "${arcadeState.dareProgressPct}%",
                                    style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                    color = if (arcadeState.dareProgressPct >= 100) secondary else tertiary
                                )
                            }
                            Text(
                                text = arcadeState.activeDare.ruleLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { (arcadeState.dareProgressPct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (arcadeState.dareProgressPct >= 100) secondary else tertiary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
                if (arcadeState.subMode == ArcadeSubMode.HOVER_DEFUSE) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Hover-Only Wire Defusal Charge",
                                style = MaterialTheme.typography.labelSmall,
                                color = errorColor
                            )
                            Text(
                                text = "${arcadeState.hoverDefusePct}%",
                                style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = secondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (arcadeState.hoverDefusePct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
                if (arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE) {
                    val activeTrack = CityRaceMaps.trackFor(arcadeState.selectedCity)
                    CityMapSelectorCard(
                        selectedCity = arcadeState.selectedCity,
                        bestRaceMs = arcadeState.cityBestRaceMs,
                        hqWins = arcadeState.cityHqWins,
                        checkpointsHit = arcadeState.cityCheckpointsHit,
                        totalCheckpoints = activeTrack.checkpoints.size.coerceAtLeast(1),
                        lastStarRating = arcadeState.cityLastStarRating,
                        onSelectCity = onSelectCity
                    )
                }
            }
        }

        // 2. Live Arcade 4-Cell Scoreboard
        ModeTelemetryMatrixRow(
            cells = listOf(
                CockpitCellData("SCORE", "${arcadeState.score}", secondary),
                CockpitCellData(
                    label = if (arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE) "HQ WINS" else "COMBO",
                    value = if (arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE) "${arcadeState.cityHqWins}" else "${arcadeState.combo}x",
                    color = primary
                ),
                CockpitCellData(
                    label = when (arcadeState.subMode) {
                        ArcadeSubMode.DARE_ROULETTE -> "DARES"
                        ArcadeSubMode.HOVER_DEFUSE -> "CORES"
                        ArcadeSubMode.TILT_SLALOM -> "GATES"
                        ArcadeSubMode.CITY_HQ_RACE -> "HITS"
                        else -> "POPS"
                    },
                    value = when (arcadeState.subMode) {
                        ArcadeSubMode.DARE_ROULETTE -> "${arcadeState.daresCleared}"
                        ArcadeSubMode.HOVER_DEFUSE -> "${arcadeState.coresDefused}"
                        ArcadeSubMode.TILT_SLALOM -> "${arcadeState.slalomGatesPassed}"
                        ArcadeSubMode.CITY_HQ_RACE -> "${arcadeState.cityBuildingsHit}"
                        else -> "${arcadeState.targetsPopped}"
                    },
                    color = if (arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE && arcadeState.cityBuildingsHit > 0) errorColor else tertiary
                ),
                CockpitCellData(
                    label = when {
                        arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE -> "TIME"
                        arcadeState.lastReactionMs > 0L -> "REACT"
                        else -> "FORCE"
                    },
                    value = when {
                        arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE -> {
                            val ms = if (arcadeState.cityRaceElapsedMs > 0L) arcadeState.cityRaceElapsedMs else arcadeState.cityBestRaceMs
                            if (ms > 0L) String.format(Locale.US, "%.2fs", ms / 1000.0) else "0.00s"
                        }
                        arcadeState.lastReactionMs > 0L -> "${arcadeState.lastReactionMs}ms"
                        else -> "${currentSample.pressureLevel4096}"
                    },
                    color = VioletTilt
                )
            ),
            accentColor = modeAccent,
            shape = RoundedCornerShape(8.dp)
        )

        // 3. Interactive Arcade Particle & Target Arena (or Giant 3D City Maze Map)
        val surfaceColor = MaterialTheme.colorScheme.surface
        val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = BorderStroke(1.5.dp, modeAccent.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE) 425.dp else 210.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { sz ->
                        padW = sz.width.toFloat()
                        padH = sz.height.toFloat()
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val step = 28.dp.toPx()
                    var gx = step
                    while (gx < w) {
                        drawLine(outline.copy(alpha = 0.12f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(outline.copy(alpha = 0.12f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += step
                    }

                    if (arcadeState.subMode != ArcadeSubMode.CITY_HQ_RACE) {
                        // Spark Ribbon & Particle Trail
                        val sparks = arcadeState.sparks
                        if (sparks.size >= 2) {
                            val ribbon = Path()
                            sparks.forEachIndexed { idx, sp ->
                                val sx = sp.normX * w
                                val sy = sp.normY * h
                                if (idx == 0) ribbon.moveTo(sx, sy) else ribbon.lineTo(sx, sy)
                            }
                            drawPath(
                                path = ribbon,
                                color = modeAccent.copy(alpha = 0.65f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        sparks.forEachIndexed { idx, sp ->
                            val frac = (idx + 1).toFloat() / sparks.size.coerceAtLeast(1).toFloat()
                            val col = when (idx % 4) {
                                0 -> primary
                                1 -> secondary
                                2 -> VioletTilt
                                else -> tertiary
                            }
                            val center = Offset(sp.normX * w, sp.normY * h)
                            drawCircle(
                                color = col.copy(alpha = (frac * 0.55f).coerceIn(0.08f, 0.65f)),
                                radius = sp.radius * (0.45f + frac * 0.65f),
                                center = center
                            )
                        }
                    }

                    // Last pop burst shockwave ring
                    val bx = arcadeState.lastBurstNormX
                    val by = arcadeState.lastBurstNormY
                    if (bx != null && by != null) {
                        drawCircle(
                            color = secondary.copy(alpha = 0.45f),
                            radius = 28.dp.toPx() * pulseScale,
                            center = Offset(bx * w, by * h),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                        )
                    }

                    // Active Target in Target Blitz, Hover Defuse, and Tilt Slalom
                    when (arcadeState.subMode) {
                        ArcadeSubMode.CITY_HQ_RACE -> {
                            val track = CityRaceMaps.trackFor(arcadeState.selectedCity)
                            drawCityHqRaceMap(
                                track = track,
                                arcadeState = arcadeState,
                                pulseScale = pulseScale,
                                hqPinpointGuideEnabled = hqPinpointGuideEnabled,
                                primary = primary,
                                secondary = secondary,
                                tertiary = tertiary,
                                errorColor = errorColor,
                                surfaceColor = surfaceColor,
                                surfaceVariantColor = surfaceVariantColor,
                                onSurfaceColor = onSurfaceColor,
                                outlineColor = outline
                            )
                        }

                        ArcadeSubMode.TARGET_BLITZ -> {
                            val tx = arcadeState.targetNormX * w
                            val ty = arcadeState.targetNormY * h
                            val baseR = 20.dp.toPx()
                            drawCircle(
                                color = primary.copy(alpha = 0.22f),
                                radius = baseR * pulseScale,
                                center = Offset(tx, ty)
                            )
                            drawCircle(
                                color = primary,
                                radius = baseR,
                                center = Offset(tx, ty),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            drawCircle(secondary, radius = 6.dp.toPx(), center = Offset(tx, ty))
                            drawLine(primary, Offset(tx - baseR - 6f, ty), Offset(tx + baseR + 6f, ty), 2f)
                            drawLine(primary, Offset(tx, ty - baseR - 6f), Offset(tx, ty + baseR + 6f), 2f)
                        }

                        ArcadeSubMode.HOVER_DEFUSE -> {
                            val tx = arcadeState.targetNormX * w
                            val ty = arcadeState.targetNormY * h
                            val coreR = 26.dp.toPx()
                            drawCircle(
                                color = errorColor.copy(alpha = 0.24f),
                                radius = coreR * pulseScale,
                                center = Offset(tx, ty)
                            )
                            drawCircle(
                                color = errorColor.copy(alpha = 0.45f),
                                radius = coreR * 1.45f,
                                center = Offset(tx, ty),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                )
                            )
                            drawCircle(
                                color = errorColor,
                                radius = coreR,
                                center = Offset(tx, ty),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            if (arcadeState.hoverDefusePct > 0) {
                                drawArc(
                                    color = secondary,
                                    startAngle = -90f,
                                    sweepAngle = (arcadeState.hoverDefusePct / 100f) * 360f,
                                    useCenter = false,
                                    topLeft = Offset(tx - coreR - 5f, ty - coreR - 5f),
                                    size = Size((coreR + 5f) * 2f, (coreR + 5f) * 2f),
                                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            drawCircle(tertiary, radius = 6.dp.toPx(), center = Offset(tx, ty))
                        }

                        ArcadeSubMode.TILT_SLALOM -> {
                            val gx = arcadeState.targetNormX * w
                            val gy = arcadeState.targetNormY * h
                            val gateHalf = 26.dp.toPx()
                            drawLine(
                                color = secondary.copy(alpha = 0.28f),
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                            drawCircle(
                                color = secondary.copy(alpha = 0.18f),
                                radius = gateHalf * pulseScale,
                                center = Offset(gx, gy)
                            )
                            drawLine(
                                color = secondary,
                                start = Offset(gx, gy - gateHalf),
                                end = Offset(gx, gy + gateHalf),
                                strokeWidth = 3.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                            )
                            drawCircle(secondary, radius = 7.dp.toPx(), center = Offset(gx, gy - gateHalf))
                            drawCircle(primary, radius = 7.dp.toPx(), center = Offset(gx, gy + gateHalf))
                        }

                        else -> Unit
                    }

                    // Live S Pen cursor
                    if (currentSample.isHovering || currentSample.isContact) {
                        val cx = currentSample.x.coerceIn(0f, w)
                        val cy = currentSample.y.coerceIn(0f, h)
                        drawCircle(
                            color = if (currentSample.isHovering) primary else secondary,
                            radius = (10f + currentSample.pressure * 12f).dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(2.dp.toPx())
                        )
                    }
                }

                if (arcadeState.subMode == ArcadeSubMode.CITY_HQ_RACE) {
                    val activeTrack = CityRaceMaps.trackFor(arcadeState.selectedCity)
                    val (pScreenX, pScreenY) = CityRaceMaps.isoProject(arcadeState.cityPlayerU, arcadeState.cityPlayerV)
                    val (hScreenX, hScreenY) = CityRaceMaps.isoProject(activeTrack.hqNormX, activeTrack.hqNormY)
                    val bearingArrow = when {
                        hScreenX > pScreenX + 0.06f && hScreenY < pScreenY - 0.06f -> "↗"
                        hScreenX < pScreenX - 0.06f && hScreenY < pScreenY - 0.06f -> "↖"
                        hScreenX > pScreenX + 0.06f && hScreenY > pScreenY + 0.06f -> "↘"
                        hScreenX < pScreenX - 0.06f && hScreenY > pScreenY + 0.06f -> "↙"
                        hScreenX > pScreenX + 0.06f -> "→"
                        hScreenX < pScreenX - 0.06f -> "←"
                        hScreenY < pScreenY - 0.06f -> "↑"
                        else -> "↓"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = surfaceColor.copy(alpha = 0.90f),
                        border = BorderStroke(1.2.dp, errorColor.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .testTag("arcade_hq_pinpoint_hud")
                    ) {
                        Text(
                            text = if (hqPinpointGuideEnabled) {
                                "HQ PINPOINT • ${arcadeState.cityDistanceMeters}m $bearingArrow"
                            } else {
                                "GOOGLE HQ • ${arcadeState.cityDistanceMeters}m"
                            },
                            style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                            color = errorColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = when (arcadeState.subMode) {
                        ArcadeSubMode.TARGET_BLITZ -> "${arcadeState.targetRule} • Popped: ${arcadeState.targetsPopped}"
                        ArcadeSubMode.FORCE_RIBBON -> String.format(Locale.US, "PARTICLE SYNTH • Sparks: %d", arcadeState.totalParticlesEmitted)
                        ArcadeSubMode.DARE_ROULETTE -> "${arcadeState.activeDare.title} • ${arcadeState.dareProgressPct}%"
                        ArcadeSubMode.HOVER_DEFUSE -> "HOVER CORE WITHOUT TOUCHING • Defused: ${arcadeState.coresDefused}"
                        ArcadeSubMode.TILT_SLALOM -> "SWIPE THROUGH SLALOM GATES WITH TILT ≥${arcadeState.gateTargetTiltDeg.toInt()}° • Gates: ${arcadeState.slalomGatesPassed}"
                        ArcadeSubMode.CITY_HQ_RACE -> {
                            val t = CityRaceMaps.trackFor(arcadeState.selectedCity)
                            "3D MAZE • CP ${arcadeState.cityCheckpointsHit}/${t.checkpoints.size.coerceAtLeast(1)} • STEER STREETS TO GOOGLE HQ!"
                        }
                    },
                    style = MonoMetricStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = modeAccent,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(8.dp)
                )

                RawStylusCaptureOverlay(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("arcade_play_pad"),
                    onMotionEvent = { ev -> onMotionEvent(padW, padH, ev) }
                )
            }
        }

        // 4. Arcade Actions
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = onRollRandomDare,
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = tertiary),
                modifier = Modifier.testTag("arcade_roll_dare_button")
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Roll Random Dare")
            }
            OutlinedButton(
                onClick = onResetArcade,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.testTag("arcade_reset_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
            OutlinedButton(
                onClick = onSaveScore,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.testTag("arcade_save_report_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Score")
            }
        }
    }
}
