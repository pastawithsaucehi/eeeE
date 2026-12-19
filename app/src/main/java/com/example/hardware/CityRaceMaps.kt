package com.example.hardware

import com.example.data.model.ArcadeCityMap
import com.example.data.model.CityBuildingBlock
import com.example.data.model.CityMazeCheckpoint
import com.example.data.model.CityParkZone
import com.example.data.model.CityRaceTrack
import com.example.data.model.CityStreetSegment

object CityRaceMaps {

    /**
     * Converts maze world coordinates (u, v) in [0f..1f] into normalized 3D isometric
     * viewport coordinates (sx, sy), shifting vertically upwards by [elevation].
     */
    fun isoProject(u: Float, v: Float, elevation: Float = 0f): Pair<Float, Float> {
        val sx = 0.50f + (u - v) * 0.485f
        val sy = 0.21f + (u + v) * 0.365f - elevation
        return sx to sy
    }

    /**
     * Exact analytical inverse of [isoProject] (at elevation = 0f) mapping touch pointer
     * coordinates inside the 3D isometric diamond back to maze world coordinates (u, v).
     */
    fun screenToIso(sx: Float, sy: Float): Pair<Float, Float> {
        val dx = (sx - 0.50f) / 0.485f
        val dy = (sy - 0.21f) / 0.365f
        val u = ((dx + dy) * 0.5f).coerceIn(0f, 1f)
        val v = ((dy - dx) * 0.5f).coerceIn(0f, 1f)
        return u to v
    }

    private val tokyoMap = CityRaceTrack(
        city = ArcadeCityMap.TOKYO,
        startNormX = 0.12f,
        startNormY = 0.12f,
        startLabel = "Shibuya Stn",
        checkpointNormX = 0.62f,
        checkpointNormY = 0.38f,
        checkpointLabel = "Omotesando",
        checkpoints = listOf(
            CityMazeCheckpoint(0.62f, 0.38f, "CP1 Omotesando"),
            CityMazeCheckpoint(0.88f, 0.12f, "CP2 Tower Gate")
        ),
        hqNormX = 0.88f,
        hqNormY = 0.88f,
        parMs = 7500L,
        parksAndRivers = listOf(
            CityParkZone(0.02f, 0.80f, 0.18f, 0.98f, label = "Yoyogi Green", isWaterway = false),
            CityParkZone(0.74f, 0.78f, 0.98f, 0.98f, label = "Shibuya Stream", isWaterway = true)
        ),
        streets = listOf(
            CityStreetSegment(0.12f, 0.12f, 0.12f, 0.88f, isPrimaryAvenue = true, streetName = "Koen Dori"),
            CityStreetSegment(0.12f, 0.88f, 0.38f, 0.88f, isPrimaryAvenue = true, streetName = "Roppongi Dori"),
            CityStreetSegment(0.38f, 0.88f, 0.38f, 0.38f, isPrimaryAvenue = true, streetName = "Cat Street"),
            CityStreetSegment(0.38f, 0.38f, 0.62f, 0.38f, isPrimaryAvenue = true, streetName = "Omotesando"),
            CityStreetSegment(0.62f, 0.38f, 0.62f, 0.12f, isPrimaryAvenue = false, streetName = "Meiji Dori"),
            CityStreetSegment(0.62f, 0.12f, 0.88f, 0.12f, isPrimaryAvenue = true, streetName = "Aoyama Dori"),
            CityStreetSegment(0.88f, 0.12f, 0.88f, 0.48f, isPrimaryAvenue = true, streetName = "Gaien East"),
            CityStreetSegment(0.88f, 0.48f, 0.64f, 0.48f, isPrimaryAvenue = false, streetName = "Azabu Maze"),
            CityStreetSegment(0.64f, 0.48f, 0.64f, 0.88f, isPrimaryAvenue = true, streetName = "Stream Walk"),
            CityStreetSegment(0.64f, 0.88f, 0.88f, 0.88f, isPrimaryAvenue = true, streetName = "HQ Plaza")
        ),
        buildings = listOf(
            CityBuildingBlock(0.20f, 0.04f, 0.30f, 0.42f, 0.80f, "Shibuya 109", isLandmark = true),
            CityBuildingBlock(0.20f, 0.48f, 0.30f, 0.78f, 0.90f, "Cerulean Twr", isLandmark = true),
            CityBuildingBlock(0.35f, 0.04f, 0.54f, 0.28f, 0.84f, "Hikarie", isLandmark = true),
            CityBuildingBlock(0.45f, 0.48f, 0.57f, 0.94f, 0.88f, "Roppongi Hills", isLandmark = true),
            CityBuildingBlock(0.70f, 0.22f, 0.80f, 0.40f, 1.00f, "Tokyo Tower", isLandmark = true),
            CityBuildingBlock(0.72f, 0.56f, 0.96f, 0.76f, 0.92f, "Scramble Sq", isLandmark = true)
        )
    )

