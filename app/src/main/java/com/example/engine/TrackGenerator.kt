package com.example.engine

import com.example.model.CarType
import com.example.model.RoadPuddle
import com.example.model.RoadSegment
import com.example.model.SceneryProp
import com.example.model.SceneryType
import com.example.model.TrackTheme
import com.example.model.TrafficVehicle
import kotlin.math.sin

object TrackGenerator {
    const val SEGMENT_LENGTH = 150f
    const val ROAD_WIDTH = 2000f
    const val FINISH_RUNOFF_SEGMENTS = 20

    fun raceDistanceMeters(theme: TrackTheme): Int =
        ((theme.lengthSegments - FINISH_RUNOFF_SEGMENTS) * SEGMENT_LENGTH).toInt()

    fun generateSegments(theme: TrackTheme): List<RoadSegment> {
        val total = theme.lengthSegments
        val list = ArrayList<RoadSegment>(total)
        val flatZoneStart = (total - (FINISH_RUNOFF_SEGMENTS + 22)).coerceAtLeast(360)
        val hill4End = minOf(445, flatZoneStart - 4)
        val phase = theme.ordinal * 0.37f

        for (i in 0 until total) {
            val worldZ = i * SEGMENT_LENGTH

            // Sweeping realistic mountain highway curves, smoothly tapering to a flat straight finish approach
            val rawCurve = when {
                i in 25..75 -> sin((i - 25) / 50f * Math.PI.toFloat() + phase) * 2.4f
                i in 95..145 -> -sin((i - 95) / 50f * Math.PI.toFloat() + phase) * 3.1f
                i in 170..225 -> sin((i - 170) / 55f * Math.PI.toFloat() + phase) * 3.8f
                i in 250..315 -> -sin((i - 250) / 65f * Math.PI.toFloat() + phase) * 2.8f
                i in 340..405 -> sin((i - 340) / 65f * Math.PI.toFloat() + phase) * 3.4f
                i in 425..475 && total >= 500 -> -sin((i - 425) / 50f * Math.PI.toFloat() + phase) * 2.2f
                else -> 0f
            }
            val curveTaper = ((flatZoneStart - i) / 10f).coerceIn(0f, 1f)
            val curve = rawCurve * curveTaper

            // Rolling alpine elevation hills & valleys, flattening cleanly before finish so the gantry stays continuously visible
            val rawElevation = when {
                i in 20..95 -> sin((i - 20) / 75f * Math.PI.toFloat() + phase) * 950f
                i in 120..200 -> -sin((i - 120) / 80f * Math.PI.toFloat() + phase) * 650f
                i in 230..330 -> sin((i - 230) / 100f * Math.PI.toFloat() + phase) * 1150f
                i in 360..hill4End && hill4End > 365 ->
                    sin((i - 360) / (hill4End - 360).toFloat() * Math.PI.toFloat() + phase) * 850f
                i >= flatZoneStart -> 0f
                else -> sin(i * 0.06f + phase) * 140f
            }
            val elevTaper = ((flatZoneStart - i) / 12f).coerceIn(0f, 1f)
            val elevation = rawElevation * elevTaper

            val segment = RoadSegment(
                index = i,
                worldZ = worldZ,
                curve = curve,
                elevation = elevation
            )

            populateDenseScenery(segment, theme, i, total)
            populateRoadPuddles(segment, theme, i)

            list.add(segment)
        }

        return list
    }

