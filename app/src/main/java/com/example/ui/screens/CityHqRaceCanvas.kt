package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArcadeCityMap
import com.example.data.model.CityBuildingBlock
import com.example.data.model.CityRaceTrack
import com.example.data.model.PenArcadeState
import com.example.hardware.CityRaceMaps
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.VioletTilt
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityMapSelectorCard(
    selectedCity: ArcadeCityMap,
    bestRaceMs: Long,
    hqWins: Int,
    checkpointsHit: Int = 0,
    totalCheckpoints: Int = 2,
    lastStarRating: Int = 0,
    onSelectCity: (ArcadeCityMap) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val outline = MaterialTheme.colorScheme.outline

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = primary.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationCity,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "3D MAZE • ${selectedCity.cityName} -> ${selectedCity.hqTitle}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val stars = if (lastStarRating > 0) " " + "★".repeat(lastStarRating.coerceIn(1, 3)) else ""
                Text(
                    text = if (bestRaceMs > 0L) {
                        String.format(Locale.US, "BEST %.2fs • %dW%s", bestRaceMs / 1000.0, hqWins, stars)
                    } else {
                        "CP $checkpointsHit/$totalCheckpoints • 3D MAZE"
                    },
                    style = MonoMetricStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = secondary
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ArcadeCityMap.entries.forEach { city ->
                    val active = city == selectedCity
                    val cityTint = when (city) {
                        ArcadeCityMap.TOKYO -> primary
                        ArcadeCityMap.MOUNTAIN_VIEW -> secondary
                        ArcadeCityMap.NEW_YORK -> VioletTilt
                        ArcadeCityMap.LONDON -> tertiary
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) cityTint.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (active) 1.4.dp else 1.dp,
                            color = if (active) cityTint else outline.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectCity(city) }
                            .testTag("arcade_city_${city.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = city.cityName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) cityTint else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

fun DrawScope.drawCityHqRaceMap(
    track: CityRaceTrack,
    arcadeState: PenArcadeState,
    pulseScale: Float,
    hqPinpointGuideEnabled: Boolean = true,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    errorColor: Color,
    surfaceColor: Color,
    surfaceVariantColor: Color,
    onSurfaceColor: Color,
    outlineColor: Color
) {
    val w = size.width
    val h = size.height
    fun pt(u: Float, v: Float, elev: Float = 0f): Offset {
        val (sx, sy) = CityRaceMaps.isoProject(u, v, elev)
        return Offset(sx * w, sy * h)
    }

    val dashLane = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    val dashRoute = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

    // 1. 3D Isometric Ground Diorama Platform + Extruded Slab Depth
    val c00 = pt(0f, 0f)
    val c10 = pt(1f, 0f)
    val c11 = pt(1f, 1f)
    val c01 = pt(0f, 1f)
    val slabDepth = 0.045f
    val b10 = pt(1f, 0f, -slabDepth)
    val b11 = pt(1f, 1f, -slabDepth)
    val b01 = pt(0f, 1f, -slabDepth)

    val groundDeck = Path().apply {
        moveTo(c00.x, c00.y)
        lineTo(c10.x, c10.y)
        lineTo(c11.x, c11.y)
        lineTo(c01.x, c01.y)
        close()
    }
    drawPath(groundDeck, color = surfaceVariantColor.copy(alpha = 0.42f))
    drawPath(groundDeck, color = outlineColor.copy(alpha = 0.45f), style = Stroke(1.4.dp.toPx()))

    // Front-left slab wall (0,1)->(1,1)
    val leftSlabWall = Path().apply {
        moveTo(c01.x, c01.y)
        lineTo(c11.x, c11.y)
        lineTo(b11.x, b11.y)
        lineTo(b01.x, b01.y)
        close()
    }
    drawPath(leftSlabWall, color = primary.copy(alpha = 0.14f))
    drawPath(leftSlabWall, color = outlineColor.copy(alpha = 0.45f), style = Stroke(1.dp.toPx()))

    // Front-right slab wall (1,0)->(1,1)
    val rightSlabWall = Path().apply {
        moveTo(c10.x, c10.y)
        lineTo(c11.x, c11.y)
        lineTo(b11.x, b11.y)
        lineTo(b10.x, b10.y)
        close()
    }
    drawPath(rightSlabWall, color = VioletTilt.copy(alpha = 0.14f))
    drawPath(rightSlabWall, color = outlineColor.copy(alpha = 0.45f), style = Stroke(1.dp.toPx()))

    // Subtle isometric grid lines inside the city board
    for (stepIdx in 1..4) {
        val t = stepIdx * 0.20f
        drawLine(outlineColor.copy(alpha = 0.14f), pt(t, 0f), pt(t, 1f), 1f)
        drawLine(outlineColor.copy(alpha = 0.14f), pt(0f, t), pt(1f, t), 1f)
    }

    // 2. Isometric Parks & Waterways
    track.parksAndRivers.forEach { zone ->
        val p0 = pt(zone.left, zone.top)
        val p1 = pt(zone.right, zone.top)
        val p2 = pt(zone.right, zone.bottom)
        val p3 = pt(zone.left, zone.bottom)
        val poly = Path().apply {
            moveTo(p0.x, p0.y)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
            lineTo(p3.x, p3.y)
            close()
        }
        val fill = if (zone.isWaterway) primary.copy(alpha = 0.22f) else secondary.copy(alpha = 0.18f)
        val edge = if (zone.isWaterway) primary.copy(alpha = 0.55f) else secondary.copy(alpha = 0.50f)
        drawPath(poly, color = fill)
        drawPath(poly, color = edge, style = Stroke(1.dp.toPx()))
    }

    // 3. Isometric Winding Maze Corridors
    track.streets.forEach { st ->
        val a = pt(st.startX, st.startY)
        val b = pt(st.endX, st.endY)
        val roadW = if (st.isPrimaryAvenue) 11.dp.toPx() else 7.5.dp.toPx()
        drawLine(
            color = surfaceColor.copy(alpha = 0.88f),
            start = a,
            end = b,
            strokeWidth = roadW + 3f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = surfaceVariantColor.copy(alpha = 0.92f),
            start = a,
            end = b,
            strokeWidth = roadW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = primary.copy(alpha = if (st.isPrimaryAvenue) 0.42f else 0.24f),
            start = a,
            end = b,
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = dashLane
        )
    }

    // 4. Suggested Isometric Breadcrumb Path
    val routePath = Path().apply {
        val sPt = pt(track.startNormX, track.startNormY)
        moveTo(sPt.x, sPt.y)
        val cps = track.checkpoints.ifEmpty {
            listOf(com.example.data.model.CityMazeCheckpoint(track.checkpointNormX, track.checkpointNormY, track.checkpointLabel))
        }
        cps.forEach { cp ->
            val cpPt = pt(cp.normX, cp.normY)
            lineTo(cpPt.x, cpPt.y)
        }
        val hqPt = pt(track.hqNormX, track.hqNormY)
        lineTo(hqPt.x, hqPt.y)
    }
    drawPath(
        path = routePath,
        color = primary.copy(alpha = 0.26f),
        style = Stroke(width = 1.6.dp.toPx(), pathEffect = dashRoute, cap = StrokeCap.Round)
    )

    // 5. Player Racing Path on the Isometric Floor (velocity-colored)
    val trail = arcadeState.cityTrail
    if (trail.size >= 2) {
        for (i in 1 until trail.size) {
            val (u0, v0) = trail[i - 1]
            val (u1, v1) = trail[i]
            val p0 = pt(u0, v0, 0.004f)
            val p1 = pt(u1, v1, 0.004f)
            val speedRatio = (kotlin.math.hypot(u1 - u0, v1 - v0) * 18f).coerceIn(0f, 1f)
            val segColor = if (speedRatio > 0.65f) primary else secondary
            drawLine(
                color = segColor.copy(alpha = 0.94f),
                start = p0,
                end = p1,
                strokeWidth = 3.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        val head = trail.last()
        val headScreen = pt(head.first, head.second, 0.012f)
        drawCircle(primary.copy(alpha = 0.35f), radius = 10.dp.toPx() * pulseScale, center = headScreen)
        drawCircle(secondary, radius = 4.5.dp.toPx(), center = headScreen)
    }

    val labelPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = 7.8.sp.toPx()
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }

    // 6. Depth-Sorted 3D Isometric Buildings (Painter's Algorithm back-to-front by u+v)
    val sortedBuildings = track.buildings.sortedBy { ((it.left + it.right) * 0.5f) + ((it.top + it.bottom) * 0.5f) }
    sortedBuildings.forEach { b ->
        drawIsometric3DBuilding(
            b = b,
            pt = ::pt,
            primary = primary,
            secondary = secondary,
            tertiary = tertiary,
            surfaceColor = surfaceColor,
            onSurfaceColor = onSurfaceColor,
            outlineColor = outlineColor,
            labelPaint = labelPaint
        )
    }

    // 7. 3D Start Pad Beacon
    val sBase = pt(track.startNormX, track.startNormY)
    val sTop = pt(track.startNormX, track.startNormY, 0.028f)
    drawCircle(secondary.copy(alpha = 0.24f), radius = 13.dp.toPx(), center = sBase)
    drawLine(secondary, sBase, sTop, strokeWidth = 2.5.dp.toPx())
    drawCircle(secondary, radius = 6.dp.toPx(), center = sTop)
    labelPaint.color = secondary.toArgb()
    drawContext.canvas.nativeCanvas.drawText("START", sTop.x, sTop.y - 9.dp.toPx(), labelPaint)

    // 8. 3D Checkpoint Beacons (CP1, CP2)
    val cps = track.checkpoints.ifEmpty {
        listOf(com.example.data.model.CityMazeCheckpoint(track.checkpointNormX, track.checkpointNormY, track.checkpointLabel))
    }
    cps.forEachIndexed { idx, cp ->
        val hit = idx < arcadeState.cityCheckpointsHit || (idx == 0 && arcadeState.cityCheckpointHit)
        val cpCol = if (hit) secondary else tertiary
        val cBase = pt(cp.normX, cp.normY)
        val cTop = pt(cp.normX, cp.normY, 0.048f)
        drawCircle(cpCol.copy(alpha = 0.24f), radius = 11.dp.toPx() * pulseScale, center = cBase)
        drawLine(cpCol, cBase, cTop, strokeWidth = 2.2.dp.toPx())
        drawCircle(cpCol, radius = 6.5.dp.toPx(), center = cTop, style = Stroke(2.dp.toPx()))
        drawCircle(if (hit) secondary else surfaceColor, radius = 3.5.dp.toPx(), center = cTop)
        labelPaint.color = cpCol.toArgb()
        drawContext.canvas.nativeCanvas.drawText(
            if (hit) "✓ CP${idx + 1}" else "CP${idx + 1}",
            cTop.x,
            cTop.y - 9.dp.toPx(),
            labelPaint
        )
    }

    // 9. Multi-Tier 3D Google HQ Skyscraper + 4-Color Spinning Beacon
    val hqU = track.hqNormX
    val hqV = track.hqNormY
    val hqFoot = 0.042f
    val hqBase = CityBuildingBlock(
        left = (hqU - hqFoot).coerceAtLeast(0.02f),
        top = (hqV - hqFoot).coerceAtLeast(0.02f),
        right = (hqU + hqFoot).coerceAtMost(0.98f),
        bottom = (hqV + hqFoot).coerceAtMost(0.98f),
        heightFactor = 0.92f,
        label = "",
        isLandmark = true
    )
    drawIsometric3DBuilding(
        b = hqBase,
        pt = ::pt,
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        surfaceColor = surfaceColor,
        onSurfaceColor = onSurfaceColor,
        outlineColor = primary,
        labelPaint = labelPaint,
        isGoogleHq = true
    )
    val hqBeacon = pt(hqU, hqV, 0.165f)
    val hqR = 13.dp.toPx()
    val arcBox = Size(hqR * 2f, hqR * 2f)
    val arcTopLeft = Offset(hqBeacon.x - hqR, hqBeacon.y - hqR)
    drawCircle(primary.copy(alpha = 0.18f), radius = hqR * 1.4f * pulseScale, center = hqBeacon)
    drawArc(errorColor, startAngle = -135f, sweepAngle = 90f, useCenter = false, topLeft = arcTopLeft, size = arcBox, style = Stroke(3.5.dp.toPx()))
    drawArc(primary, startAngle = -45f, sweepAngle = 90f, useCenter = false, topLeft = arcTopLeft, size = arcBox, style = Stroke(3.5.dp.toPx()))
    drawArc(secondary, startAngle = 45f, sweepAngle = 90f, useCenter = false, topLeft = arcTopLeft, size = arcBox, style = Stroke(3.5.dp.toPx()))
    drawArc(tertiary, startAngle = 135f, sweepAngle = 90f, useCenter = false, topLeft = arcTopLeft, size = arcBox, style = Stroke(3.5.dp.toPx()))
    drawCircle(surfaceColor, radius = 5.dp.toPx(), center = hqBeacon)
    drawCircle(primary, radius = 3.dp.toPx(), center = hqBeacon)
    labelPaint.color = primary.toArgb()
    labelPaint.textSize = 8.5.sp.toPx()
    drawContext.canvas.nativeCanvas.drawText("GOOGLE HQ", hqBeacon.x, hqBeacon.y - hqR - 4.dp.toPx(), labelPaint)

    // 9B. Bobbing 3D Google HQ Pinpoint Teardrop Marker
    val pinBobElev = 0.215f + (pulseScale - 1.0f) * 0.03f
    val pinTip = pt(hqU, hqV, 0.165f)
    val pinCenter = pt(hqU, hqV, pinBobElev)
    val pinHeadR = 11.dp.toPx()
    val pinPath = Path().apply {
        moveTo(pinTip.x, pinTip.y)
        lineTo(pinCenter.x - pinHeadR * 0.78f, pinCenter.y + pinHeadR * 0.25f)
        lineTo(pinCenter.x + pinHeadR * 0.78f, pinCenter.y + pinHeadR * 0.25f)
        close()
    }
    drawPath(pinPath, color = errorColor)
    drawCircle(errorColor, radius = pinHeadR, center = pinCenter)
    drawCircle(surfaceColor, radius = pinHeadR * 0.44f, center = pinCenter)
    drawCircle(errorColor.copy(alpha = 0.35f), radius = pinHeadR * 1.45f * pulseScale, center = pinCenter, style = Stroke(1.6.dp.toPx()))
    labelPaint.color = errorColor.toArgb()
    labelPaint.textSize = 9.sp.toPx()
    drawContext.canvas.nativeCanvas.drawText("GOOGLE HQ PIN", pinCenter.x, pinCenter.y - pinHeadR - 5.dp.toPx(), labelPaint)

    // 10. Live 3D Player Racer + HQ Pinpoint Directional Arrow & Sightline Laser
    val pU = arcadeState.cityPlayerU.coerceIn(0f, 1f)
    val pV = arcadeState.cityPlayerV.coerceIn(0f, 1f)
    val playerGround = pt(pU, pV, 0f)
    val playerHover = pt(pU, pV, 0.032f)

    if (hqPinpointGuideEnabled) {
        // Determine next active objective (next checkpoint, or Google HQ once checkpoints cleared)
        val nextObjective = if (arcadeState.cityCheckpointsHit < cps.size) {
            val cp = cps[arcadeState.cityCheckpointsHit]
            cp.normX to cp.normY
        } else {
            hqU to hqV
        }
        val objGround = pt(nextObjective.first, nextObjective.second, 0.02f)
        // Always draw subtle HQ laser sightline + vivid objective vector
        drawLine(
            color = errorColor.copy(alpha = 0.46f),
            start = playerHover,
            end = pinTip,
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
            cap = StrokeCap.Round
        )
        if (nextObjective.first != hqU || nextObjective.second != hqV) {
            drawLine(
                color = tertiary.copy(alpha = 0.65f),
                start = playerHover,
                end = objGround,
                strokeWidth = 2.2.dp.toPx(),
                pathEffect = dashRoute,
                cap = StrokeCap.Round
            )
        }

        // Compass ring around player + crisp directional pinpoint chevron aimed toward Google HQ
        val toHqDx = pinTip.x - playerHover.x
        val toHqDy = pinTip.y - playerHover.y
        val hqAngle = kotlin.math.atan2(toHqDy, toHqDx)
        val compassR = 20.dp.toPx()
        drawCircle(
            color = errorColor.copy(alpha = 0.40f),
            radius = compassR,
            center = playerHover,
            style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))
        )
        val tipDist = compassR + 11.dp.toPx()
        val arrowTip = Offset(
            playerHover.x + kotlin.math.cos(hqAngle) * tipDist,
            playerHover.y + kotlin.math.sin(hqAngle) * tipDist
        )
        val arrowLeft = Offset(
            playerHover.x + kotlin.math.cos(hqAngle - 0.34f) * (compassR - 1.dp.toPx()),
            playerHover.y + kotlin.math.sin(hqAngle - 0.34f) * (compassR - 1.dp.toPx())
        )
        val arrowRight = Offset(
            playerHover.x + kotlin.math.cos(hqAngle + 0.34f) * (compassR - 1.dp.toPx()),
            playerHover.y + kotlin.math.sin(hqAngle + 0.34f) * (compassR - 1.dp.toPx())
        )
        val arrowHead = Path().apply {
            moveTo(arrowTip.x, arrowTip.y)
            lineTo(arrowLeft.x, arrowLeft.y)
            lineTo(arrowRight.x, arrowRight.y)
            close()
        }
        drawPath(arrowHead, color = errorColor)
    }

    // Drop shadow under 3D Player Pod
    drawOval(
        color = onSurfaceColor.copy(alpha = 0.28f),
        topLeft = Offset(playerGround.x - 11.dp.toPx(), playerGround.y - 5.dp.toPx()),
        size = Size(22.dp.toPx(), 10.dp.toPx())
    )
    // Cyan anti-grav hover aura
    drawCircle(
        color = secondary.copy(alpha = 0.28f),
        radius = 15.dp.toPx() * pulseScale,
        center = playerHover
    )
    // 3D Extruded Player Hover-Pod (nose oriented along heading)
    val heading = arcadeState.cityPlayerHeadingRad
    val podLen = 13.dp.toPx()
    val podWing = 8.5.dp.toPx()
    val nose = Offset(
        playerHover.x + kotlin.math.cos(heading) * podLen,
        playerHover.y + kotlin.math.sin(heading) * podLen
    )
    val tailLeft = Offset(
        playerHover.x + kotlin.math.cos(heading + 2.42f) * podWing,
        playerHover.y + kotlin.math.sin(heading + 2.42f) * podWing
    )
    val tailCenter = Offset(
        playerHover.x - kotlin.math.cos(heading) * (podLen * 0.45f),
        playerHover.y - kotlin.math.sin(heading) * (podLen * 0.45f)
    )
    val tailRight = Offset(
        playerHover.x + kotlin.math.cos(heading - 2.42f) * podWing,
        playerHover.y + kotlin.math.sin(heading - 2.42f) * podWing
    )
    val hullDrop = 5.dp.toPx()
    val podSkirt = Path().apply {
        moveTo(tailLeft.x, tailLeft.y)
        lineTo(tailCenter.x, tailCenter.y)
        lineTo(tailRight.x, tailRight.y)
        lineTo(tailRight.x, tailRight.y + hullDrop)
        lineTo(tailCenter.x, tailCenter.y + hullDrop)
        lineTo(tailLeft.x, tailLeft.y + hullDrop)
        close()
    }
    drawPath(podSkirt, color = primary)
    val podTop = Path().apply {
        moveTo(nose.x, nose.y)
        lineTo(tailLeft.x, tailLeft.y)
        lineTo(tailCenter.x, tailCenter.y)
        lineTo(tailRight.x, tailRight.y)
        close()
    }
    drawPath(podTop, color = secondary)
    drawPath(podTop, color = surfaceColor, style = Stroke(1.6.dp.toPx()))
    drawCircle(surfaceColor, radius = 3.2.dp.toPx(), center = playerHover)
    labelPaint.color = secondary.toArgb()
    labelPaint.textSize = 8.5.sp.toPx()
    drawContext.canvas.nativeCanvas.drawText("YOU", playerHover.x, playerHover.y - 16.dp.toPx(), labelPaint)

    // 11. 3D Building Collision Impact Flare
    arcadeState.cityCrashDot?.let { (iu, iv) ->
        val crashPt = pt(iu, iv, 0.025f)
        drawCircle(errorColor.copy(alpha = 0.36f), radius = 14.dp.toPx() * pulseScale, center = crashPt)
        drawCircle(errorColor, radius = 5.5.dp.toPx(), center = crashPt)
    }
}

private fun DrawScope.drawIsometric3DBuilding(
    b: CityBuildingBlock,
    pt: (Float, Float, Float) -> Offset,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    outlineColor: Color,
    labelPaint: android.graphics.Paint,
    isGoogleHq: Boolean = false
) {
    val elev = 0.055f + b.heightFactor * 0.135f

    // Base footprint vertices (counter-clockwise around bottom)
    val fNW = pt(b.left, b.top, 0f)
    val fNE = pt(b.right, b.top, 0f)
    val fSE = pt(b.right, b.bottom, 0f)
    val fSW = pt(b.left, b.bottom, 0f)

    // Elevated roof vertices
    val rNW = pt(b.left, b.top, elev)
    val rNE = pt(b.right, b.top, elev)
    val rSE = pt(b.right, b.bottom, elev)
    val rSW = pt(b.left, b.bottom, elev)

    // Drop shadow cast to the lower-right
    val shOffset = Offset(6.dp.toPx(), 4.dp.toPx())
    val shadowPath = Path().apply {
        moveTo(fNE.x + shOffset.x, fNE.y + shOffset.y)
        lineTo(fSE.x + shOffset.x, fSE.y + shOffset.y)
        lineTo(fSW.x + shOffset.x, fSW.y + shOffset.y)
        lineTo(fSW.x, fSW.y)
        lineTo(fSE.x, fSE.y)
        close()
    }
    drawPath(shadowPath, color = onSurfaceColor.copy(alpha = 0.16f))

    val baseHue = when {
        isGoogleHq -> primary
        b.isLandmark -> VioletTilt
        else -> outlineColor
    }
    val wallLeftColor = when {
        isGoogleHq -> primary.copy(alpha = 0.42f)
        b.isLandmark -> VioletTilt.copy(alpha = 0.40f)
        else -> outlineColor.copy(alpha = 0.34f)
    }
    val wallRightColor = when {
        isGoogleHq -> secondary.copy(alpha = 0.34f)
        b.isLandmark -> VioletTilt.copy(alpha = 0.24f)
        else -> outlineColor.copy(alpha = 0.22f)
    }
    val roofColor = when {
        isGoogleHq -> surfaceColor.copy(alpha = 0.96f)
        b.isLandmark -> VioletTilt.copy(alpha = 0.56f)
        else -> surfaceColor.copy(alpha = 0.92f)
    }

    // Left visible wall: SW -> SE
    val leftWall = Path().apply {
        moveTo(fSW.x, fSW.y)
        lineTo(fSE.x, fSE.y)
        lineTo(rSE.x, rSE.y)
        lineTo(rSW.x, rSW.y)
        close()
    }
    drawPath(leftWall, color = wallLeftColor)
    drawPath(leftWall, color = baseHue.copy(alpha = 0.72f), style = Stroke(1.dp.toPx()))

    // Right visible wall: NE -> SE
    val rightWall = Path().apply {
        moveTo(fSE.x, fSE.y)
        lineTo(fNE.x, fNE.y)
        lineTo(rNE.x, rNE.y)
        lineTo(rSE.x, rSE.y)
        close()
    }
    drawPath(rightWall, color = wallRightColor)
    drawPath(rightWall, color = baseHue.copy(alpha = 0.72f), style = Stroke(1.dp.toPx()))

    // Illuminated facade floor window lines
    val floors = (2 + (b.heightFactor * 3).toInt()).coerceIn(2, 5)
    for (fl in 1 until floors) {
        val t = fl.toFloat() / floors.toFloat()
        val eFl = elev * t
        val wSW = pt(b.left, b.bottom, eFl)
        val wSE = pt(b.right, b.bottom, eFl)
        val wNE = pt(b.right, b.top, eFl)
        drawLine(primary.copy(alpha = 0.30f), wSW, wSE, strokeWidth = 1.dp.toPx())
        drawLine(tertiary.copy(alpha = 0.24f), wSE, wNE, strokeWidth = 1.dp.toPx())
    }

    // Rooftop polygon
    val roof = Path().apply {
        moveTo(rNW.x, rNW.y)
        lineTo(rNE.x, rNE.y)
        lineTo(rSE.x, rSE.y)
        lineTo(rSW.x, rSW.y)
        close()
    }
    drawPath(roof, color = roofColor)
    drawPath(roof, color = baseHue, style = Stroke(if (b.isLandmark) 1.4.dp.toPx() else 1.dp.toPx()))

    // Architectural rooftop details / antenna spires
    val cu = (b.left + b.right) * 0.5f
    val cv = (b.top + b.bottom) * 0.5f
    val roofCenter = pt(cu, cv, elev)
    if (b.heightFactor >= 0.88f || isGoogleHq) {
        val spireTop = pt(cu, cv, elev + 0.055f)
        val spireColor = if (isGoogleHq) primary else secondary
        drawLine(spireColor, roofCenter, spireTop, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(spireColor, radius = 2.8.dp.toPx(), center = spireTop)
    }

    if (b.label.isNotEmpty()) {
        labelPaint.color = onSurfaceColor.copy(alpha = 0.90f).toArgb()
        labelPaint.textSize = 7.2.sp.toPx()
        drawContext.canvas.nativeCanvas.drawText(b.label, roofCenter.x, roofCenter.y - 4.dp.toPx(), labelPaint)
    }
}