    private val mountainViewMap = CityRaceTrack(
        city = ArcadeCityMap.MOUNTAIN_VIEW,
        startNormX = 0.12f,
        startNormY = 0.88f,
        startLabel = "Android Lawn",
        checkpointNormX = 0.44f,
        checkpointNormY = 0.14f,
        checkpointLabel = "Amphitheatre",
        checkpoints = listOf(
            CityMazeCheckpoint(0.44f, 0.14f, "CP1 Amphitheatre"),
            CityMazeCheckpoint(0.66f, 0.82f, "CP2 Charleston")
        ),
        hqNormX = 0.88f,
        hqNormY = 0.16f,
        parMs = 7200L,
        parksAndRivers = listOf(
            CityParkZone(0.02f, 0.02f, 0.26f, 0.22f, label = "Shoreline Lake", isWaterway = true),
            CityParkZone(0.72f, 0.76f, 0.98f, 0.98f, label = "Charleston Green", isWaterway = false)
        ),
        streets = listOf(
            CityStreetSegment(0.12f, 0.88f, 0.12f, 0.44f, isPrimaryAvenue = true, streetName = "Shoreline Blvd"),
            CityStreetSegment(0.12f, 0.44f, 0.44f, 0.44f, isPrimaryAvenue = true, streetName = "Garcia Ave"),
            CityStreetSegment(0.44f, 0.44f, 0.44f, 0.14f, isPrimaryAvenue = true, streetName = "Amphitheatre"),
            CityStreetSegment(0.44f, 0.14f, 0.66f, 0.14f, isPrimaryAvenue = false, streetName = "Huff Way"),
            CityStreetSegment(0.66f, 0.14f, 0.66f, 0.82f, isPrimaryAvenue = true, streetName = "Alta Loop"),
            CityStreetSegment(0.66f, 0.82f, 0.88f, 0.82f, isPrimaryAvenue = true, streetName = "Charleston Rd"),
            CityStreetSegment(0.88f, 0.82f, 0.88f, 0.16f, isPrimaryAvenue = true, streetName = "Bay View Way")
        ),
        buildings = listOf(
            CityBuildingBlock(0.20f, 0.54f, 0.36f, 0.94f, 0.70f, "Bldg 40"),
            CityBuildingBlock(0.20f, 0.06f, 0.36f, 0.36f, 0.78f, "Crittenden", isLandmark = true),
            CityBuildingBlock(0.50f, 0.24f, 0.58f, 0.76f, 0.88f, "Bldg 43", isLandmark = true),
            CityBuildingBlock(0.42f, 0.88f, 0.60f, 0.96f, 0.60f, "Plymouth Lab"),
            CityBuildingBlock(0.74f, 0.30f, 0.81f, 0.72f, 0.90f, "Gradient Canopy", isLandmark = true)
        )
    )

    private val newYorkMap = CityRaceTrack(
        city = ArcadeCityMap.NEW_YORK,
        startNormX = 0.14f,
        startNormY = 0.86f,
        startLabel = "Pier 57",
        checkpointNormX = 0.16f,
        checkpointNormY = 0.16f,
        checkpointLabel = "High Line",
        checkpoints = listOf(
            CityMazeCheckpoint(0.16f, 0.16f, "CP1 High Line"),
            CityMazeCheckpoint(0.56f, 0.78f, "CP2 Chelsea Mkt")
        ),
        hqNormX = 0.88f,
        hqNormY = 0.44f,
        parMs = 7600L,
        parksAndRivers = listOf(
            CityParkZone(0.02f, 0.04f, 0.08f, 0.96f, label = "Hudson River", isWaterway = true),
            CityParkZone(0.74f, 0.04f, 0.96f, 0.22f, label = "Chelsea Park", isWaterway = false)
        ),
        streets = listOf(
            CityStreetSegment(0.14f, 0.86f, 0.36f, 0.86f, isPrimaryAvenue = true, streetName = "W 14th St"),
            CityStreetSegment(0.36f, 0.86f, 0.36f, 0.46f, isPrimaryAvenue = true, streetName = "10th Ave"),
            CityStreetSegment(0.36f, 0.46f, 0.16f, 0.46f, isPrimaryAvenue = false, streetName = "W 16th St"),
            CityStreetSegment(0.16f, 0.46f, 0.16f, 0.16f, isPrimaryAvenue = true, streetName = "West Side Hwy"),
            CityStreetSegment(0.16f, 0.16f, 0.56f, 0.16f, isPrimaryAvenue = true, streetName = "W 18th St"),
            CityStreetSegment(0.56f, 0.16f, 0.56f, 0.78f, isPrimaryAvenue = true, streetName = "9th Ave"),
            CityStreetSegment(0.56f, 0.78f, 0.88f, 0.78f, isPrimaryAvenue = true, streetName = "W 15th St"),
            CityStreetSegment(0.88f, 0.78f, 0.88f, 0.44f, isPrimaryAvenue = true, streetName = "8th Ave")
        ),
        buildings = listOf(
            CityBuildingBlock(0.12f, 0.54f, 0.28f, 0.78f, 0.72f, "Little Island", isLandmark = true),
            CityBuildingBlock(0.24f, 0.24f, 0.48f, 0.38f, 0.86f, "Starrett Lehigh", isLandmark = true),
            CityBuildingBlock(0.44f, 0.44f, 0.50f, 0.92f, 0.80f, "IAC Tower", isLandmark = true),
            CityBuildingBlock(0.64f, 0.22f, 0.80f, 0.68f, 0.95f, "St John's Term", isLandmark = true)
        )
    )

