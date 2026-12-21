package com.example.engine

import com.example.model.CarType
import com.example.model.RoadPuddle
import com.example.model.RoadSegment
import com.example.model.SceneryProp
import com.example.model.SceneryType
import com.example.model.TrackTheme
import com.example.model.TrafficVehicle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object TrackGenerator {
    const val SEGMENT_LENGTH = 150f
    const val ROAD_WIDTH = 2000f
    const val START_LINE_SEG_IDX = 13
    const val FINISH_RUNOFF_SEGMENTS = 20

    private fun smoothBell(u: Float): Float {
        val c = u.coerceIn(0f, 1f)
        return 0.5f * (1f - cos(2f * Math.PI.toFloat() * c))
    }

    fun raceDistanceMeters(theme: TrackTheme): Int =
        ((theme.lengthSegments - FINISH_RUNOFF_SEGMENTS) * SEGMENT_LENGTH).toInt()

    fun generateSegments(theme: TrackTheme): List<RoadSegment> {
        val total = theme.lengthSegments
        val list = ArrayList<RoadSegment>(total)
        val flatZoneStart = (total - (FINISH_RUNOFF_SEGMENTS + 26)).coerceAtLeast(360)

        for (i in 0 until total) {
            val worldZ = i * SEGMENT_LENGTH

            // Sweeping realistic highway curves across multi-zone cycles, tapering cleanly to flat finish
            val themeScale = 1f + theme.ordinal * 0.09f
            val rawCurve = rawCurveAt(i, total) * themeScale
            val curveTaper = ((flatZoneStart - i) / 14f).coerceIn(0f, 1f)
            val curve = rawCurve * curveTaper

            // C1-smooth rolling hills & valleys (zero abrupt kinks), flattening cleanly before finish
            val rawElevation = rawElevationAt(i, flatZoneStart) * themeScale
            val elevTaper = ((flatZoneStart - i) / 16f).coerceIn(0f, 1f)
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

        populateCurveChevrons(list, total)

        return list
    }

    private fun rawElevationAt(i: Int, flatZoneStart: Int): Float {
        if (i < 20 || i >= flatZoneStart) return 0f
        val local = i - 20
        val m = local % 480
        val zone = local / 480
        val zoneAmp = if (zone % 2 == 0) 1.0f else 1.15f
        return when {
            m in 0..75 -> smoothBell(m / 75f) * 2350f * zoneAmp
            m in 95..175 -> -smoothBell((m - 95) / 80f) * 1850f * zoneAmp
            m in 195..285 -> smoothBell((m - 195) / 90f) * 2750f * zoneAmp
            m in 310..395 -> -smoothBell((m - 310) / 85f) * 1650f * zoneAmp
            else -> 0f
        }
    }

    private fun rawCurveAt(i: Int, total: Int): Float {
        if (i < 25 || i >= total - (FINISH_RUNOFF_SEGMENTS + 26)) return 0f
        val local = i - 25
        val m = local % 480
        val zone = local / 480
        val flip = if (zone % 2 == 0) 1f else -1f
        return flip * when {
            m in 0..55 -> smoothBell(m / 55f) * 2.3f
            m in 75..130 -> -smoothBell((m - 75) / 55f) * 3.0f
            m in 155..215 -> smoothBell((m - 155) / 60f) * 3.7f
            m in 240..305 -> -smoothBell((m - 240) / 65f) * 2.8f
            m in 330..395 -> smoothBell((m - 330) / 65f) * 3.3f
            m in 415..465 -> -smoothBell((m - 415) / 50f) * 2.2f
            else -> 0f
        }
    }

    private fun populateCurveChevrons(segments: List<RoadSegment>, total: Int) {
        val finishSegIdx = (total - FINISH_RUNOFF_SEGMENTS).coerceAtLeast(10)
        for (i in segments.indices) {
            val reserveInnerShoulder =
                (i in 0..(START_LINE_SEG_IDX + 3)) || (i in (finishSegIdx - 7)..(finishSegIdx + 6))
            if (reserveInnerShoulder) continue

            val seg = segments[i]
            val curRaw = rawCurveAt(i, total)
            val isAdvance4 = abs(curRaw) == 0f && abs(rawCurveAt(i + 4, total)) == 0f && abs(rawCurveAt(i + 5, total)) > 0f
            val isCurveEntry = abs(curRaw) == 0f && abs(rawCurveAt(i + 1, total)) > 0f
            val isRegularApexChevron = abs(seg.curve) >= 1.45f && i % 5 == 0

            val bendSign = if (isRegularApexChevron) {
                seg.curve
            } else {
                segments.getOrNull(i + 10)?.curve ?: 0f
            }
            val shouldPlace = isRegularApexChevron || ((isAdvance4 || isCurveEntry) && abs(bendSign) >= 1.45f)

            if (shouldPlace) {
                val type = if (bendSign > 0f) SceneryType.CURVE_CHEVRON_RIGHT else SceneryType.CURVE_CHEVRON_LEFT
                // Place on outer bend shoulder facing oncoming riders (right bend pushes outer edge to -x)
                val outerOffsetX = if (bendSign > 0f) -1.32f else 1.32f
                seg.props.add(
                    SceneryProp(
                        type = type,
                        offsetX = outerOffsetX,
                        scaleVar = 1.0f,
                        shadeSeed = i
                    )
                )
            }
        }
    }

    private fun addOrganicCrowdClusters(
        segment: RoadSegment,
        sideSign: Float,
        minCount: Int,
        maxCount: Int,
        rng: Random,
        minOffsetX: Float = 1.40f,
        maxOffsetX: Float = 1.95f
    ) {
        val count = if (maxCount <= minCount) minCount else rng.nextInt(minCount, maxCount + 1)
        if (count <= 0) return
        val span = (maxOffsetX - minOffsetX).coerceAtLeast(0.05f)
        val band = span / count
        for (c in 0 until count) {
            val bandStart = minOffsetX + c * band
            val distX = (bandStart + rng.nextFloat() * band).coerceIn(minOffsetX, maxOffsetX)
            segment.props.add(
                SceneryProp(
                    type = SceneryType.SPECTATOR_CROWD,
                    offsetX = sideSign * distX,
                    scaleVar = 0.86f + rng.nextFloat() * 0.28f,
                    shadeSeed = rng.nextInt(1, 10_000),
                    variant = rng.nextInt(0, 5),
                    phaseOffset = rng.nextFloat() * 6.28f
                )
            )
        }
    }

    private fun populateDenseScenery(segment: RoadSegment, theme: TrackTheme, i: Int, total: Int) {
        val crowdRng = Random(theme.ordinal * 7919 + i * 3571 + 17)

        // Start-area continuous barrier, Flag Marshal & organic randomized spectators (segs 0..START_LINE_SEG_IDX+1)
        val startCrowdEndIdx = START_LINE_SEG_IDX + 1
        if (i in 0..startCrowdEndIdx) {
            segment.hasBarrier = true
            when {
                i == START_LINE_SEG_IDX -> {
                    // Start Flag Marshal stands on the left shoulder right beside the checkered start line
                    segment.props.add(SceneryProp(SceneryType.START_MARSHAL, -1.14f, 1.0f, 1))
                    addOrganicCrowdClusters(segment, -1f, 1, 2, crowdRng, minOffsetX = 1.46f, maxOffsetX = 1.95f)
                    addOrganicCrowdClusters(segment, 1f, 2, 3, crowdRng)
                }
                i >= START_LINE_SEG_IDX - 4 -> {
                    // Dense cheering clusters near the start line & front grid
                    addOrganicCrowdClusters(segment, -1f, 2, 3, crowdRng)
                    addOrganicCrowdClusters(segment, 1f, 2, 3, crowdRng)
                }
                else -> {
                    // Tapering organic street-race crowd further back along the starting grid
                    val leftMax = if (i >= 3) 2 else 1
                    val rightMax = if (i >= 3) 2 else 1
                    addOrganicCrowdClusters(segment, -1f, 1, leftMax, crowdRng)
                    addOrganicCrowdClusters(segment, 1f, 1, rightMax, crowdRng)
                }
            }
        }

        // Finish-area continuous barrier (covering finish crowd & runoff total-12..total-1), Checkered Flag Marshal & organic crowd
        val finishSegIdx = (total - FINISH_RUNOFF_SEGMENTS).coerceAtLeast(10)
        val finishBarrierStart = minOf(finishSegIdx - 6, (total - 12).coerceAtLeast(0))
        if (i in finishBarrierStart until total) {
            segment.hasBarrier = true
        }
        val isFinishCrowdZone = i in (finishSegIdx - 6)..(finishSegIdx + 4)
        if (i == finishSegIdx) {
            segment.props.add(SceneryProp(SceneryType.FINISH_MARSHAL, -1.16f, 1.0f, 1))
            addOrganicCrowdClusters(segment, -1f, 1, 2, crowdRng, minOffsetX = 1.46f, maxOffsetX = 1.95f)
            addOrganicCrowdClusters(segment, 1f, 2, 3, crowdRng)
        } else if (isFinishCrowdZone) {
            val distFromFinish = abs(i - finishSegIdx)
            if (distFromFinish <= 2) {
                // Dense crowd flanking the finish gantry & checkered strip
                addOrganicCrowdClusters(segment, -1f, 2, 3, crowdRng)
                addOrganicCrowdClusters(segment, 1f, 2, 3, crowdRng)
            } else {
                // Organically tapering crowd approaching and beyond the finish line
                if (crowdRng.nextFloat() < 0.82f) {
                    addOrganicCrowdClusters(segment, -1f, 1, 2, crowdRng)
                }
                if (crowdRng.nextFloat() < 0.82f) {
                    addOrganicCrowdClusters(segment, 1f, 1, 2, crowdRng)
                }
            }
        }

        if (i <= startCrowdEndIdx) {
            return
        }
        val reserveInnerShoulder = (i in 0..(START_LINE_SEG_IDX + 3)) || (i in (finishSegIdx - 7)..(finishSegIdx + 6))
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
    }

    private fun populateRoadPuddles(segment: RoadSegment, theme: TrackTheme, i: Int) {
        if (!theme.hasPuddles) return
        if (i <= START_LINE_SEG_IDX + 2) return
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
