package com.momeword.app.domain.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Continuous memory retention curve engine (modified Ebbinghaus / FSRS-5 power-law model).
 *
 * Retrievability R(t) at elapsed time Δt (in days) with memory stability S (in days):
 *   R(Δt, S) = (1 + (19 / 81) * (Δt / S))^(-0.5)
 *
 * Properties:
 *   - R(0, S) = 1.0 (100% immediate recall)
 *   - R(S, S) = 0.90 (90% retention at Δt = S)
 *   - Monotonically decays toward 0 as Δt increases
 *   - Exact closed-form inverse gives exact timestamp when R crosses any user threshold R_th:
 *       Δt_th = S * (81 / 19) * (R_th^(-2) - 1)
 */
object RetentionEngine {

    private const val FACTOR = 19.0 / 81.0
    private const val INV_FACTOR = 81.0 / 19.0
    private const val DECAY = -0.5
    private const val DAY_MS = 86_400_000.0

    data class UpdateResult(
        val newStabilityDays: Double,
        val newDifficulty: Double,
        val newStreak: Int,
        val newLapseCount: Int
    )

    fun calculateRetention(
        stabilityDays: Double,
        lastReviewedAt: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): Double {
        if (lastReviewedAt == null || stabilityDays <= 0.0) return 0.0
        val elapsedDays = max(0.0, (nowMillis - lastReviewedAt) / DAY_MS)
        val r = (1.0 + FACTOR * (elapsedDays / stabilityDays)).pow(DECAY)
        return r.coerceIn(0.0, 1.0)
    }

    /**
     * Exact epoch ms when retention crosses down to [threshold] (e.g., 0.75).
     */
    fun estimateThresholdTimeMillis(
        stabilityDays: Double,
        lastReviewedAt: Long?,
        threshold: Double
    ): Long? {
        if (lastReviewedAt == null || stabilityDays <= 0.0) return null
        val clamped = threshold.coerceIn(0.15, 0.98)
        val deltaDays = stabilityDays * INV_FACTOR * (clamped.pow(-2.0) - 1.0)
        return lastReviewedAt + (deltaDays * DAY_MS).toLong()
    }

    /**
     * Updates memory stability & difficulty after a learner rates an item.
     */
    fun updateAfterReview(
        currentStabilityDays: Double,
        currentDifficulty: Double,
        currentStreak: Int,
        currentLapses: Int,
        lastReviewedAt: Long?,
        rating: RecallRating,
        nowMillis: Long = System.currentTimeMillis()
    ): UpdateResult {
        val isFirstReview = lastReviewedAt == null || currentStabilityDays <= 0.0
        val baseDifficulty = currentDifficulty.coerceIn(1.0, 10.0)

        if (isFirstReview) {
            return when (rating) {
                RecallRating.KNOWN -> UpdateResult(
                    newStabilityDays = 1.6,
                    newDifficulty = (baseDifficulty - 0.7).coerceIn(1.0, 10.0),
                    newStreak = 1,
                    newLapseCount = currentLapses
                )
                RecallRating.VAGUE -> UpdateResult(
                    newStabilityDays = 0.45,
                    newDifficulty = (baseDifficulty + 0.5).coerceIn(1.0, 10.0),
                    newStreak = 1,
                    newLapseCount = currentLapses
                )
                RecallRating.FORGOT -> UpdateResult(
                    newStabilityDays = 0.14,
                    newDifficulty = (baseDifficulty + 1.4).coerceIn(1.0, 10.0),
                    newStreak = 0,
                    newLapseCount = currentLapses + 1
                )
            }
        }

        val rNow = calculateRetention(currentStabilityDays, lastReviewedAt, nowMillis)
        val retrievabilityGain = (1.0 - rNow).coerceIn(0.05, 0.92)
        val easeFactor = (11.0 - baseDifficulty) / 6.0

        return when (rating) {
            RecallRating.KNOWN -> {
                // Strong stability growth rewarded even more when recalled near threshold
                val growth = 1.0 + (1.35 * easeFactor * (0.55 + retrievabilityGain * 1.4))
                val nextS = (currentStabilityDays * growth).coerceIn(0.5, 365.0)
                val nextD = (baseDifficulty - 0.45).coerceIn(1.0, 10.0)
                UpdateResult(
                    newStabilityDays = nextS,
                    newDifficulty = nextD,
                    newStreak = currentStreak + 1,
                    newLapseCount = currentLapses
                )
            }
            RecallRating.VAGUE -> {
                val growth = 1.0 + (0.32 * easeFactor * (0.4 + retrievabilityGain))
                val nextS = (currentStabilityDays * growth).coerceIn(0.25, 180.0)
                val nextD = (baseDifficulty + 0.55).coerceIn(1.0, 10.0)
                UpdateResult(
                    newStabilityDays = nextS,
                    newDifficulty = nextD,
                    newStreak = max(1, currentStreak),
                    newLapseCount = currentLapses
                )
            }
            RecallRating.FORGOT -> {
                val nextS = min(currentStabilityDays * 0.32, 0.65).coerceAtLeast(0.12)
                val nextD = (baseDifficulty + 1.35).coerceIn(1.0, 10.0)
                UpdateResult(
                    newStabilityDays = nextS,
                    newDifficulty = nextD,
                    newStreak = 0,
                    newLapseCount = currentLapses + 1
                )
            }
        }
    }

    /**
     * Generates normalized (x in 0..1, retention in 0..1) points for drawing the retention curve chart.
     */
    fun sampleCurvePoints(
        stabilityDays: Double,
        spanDays: Double = max(3.0, stabilityDays * 4.5),
        steps: Int = 36
    ): List<Pair<Float, Float>> {
        val safeS = stabilityDays.coerceAtLeast(0.12)
        val safeSpan = spanDays.coerceAtLeast(1.0)
        return (0..steps).map { i ->
            val x = i.toFloat() / steps.toFloat()
            val tDays = x * safeSpan
            val y = (1.0 + FACTOR * (tDays / safeS)).pow(DECAY).toFloat().coerceIn(0f, 1f)
            x to y
        }
    }

    fun formatDurationUntil(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) return "已到期"
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            days >= 1L -> "${days}天${hours % 24}小时后"
            hours >= 1L -> "${hours}小时${minutes % 60}分后"
            minutes >= 1L -> "${minutes}分钟后"
            else -> "即将到期"
        }
    }
}
