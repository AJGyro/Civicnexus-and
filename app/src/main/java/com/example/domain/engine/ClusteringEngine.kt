package com.example.domain.engine

import com.example.data.model.Issue
import com.example.data.model.IssueCluster
import com.example.data.model.RiskLevel
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object ClusteringEngine {

    private const val EPSILON_METERS = 140.0
    private const val MIN_CLUSTER_POINTS = 3

    fun detectRecurringClusters(
        issues: List<Issue>,
        panchayatId: String
    ): List<IssueCluster> {
        val scoped = issues.filter { it.panchayatId == panchayatId }
        if (scoped.isEmpty()) return emptyList()

        // Group by ward & category first, then apply DBSCAN-style spatial radius clustering
        val clusters = mutableListOf<IssueCluster>()
        val grouped = scoped.groupBy { "${it.wardNumber}_${it.category}" }

        grouped.forEach { (_, groupIssues) ->
            val visited = mutableSetOf<String>()
            for (seed in groupIssues) {
                if (seed.id in visited) continue
                val neighbors = groupIssues.filter { candidate ->
                    haversineMeters(seed.lat, seed.lng, candidate.lat, candidate.lng) <= EPSILON_METERS
                }
                if (neighbors.size >= MIN_CLUSTER_POINTS) {
                    neighbors.forEach { visited.add(it.id) }
                    val avgLat = neighbors.map { it.lat }.average()
                    val avgLng = neighbors.map { it.lng }.average()
                    val maxRadius = neighbors.maxOf {
                        haversineMeters(avgLat, avgLng, it.lat, it.lng)
                    }.roundToInt().coerceAtLeast(60)
                    val totalReports = max(neighbors.size, neighbors.maxOf { it.recurrenceCount })
                    val maxPriority = neighbors.maxOf { it.priorityScore }
                    val maxAffected = neighbors.maxOf { it.peopleAffected }
                    val recurrence = when {
                        totalReports >= 7 || maxPriority >= 75 -> RiskLevel.HIGH
                        totalReports >= 4 || maxPriority >= 55 -> RiskLevel.MEDIUM
                        else -> RiskLevel.LOW
                    }
                    val predictedRisk = if (recurrence == RiskLevel.HIGH) RiskLevel.HIGH else recurrence
                    clusters += IssueCluster(
                        id = "cluster_${panchayatId}_w${seed.wardNumber}_${seed.category.lowercase()}",
                        panchayatId = panchayatId,
                        wardNumber = seed.wardNumber,
                        category = seed.category,
                        label = "${seed.category} cluster in Ward ${seed.wardNumber}",
                        reportCount = totalReports,
                        radiusMeters = maxRadius,
                        windowMonths = 4,
                        centerLat = avgLat,
                        centerLng = avgLng,
                        recurrenceLevel = recurrence.label,
                        priorityScore = maxPriority,
                        predictedRisk = predictedRisk.label,
                        affectedPopulation = maxAffected
                    )
                }
            }
        }

        return clusters.sortedByDescending { it.priorityScore }
    }

    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }
}