    private fun populateDenseScenery(segment: RoadSegment, theme: TrackTheme, i: Int, total: Int) {
        // Start-area cheering spectators & Flag Marshal right beside the shifted checkered start line (seg 5)
        if (i in 0..6) {
            when (i) {
                0, 1, 2, 3, 4 -> {
                    segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, -1.38f, 0.98f + (i % 2) * 0.04f, 11 + i * 13))
                    segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, 1.38f, 0.98f + ((i + 1) % 2) * 0.04f, 23 + i * 17))
                }
                5 -> {
                    // Start Flag Marshal stands on the left shoulder right beside the checkered start line
                    segment.props.add(SceneryProp(SceneryType.START_MARSHAL, -1.14f, 1.0f, 1))
                    segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, 1.38f, 1.02f, 53))
                }
                6 -> {
                    segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, -1.36f, 0.98f, 102))
                    segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, 1.36f, 0.98f, 174))
                }
            }
        }

        // Finish-area Checkered Flag Marshal & cheering spectators flanking the finish gantry & checkered strip
        val finishSegIdx = (total - FINISH_RUNOFF_SEGMENTS).coerceAtLeast(10)
        val isFinishCrowdZone = i in (finishSegIdx - 6)..(finishSegIdx + 4)
        if (i == finishSegIdx) {
            segment.props.add(SceneryProp(SceneryType.FINISH_MARSHAL, -1.16f, 1.0f, 1))
            segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, 1.38f, 1.04f, i * 31))
        } else if (isFinishCrowdZone && (finishSegIdx - i) % 2 == 0) {
            segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, -1.36f, 1.02f, i * 13))
            segment.props.add(SceneryProp(SceneryType.SPECTATOR_CROWD, 1.36f, 1.02f, i * 31))
        }

        if (i < 7) {
            segment.props.firstOrNull()?.let { first ->
                segment.scenery = first.type
                segment.sceneryX = first.offsetX
            }
            return
        }
        val reserveInnerShoulder = (i in 0..8) || (i in (finishSegIdx - 7)..(finishSegIdx + 6))
        val hashA = (i * 73 + 19) % 100
        val hashB = (i * 41 + 53) % 100
        val hashC = (i * 97 + 11) % 100

        when (theme) {
            TrackTheme.ALPINE_VALLEY -> {
                // Lush roadside grass tufts & golden alpine wildflowers along both shoulders
                if (i % 2 == 0 && !reserveInnerShoulder) {
                    val leftGrassX = -(1.14f + (hashA % 24) / 100f)
                    val rightGrassX = 1.14f + (hashB % 24) / 100f
                    segment.props.add(
                        SceneryProp(
                            type = if (hashA % 3 == 0) SceneryType.WILDFLOWERS else SceneryType.GRASS_TUFT,
                            offsetX = leftGrassX,
                            scaleVar = 0.85f + (hashA % 35) / 100f,
                            shadeSeed = hashA
                        )
                    )
                    segment.props.add(
                        SceneryProp(
                            type = if (hashB % 3 == 0) SceneryType.WILDFLOWERS else SceneryType.GRASS_TUFT,
                            offsetX = rightGrassX,
                            scaleVar = 0.85f + (hashB % 35) / 100f,
                            shadeSeed = hashB
                        )
                    )
                }

                // Sunlit granite alpine boulders tucked past the gravel shoulder
                if (i % 7 == 0 && !reserveInnerShoulder) {
                    val side = if ((i / 7) % 2 == 0) -1f else 1f
                    segment.props.add(
                        SceneryProp(
                            type = SceneryType.ALPINE_BOULDER,
                            offsetX = side * (1.58f + (hashC % 35) / 100f),
                            scaleVar = 0.85f + (hashA % 55) / 100f,
                            shadeSeed = hashC
                        )
                    )
                }

                // Multi-layered conifer pine forest corridor on BOTH sides with safe run-off shoulder
                if (i % 3 == 0) {
                    val leftPineDist = 1.82f + (hashA % 90) / 100f
                    val rightPineDist = 1.82f + (hashB % 90) / 100f
                    segment.props.add(
                        SceneryProp(
                            type = if (hashA % 2 == 0) SceneryType.PINE_TREE_TALL else SceneryType.PINE_TREE_SHORT,
                            offsetX = -leftPineDist,
                            scaleVar = 0.9f + (hashA % 50) / 100f,
                            shadeSeed = hashA
                        )
                    )
                    segment.props.add(
                        SceneryProp(
                            type = if (hashB % 2 == 0) SceneryType.PINE_TREE_TALL else SceneryType.PINE_TREE_SHORT,
                            offsetX = rightPineDist,
                            scaleVar = 0.9f + (hashB % 50) / 100f,
                            shadeSeed = hashB
                        )
                    )
                }

                // Second outer forest ridge layer for deep pine canopy
                if (i % 5 == 0) {
                    val side = if ((i / 5) % 2 == 0) -1f else 1f
                    segment.props.add(
                        SceneryProp(
                            type = SceneryType.PINE_TREE_TALL,
                            offsetX = side * (2.78f + (hashC % 80) / 100f),
                            scaleVar = 1.15f + (hashC % 45) / 100f,
                            shadeSeed = hashC
                        )
                    )
                }

                // Occasional highway patrol cruiser or roadside wooden milepost along outer verge
                if (i % 34 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.POLICE_CAR, 1.56f, 1.0f, i))
                } else if (i % 16 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.WOODEN_POST, -1.44f, 0.9f, i))
                    segment.props.add(SceneryProp(SceneryType.WOODEN_POST, 1.44f, 0.9f, i))
                }
            }

            TrackTheme.PACIFIC_COAST -> {
                if (i % 2 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.GRASS_TUFT, -(1.18f + (hashA % 22) / 100f), 0.9f, hashA))
                    segment.props.add(SceneryProp(SceneryType.WILDFLOWERS, 1.18f + (hashB % 22) / 100f, 0.9f, hashB))
                }
                if (i % 4 == 0) {
                    segment.props.add(
                        SceneryProp(
                            type = if (hashA % 3 == 0) SceneryType.COASTAL_CYPRESS else SceneryType.PALM_TREE,
                            offsetX = -(1.72f + (hashA % 65) / 100f),
                            scaleVar = 0.95f + (hashA % 40) / 100f,
                            shadeSeed = hashA
                        )
                    )
                    segment.props.add(
                        SceneryProp(
                            type = if (hashB % 2 == 0) SceneryType.PALM_TREE else SceneryType.COASTAL_CYPRESS,
                            offsetX = 1.74f + (hashB % 65) / 100f,
                            scaleVar = 0.9f + (hashB % 45) / 100f,
                            shadeSeed = hashB
                        )
                    )
                }
                if (i % 11 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.ALPINE_BOULDER, -1.58f, 1.05f, hashC))
                }
                if (i % 40 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.BILLBOARD_RASH, 1.88f, 1.0f, i))
                } else if (i % 28 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.POLICE_CAR, -1.56f, 1.0f, i))
                }
            }

            TrackTheme.DESERT_CANYON -> {
                if (i % 4 == 0 && !reserveInnerShoulder) {
                    segment.props.add(
                        SceneryProp(
                            type = if (hashA % 3 == 0) SceneryType.DESERT_MESA_ROCK else SceneryType.CACTUS,
                            offsetX = -(1.68f + (hashA % 85) / 100f),
                            scaleVar = 0.85f + (hashA % 50) / 100f,
                            shadeSeed = hashA
                        )
                    )
                    segment.props.add(
                        SceneryProp(
                            type = if (hashB % 3 == 0) SceneryType.DESERT_MESA_ROCK else SceneryType.CACTUS,
                            offsetX = 1.68f + (hashB % 85) / 100f,
                            scaleVar = 0.85f + (hashB % 50) / 100f,
                            shadeSeed = hashB
                        )
                    )
                }
                if (i % 9 == 0 && !reserveInnerShoulder) {
                    val side = if ((i / 9) % 2 == 0) -1f else 1f
                    segment.props.add(SceneryProp(SceneryType.ROCK_BOULDER, side * 1.58f, 1.1f, hashC))
                }
                if (i % 46 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.BILLBOARD_NITRO, -1.92f, 1.0f, i))
                } else if (i % 32 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.POLICE_CAR, 1.56f, 1.0f, i))
                }
            }

            TrackTheme.NEON_TOKYO -> {
                if (i % 5 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.STREET_LAMP, -1.44f, 1.05f, i))
                    segment.props.add(SceneryProp(SceneryType.STREET_LAMP, 1.44f, 1.05f, i))
                }
                if (i % 18 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.NEON_GANTRY, 0f, 1.0f, hashA))
                }
                if (i % 26 == 0 && !reserveInnerShoulder) {
                    val side = if ((i / 26) % 2 == 0) -1f else 1f
                    segment.props.add(
                        SceneryProp(
                            type = if (hashB % 2 == 0) SceneryType.BILLBOARD_RASH else SceneryType.BILLBOARD_NITRO,
                            offsetX = side * 1.88f,
                            scaleVar = 1.1f,
                            shadeSeed = hashB
                        )
                    )
                }
                if (i % 24 == 0 && !reserveInnerShoulder) {
                    segment.props.add(SceneryProp(SceneryType.POLICE_CAR, 1.54f, 1.0f, i))
                }
            }
        }

        // Preserve legacy single scenery reference for compatibility
        segment.props.firstOrNull()?.let { first ->
            segment.scenery = first.type
            segment.sceneryX = first.offsetX
        }
    }

    private fun populateRoadPuddles(segment: RoadSegment, theme: TrackTheme, i: Int) {
        if (!theme.hasPuddles) return
        // Organic clusters of wet asphalt puddles (3 consecutive segments per curved pool)
        val cluster = i % 19
        if (cluster in 2..4) {
            val clusterStart = i - (cluster - 2)
            val side = if ((clusterStart / 19) % 2 == 0) 0.42f else -0.45f
            segment.puddles.add(
                RoadPuddle(
                    offsetX = side,
                    widthRatio = 0.44f,
                    shapeSeed = clusterStart,
                    clusterStartIdx = clusterStart,
                    clusterLen = 3
                )
            )
        }
        val cluster2 = (i + 9) % 27
        if (cluster2 in 4..6) {
            val clusterStart2 = i - (cluster2 - 4)
            segment.puddles.add(
                RoadPuddle(
                    offsetX = if ((clusterStart2 / 27) % 2 == 0) -0.54f else 0.50f,
                    widthRatio = 0.36f,
                    shapeSeed = clusterStart2 + 77,
                    clusterStartIdx = clusterStart2,
                    clusterLen = 3
                )
            )
        }
    }

    fun generateTraffic(theme: TrackTheme, segmentsCount: Int): List<TrafficVehicle> {
        val list = mutableListOf<TrafficVehicle>()
        val trafficDensity = when (theme) {
            TrackTheme.ALPINE_VALLEY -> 1.0f
            TrackTheme.PACIFIC_COAST -> 0.9f
            TrackTheme.DESERT_CANYON -> 1.1f
            TrackTheme.NEON_TOKYO -> 1.25f
        }
        val carColors = listOf(
            0xFFC62828, // Metallic Crimson
            0xFF1565C0, // Deep Cobalt
            0xFFF9A825, // Touring Yellow
            0xFFCFD8DC, // Silver Metallic
            0xFF37474F, // Graphite Slate
            0xFF2E7D32, // Forest Green
            0xFF283593, // Midnight Navy
            0xFFBF360C, // Copper Bronze
            0xFFECEFF1  // Pearl White
        )
        val civilianTypes = arrayOf(
            CarType.SEDAN,
            CarType.SUV,
            CarType.PICKUP,
            CarType.SPORTS_CAR,
            CarType.MINIBUS,
            CarType.TAXI,
            CarType.TRUCK
        )

        var id = 1
        var civilianIdx = 0
        var z = 2800f
        val maxZ = (segmentsCount - 30) * SEGMENT_LENGTH

        while (z < maxZ) {
            z += (2100f + ((id * 31) % 1750)) / trafficDensity
            val isOncoming = (id % 2 == 1) && (z >= 4500f)
            val lane = if (isOncoming) 0.52f else -0.52f
            val type = if (id % 11 == 0) {
                CarType.POLICE_CRUISER
            } else {
                civilianTypes[(civilianIdx++) % civilianTypes.size]
            }
            val baseSpeed = when (type) {
                CarType.POLICE_CRUISER -> 116f + ((id * 13) % 24)
                CarType.SPORTS_CAR -> (if (isOncoming) 84f else 98f) + ((id * 19) % 30)
                CarType.TRUCK, CarType.MINIBUS -> (if (isOncoming) 70f else 82f) + ((id * 17) % 22)
                CarType.SUV, CarType.PICKUP, CarType.TAXI, CarType.SEDAN ->
                    (if (isOncoming) 76f else 89f) + ((id * 17) % 32)
            }
            val signedSpeed = if (isOncoming) -baseSpeed else baseSpeed

            list.add(
                TrafficVehicle(
                    id = id,
                    z = z,
                    x = lane,
                    speed = signedSpeed,
                    type = type,
                    color = carColors[id % carColors.size],
                    isOncoming = isOncoming
                )
            )
            id++
        }

        return list
    }
}