    private val londonMap = CityRaceTrack(
        city = ArcadeCityMap.LONDON,
        startNormX = 0.12f,
        startNormY = 0.14f,
        startLabel = "St Pancras",
        checkpointNormX = 0.38f,
        checkpointNormY = 0.84f,
        checkpointLabel = "Coal Drops",
        checkpoints = listOf(
            CityMazeCheckpoint(0.38f, 0.84f, "CP1 Coal Drops"),
            CityMazeCheckpoint(0.64f, 0.18f, "CP2 Canal Bridge")
        ),
        hqNormX = 0.88f,
        hqNormY = 0.84f,
        parMs = 7400L,
        parksAndRivers = listOf(
            CityParkZone(0.02f, 0.44f, 0.98f, 0.52f, label = "Regent's Canal", isWaterway = true),
            CityParkZone(0.74f, 0.04f, 0.96f, 0.22f, label = "Camley Park", isWaterway = false)
        ),
        streets = listOf(
            CityStreetSegment(0.12f, 0.14f, 0.12f, 0.84f, isPrimaryAvenue = true, streetName = "Pancras Rd"),
            CityStreetSegment(0.12f, 0.84f, 0.38f, 0.84f, isPrimaryAvenue = true, streetName = "Euston Rd"),
            CityStreetSegment(0.38f, 0.84f, 0.38f, 0.18f, isPrimaryAvenue = true, streetName = "King's Blvd"),
            CityStreetSegment(0.38f, 0.18f, 0.64f, 0.18f, isPrimaryAvenue = true, streetName = "Goods Way"),
            CityStreetSegment(0.64f, 0.18f, 0.64f, 0.84f, isPrimaryAvenue = false, streetName = "Canal Link"),
            CityStreetSegment(0.64f, 0.84f, 0.88f, 0.84f, isPrimaryAvenue = true, streetName = "York Way")
        ),
        buildings = listOf(
            CityBuildingBlock(0.20f, 0.06f, 0.30f, 0.74f, 0.82f, "Granary Sq", isLandmark = true),
            CityBuildingBlock(0.46f, 0.26f, 0.56f, 0.94f, 0.88f, "British Library", isLandmark = true),
            CityBuildingBlock(0.72f, 0.26f, 0.94f, 0.74f, 0.92f, "6 Pancras Sq", isLandmark = true)
        )
    )

    fun trackFor(city: ArcadeCityMap): CityRaceTrack = when (city) {
        ArcadeCityMap.TOKYO -> tokyoMap
        ArcadeCityMap.MOUNTAIN_VIEW -> mountainViewMap
        ArcadeCityMap.NEW_YORK -> newYorkMap
        ArcadeCityMap.LONDON -> londonMap
    }

    fun findHitBuilding(track: CityRaceTrack, normX: Float, normY: Float, margin: Float = 0.008f): CityBuildingBlock? {
        return track.buildings.firstOrNull { b ->
            normX >= (b.left - margin) &&
                normX <= (b.right + margin) &&
                normY >= (b.top - margin) &&
                normY <= (b.bottom + margin)
        }
    }

    fun findSegmentHitBuilding(
        track: CityRaceTrack,
        u0: Float,
        v0: Float,
        u1: Float,
        v1: Float,
        steps: Int = 6
    ): Pair<CityBuildingBlock, Pair<Float, Float>>? {
        for (i in 1..steps) {
            val t = i.toFloat() / steps.toFloat()
            val su = u0 + (u1 - u0) * t
            val sv = v0 + (v1 - v0) * t
            val b = findHitBuilding(track, su, sv)
            if (b != null) return b to (su to sv)
        }
        return null
    }
}
