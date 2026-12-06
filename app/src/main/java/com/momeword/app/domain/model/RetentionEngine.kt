package com.momeword.app.domain.model

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Adaptive Personalized Memory Retention Curve Engine (AMCP × FSRS-6 Generalized Power-Law Model).
 *
 * Instead of forcing every learner onto a single fixed decay curve, each learner owns a live
 * [UserMemoryProfile] with four interpretable cognitive parameters that calibrate online after
 * every recall rating ("认识" / "模糊" / "遗忘"):
 *
 *   1. `decayExponent` (α ∈ [0.22, 0.85], baseline 0.50): personalized power-law forgetting slope.
 *   2. `stabilityScale` (κ ∈ [0.55, 1.85], baseline 1.00): effective memory stability multiplier.
 *   3. `initialEncodingFactor` (γ ∈ [0.60, 1.65], baseline 1.00): first-encounter encoding strength.
 *   4. `lapseRecoveryFactor` (λ ∈ [0.65, 1.45], baseline 1.00): post-hesitation/lapse recovery factor.
 *
 * Personalized Retrievability R(Δt, S; θ) at elapsed time Δt (in days):
 *   F(α) = 0.9^(-1/α) - 1
 *   S_eff = S · κ
 *   R(Δt, S; θ) = (1 + F(α) · (Δt / S_eff))^(-α)
 *
 * Mathematical guarantees:
 *   - At default profile (α = 0.50, κ = 1.00): F(0.50) = 19/81, matching FSRS-5 exactly.
 *   - R(0, S; θ) = 1.0 (100% immediate recall).
 *   - R(S · κ, S; θ) = 0.90 (exact 90% retention anchor at effective stability).
 *   - Monotonically decays toward 0 as Δt increases.
 *   - Exact closed-form inverse for any threshold R_th:
 *       Δt_th = (S · κ / F(α)) · (R_th^(-1/α) - 1)
 */
object RetentionEngine {

    const val DEFAULT_DECAY_EXPONENT = 0.50
    const val MIN_DECAY_EXPONENT = 0.22
    const val MAX_DECAY_EXPONENT = 0.85

    const val MIN_STABILITY_SCALE = 0.55
    const val MAX_STABILITY_SCALE = 1.85

    const val MIN_INITIAL_ENCODING = 0.60
    const val MAX_INITIAL_ENCODING = 1.65

    const val MIN_LAPSE_RECOVERY = 0.65
    const val MAX_LAPSE_RECOVERY = 1.45

    private const val DAY_MS = 86_400_000.0

    data class UpdateResult(
        val newStabilityDays: Double,
        val newDifficulty: Double,
        val newStreak: Int,
        val newLapseCount: Int,
        val updatedProfile: UserMemoryProfile = UserMemoryProfile.DEFAULT
    )

    /**
     * Exact scaling factor F(α) = 0.9^(-1/α) - 1 guaranteeing R(S_eff, S; α) = 0.90.
     * At α = 0.50, F(0.50) = 19 / 81.
     */
    fun decayFactor(decayExponent: Double = DEFAULT_DECAY_EXPONENT): Double {
        val safeAlpha = decayExponent.coerceIn(MIN_DECAY_EXPONENT, MAX_DECAY_EXPONENT)
        return 0.9.pow(-1.0 / safeAlpha) - 1.0
    }

    /**
     * Effective stability S_eff = S · κ scaled by the learner's calibrated memory pace.
     */
    fun effectiveStabilityDays(
        stabilityDays: Double,
        profile: UserMemoryProfile = UserMemoryProfile.DEFAULT
    ): Double {
        val safeScale = profile.stabilityScale.coerceIn(MIN_STABILITY_SCALE, MAX_STABILITY_SCALE)
        return (stabilityDays * safeScale).coerceAtLeast(0.08)
    }

    private fun rawPowerLawRetention(normalizedElapsed: Double, decayExponent: Double): Double {
        val safeAlpha = decayExponent.coerceIn(MIN_DECAY_EXPONENT, MAX_DECAY_EXPONENT)
        val factor = decayFactor(safeAlpha)
        val u = max(0.0, normalizedElapsed)
        return (1.0 + factor * u).pow(-safeAlpha).coerceIn(0.0, 1.0)
    }

    fun calculateRetention(
        stabilityDays: Double,
        lastReviewedAt: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        profile: UserMemoryProfile = UserMemoryProfile.DEFAULT
    ): Double {
        if (lastReviewedAt == null || stabilityDays <= 0.0) return 0.0
        val elapsedDays = max(0.0, (nowMillis - lastReviewedAt) / DAY_MS)
        val effStability = effectiveStabilityDays(stabilityDays, profile)
        return rawPowerLawRetention(elapsedDays / effStability, profile.decayExponent)
    }

    /**
     * Exact epoch ms when personalized retention crosses down to [threshold] (e.g., 0.75).
     */
    fun estimateThresholdTimeMillis(
        stabilityDays: Double,
        lastReviewedAt: Long?,
        threshold: Double,
        profile: UserMemoryProfile = UserMemoryProfile.DEFAULT
    ): Long? {
        if (lastReviewedAt == null || stabilityDays <= 0.0) return null
        val clamped = threshold.coerceIn(0.15, 0.98)
        val safeAlpha = profile.decayExponent.coerceIn(MIN_DECAY_EXPONENT, MAX_DECAY_EXPONENT)
        val factor = decayFactor(safeAlpha)
        val effStability = effectiveStabilityDays(stabilityDays, profile)
        val deltaDays = (effStability / factor) * (clamped.pow(-1.0 / safeAlpha) - 1.0)
        return lastReviewedAt + (deltaDays * DAY_MS).toLong()
    }

    /**
     * Online Bayesian / Stochastic-Gradient Calibration of [UserMemoryProfile].
     *
     * Every rating ("认识" y=1.00, "模糊" y=0.52, "遗忘" y=0.00) produces a prediction residual
     * `e = y - R_pred` against the user's current personal curve and updates the 4 cognitive
     * curve parameters with Robbins-Monro adaptive step decay and soft L2 prior regularization.
     */
    fun calibrateProfile(
        currentProfile: UserMemoryProfile,
        currentStabilityDays: Double,
        currentDifficulty: Double,
        currentLapses: Int,
        lastReviewedAt: Long?,
        rating: RecallRating,
        nowMillis: Long = System.currentTimeMillis()
    ): UserMemoryProfile {
        val observed = when (rating) {
            RecallRating.KNOWN -> 1.00
            RecallRating.VAGUE -> 0.52
            RecallRating.FORGOT -> 0.00
        }

        val n = currentProfile.totalObservations.coerceAtLeast(0)
        // Responsive during early profiling (~10-25 words), smoothly stabilizes while staying adaptive
        val lr = 0.18 / sqrt(1.0 + 0.06 * n) + 0.025

        val safeAlpha = currentProfile.decayExponent.coerceIn(MIN_DECAY_EXPONENT, MAX_DECAY_EXPONENT)
        val safeKappa = currentProfile.stabilityScale.coerceIn(MIN_STABILITY_SCALE, MAX_STABILITY_SCALE)
        val safeGamma = currentProfile.initialEncodingFactor.coerceIn(MIN_INITIAL_ENCODING, MAX_INITIAL_ENCODING)
        val safeLambda = currentProfile.lapseRecoveryFactor.coerceIn(MIN_LAPSE_RECOVERY, MAX_LAPSE_RECOVERY)

        val isFirstReview = lastReviewedAt == null || currentStabilityDays <= 0.0
        val nextAlpha: Double
        val nextKappa: Double
        val nextGamma: Double
        val nextLambda: Double
        val residual: Double

        if (isFirstReview) {
            // First encounter: compare against prior unfamiliar-word recall expectation
            val priorPred = (0.55 * safeGamma.pow(0.35)).coerceIn(0.25, 0.85)
            residual = observed - priorPred

            // Primary calibration: initial encoding multiplier γ
            val deltaLogGamma = lr * (0.62 * residual - 0.018 * ln(safeGamma))
            nextGamma = exp(ln(safeGamma) + deltaLogGamma).coerceIn(MIN_INITIAL_ENCODING, MAX_INITIAL_ENCODING)

            // Gentle cold-start Bayesian prior shift to stabilityScale κ & decayExponent α
            val deltaLogKappa = lr * (0.28 * residual - 0.015 * ln(safeKappa))
            nextKappa = exp(ln(safeKappa) + deltaLogKappa).coerceIn(MIN_STABILITY_SCALE, MAX_STABILITY_SCALE)

            val deltaAlpha = (lr * (-0.18 * residual - 0.02 * (safeAlpha - DEFAULT_DECAY_EXPONENT)))
                .coerceIn(-0.035, 0.035)
            nextAlpha = (safeAlpha + deltaAlpha).coerceIn(MIN_DECAY_EXPONENT, MAX_DECAY_EXPONENT)

            val deltaLogLambda = when (rating) {
                RecallRating.FORGOT -> lr * (-0.28 - 0.02 * ln(safeLambda))
                RecallRating.VAGUE -> lr * (-0.09 - 0.02 * ln(safeLambda))
                RecallRating.KNOWN -> lr * (0.08 - 0.02 * ln(safeLambda))
            }
            nextLambda = exp(ln(safeLambda) + deltaLogLambda).coerceIn(MIN_LAPSE_RECOVERY, MAX_LAPSE_RECOVERY)
        } else {
            // Subsequent review: Fisher-scoring variance-normalized residual against user's current curve
            // E[(y - R) / sqrt(R(1-R) + 0.08) | R] == 0 exactly when well-calibrated (zero drift bias)
            val rPred = calculateRetention(currentStabilityDays, lastReviewedAt, nowMillis, currentProfile)
            residual = observed - rPred
            val stdResidual = (residual / sqrt(rPred * (1.0 - rPred) + 0.08)).coerceIn(-2.2, 2.2)

            val elapsedDays = max(0.0, (nowMillis - lastReviewedAt!!) / DAY_MS)
            val effS = effectiveStabilityDays(currentStabilityDays, currentProfile)
            val u = elapsedDays / effS
            val fAlpha = decayFactor(safeAlpha)

            // 1. Symmetric analytical sensitivity weight for stabilityScale κ: ∂ln(R)/∂ln(κ) = α·F(α)·u / (1 + F(α)·u)
            // Identical weight across ratings ensures zero drift bias when empirical recall matches R_pred
            val analyticalKappaSens = (safeAlpha * fAlpha * u) / (1.0 + fAlpha * u)
            val kappaWeight = max(0.24, analyticalKappaSens * 3.6).coerceIn(0.24, 1.30)
            val deltaLogKappa = (lr * (0.88 * stdResidual * kappaWeight - 0.012 * ln(safeKappa)))
                .coerceIn(-0.22, 0.22)
            nextKappa = exp(ln(safeKappa) + deltaLogKappa).coerceIn(MIN_STABILITY_SCALE, MAX_STABILITY_SCALE)

            // 2. Online gradient descent on power-law decayExponent α (symmetric & unclipped near equilibrium)
            val eps = 0.01
            val aPlus = (safeAlpha + eps).coerceAtMost(MAX_DECAY_EXPONENT)
            val aMinus = (safeAlpha - eps).coerceAtLeast(MIN_DECAY_EXPONENT)
            val dRdAlpha = if (aPlus > aMinus) {
                (rawPowerLawRetention(u, aPlus) - rawPowerLawRetention(u, aMinus)) / (aPlus - aMinus)
            } else 0.0

            val tailGrad = if (u >= 1.1) stdResidual * dRdAlpha * 2.2 else 0.0
            val directionalSlope = -0.11 * stdResidual * (0.40 + 0.60 * min(1.0, u / 1.4))
            val deltaAlpha = (lr * (tailGrad + directionalSlope - 0.018 * (safeAlpha - DEFAULT_DECAY_EXPONENT)))
                .coerceIn(-0.08, 0.08)
            nextAlpha = (safeAlpha + deltaAlpha).coerceIn(MIN_DECAY_EXPONENT, MAX_DECAY_EXPONENT)

            // 3. Initial encoding γ stays focused on first encounters (preserved cleanly)
            nextGamma = safeGamma

            // 4. Post-lapse / hesitation recovery factor λ
            val deltaLogLambda = when (rating) {
                RecallRating.FORGOT -> {
                    // Forgetting when predicted retention was high signals need for tighter recovery safety net
                    lr * ((-0.34 - 0.24 * rPred) - 0.02 * ln(safeLambda))
                }
                RecallRating.VAGUE -> {
                    // Vague when over-predicted pulls recovery tighter; vague after very long gap stays steady
                    lr * ((0.28 * stdResidual - 0.06) - 0.02 * ln(safeLambda))
                }
                RecallRating.KNOWN -> {
                    // Strong recall on previously lapsed or hard items rewards recovery resilience
                    val bonus = if (currentLapses > 0 || currentDifficulty >= 5.5) {
                        0.28 * (0.45 + (1.0 - rPred))
                    } else {
                        0.12 * stdResidual
                    }
                    lr * (bonus - 0.02 * ln(safeLambda))
                }
            }.coerceIn(-0.12, 0.12)
            nextLambda = exp(ln(safeLambda) + deltaLogLambda).coerceIn(MIN_LAPSE_RECOVERY, MAX_LAPSE_RECOVERY)
        }

        val ewmaAlpha = if (n < 10) 0.28 else 0.12
        val nextEwmaResidual = ((1.0 - ewmaAlpha) * currentProfile.ewmaResidual + ewmaAlpha * residual)
            .coerceIn(-1.0, 1.0)
        val nextEwmaBrier = ((1.0 - ewmaAlpha) * currentProfile.ewmaBrierError + ewmaAlpha * residual * residual)
            .coerceIn(0.0, 1.0)

        return currentProfile.copy(
            decayExponent = nextAlpha,
            stabilityScale = nextKappa,
            initialEncodingFactor = nextGamma,
            lapseRecoveryFactor = nextLambda,
            totalObservations = n + 1,
            knownCount = currentProfile.knownCount + if (rating == RecallRating.KNOWN) 1 else 0,
            vagueCount = currentProfile.vagueCount + if (rating == RecallRating.VAGUE) 1 else 0,
            forgotCount = currentProfile.forgotCount + if (rating == RecallRating.FORGOT) 1 else 0,
            ewmaResidual = nextEwmaResidual,
            ewmaBrierError = nextEwmaBrier,
            lastCalibratedAt = nowMillis
        )
    }

    /**
     * Updates item memory stability & difficulty AND calibrates the user's personal memory profile
     * atomically from the same recall observation.
     */
    fun updateAfterReview(
        currentStabilityDays: Double,
        currentDifficulty: Double,
        currentStreak: Int,
        currentLapses: Int,
        lastReviewedAt: Long?,
        rating: RecallRating,
        nowMillis: Long = System.currentTimeMillis(),
        profile: UserMemoryProfile = UserMemoryProfile.DEFAULT
    ): UpdateResult {
        val isFirstReview = lastReviewedAt == null || currentStabilityDays <= 0.0
        val baseDifficulty = currentDifficulty.coerceIn(1.0, 10.0)

        // Calibrate the user's global memory profile using pre-update prediction residual
        val calibratedProfile = calibrateProfile(
            currentProfile = profile,
            currentStabilityDays = currentStabilityDays,
            currentDifficulty = baseDifficulty,
            currentLapses = currentLapses,
            lastReviewedAt = lastReviewedAt,
            rating = rating,
            nowMillis = nowMillis
        )

        val gamma = calibratedProfile.initialEncodingFactor.coerceIn(MIN_INITIAL_ENCODING, MAX_INITIAL_ENCODING)
        val kappa = calibratedProfile.stabilityScale.coerceIn(MIN_STABILITY_SCALE, MAX_STABILITY_SCALE)
        val lambda = calibratedProfile.lapseRecoveryFactor.coerceIn(MIN_LAPSE_RECOVERY, MAX_LAPSE_RECOVERY)

        if (isFirstReview) {
            return when (rating) {
                RecallRating.KNOWN -> UpdateResult(
                    newStabilityDays = (1.6 * gamma * kappa.pow(0.25)).coerceIn(0.65, 4.5),
                    newDifficulty = (baseDifficulty - 0.7).coerceIn(1.0, 10.0),
                    newStreak = 1,
                    newLapseCount = currentLapses,
                    updatedProfile = calibratedProfile
                )
                RecallRating.VAGUE -> UpdateResult(
                    newStabilityDays = (0.45 * gamma.pow(0.70) * lambda.pow(0.35)).coerceIn(0.20, 1.4),
                    newDifficulty = (baseDifficulty + 0.5).coerceIn(1.0, 10.0),
                    newStreak = 1,
                    newLapseCount = currentLapses,
                    updatedProfile = calibratedProfile
                )
                RecallRating.FORGOT -> UpdateResult(
                    newStabilityDays = (0.14 * gamma.pow(0.45) * lambda.pow(0.60)).coerceIn(0.08, 0.45),
                    newDifficulty = (baseDifficulty + 1.4).coerceIn(1.0, 10.0),
                    newStreak = 0,
                    newLapseCount = currentLapses + 1,
                    updatedProfile = calibratedProfile
                )
            }
        }

        val rNow = calculateRetention(currentStabilityDays, lastReviewedAt, nowMillis, profile)
        val retrievabilityGain = (1.0 - rNow).coerceIn(0.05, 0.92)
        val easeFactor = (11.0 - baseDifficulty) / 6.0

        return when (rating) {
            RecallRating.KNOWN -> {
                // Strong stability growth scaled by user's calibrated pace κ and recall timing
                val paceMod = kappa.pow(0.35)
                val growth = 1.0 + (1.35 * easeFactor * paceMod * (0.55 + retrievabilityGain * 1.4))
                val nextS = (currentStabilityDays * growth).coerceIn(0.5, 365.0)
                val nextD = (baseDifficulty - 0.45).coerceIn(1.0, 10.0)
                UpdateResult(
                    newStabilityDays = nextS,
                    newDifficulty = nextD,
                    newStreak = currentStreak + 1,
                    newLapseCount = currentLapses,
                    updatedProfile = calibratedProfile
                )
            }
            RecallRating.VAGUE -> {
                val recoveryMod = lambda.pow(0.50)
                val growth = 1.0 + (0.32 * easeFactor * recoveryMod * (0.4 + retrievabilityGain))
                val nextS = (currentStabilityDays * growth).coerceIn(0.22, 180.0)
                val nextD = (baseDifficulty + 0.55).coerceIn(1.0, 10.0)
                UpdateResult(
                    newStabilityDays = nextS,
                    newDifficulty = nextD,
                    newStreak = max(1, currentStreak),
                    newLapseCount = currentLapses,
                    updatedProfile = calibratedProfile
                )
            }
            RecallRating.FORGOT -> {
                val lapseFactor = (0.32 * lambda.pow(0.70)).coerceIn(0.18, 0.50)
                val lapseCap = (0.65 * lambda.pow(0.65)).coerceIn(0.30, 1.10)
                val nextS = min(currentStabilityDays * lapseFactor, lapseCap).coerceAtLeast(0.10)
                val nextD = (baseDifficulty + 1.35).coerceIn(1.0, 10.0)
                UpdateResult(
                    newStabilityDays = nextS,
                    newDifficulty = nextD,
                    newStreak = 0,
                    newLapseCount = currentLapses + 1,
                    updatedProfile = calibratedProfile
                )
            }
        }
    }

    /**
     * Derives a concise human-readable cognitive memory portrait from the calibrated [profile].
     */
    fun summarizePortrait(profile: UserMemoryProfile): MemoryPortraitSummary {
        val confidence = (1.0 - exp(-profile.totalObservations / 18.0)).coerceIn(0.0, 1.0)
        val safeAlpha = profile.decayExponent.coerceIn(MIN_DECAY_EXPONENT, MAX_DECAY_EXPONENT)
        val retentionIndex = profile.stabilityScale *
            (DEFAULT_DECAY_EXPONENT / safeAlpha).pow(0.45) *
            profile.initialEncodingFactor.pow(0.25)

        if (profile.totalObservations == 0) {
            return MemoryPortraitSummary(
                archetypeLabel = "标准基准曲线",
                badgeTag = "待采集反馈",
                description = "开始背词后，每次「认识 / 模糊 / 遗忘」都会自动修正你的专属记忆曲线。",
                retentionIndex = 1.0,
                calibrationConfidence = 0.0
            )
        }

        return when {
            retentionIndex >= 1.15 -> MemoryPortraitSummary(
                archetypeLabel = "长效稳固型",
                badgeTag = "衰减较缓",
                description = "你的长期留存优于通用均值，曲线已自动放缓衰减斜率并拉长复习间距。",
                retentionIndex = retentionIndex,
                calibrationConfidence = confidence
            )
            retentionIndex <= 0.86 -> MemoryPortraitSummary(
                archetypeLabel = "高频强化型",
                badgeTag = "提前预警",
                description = "短时遗忘节奏偏快，曲线已自动收紧衰减周期并提前推送巩固节点。",
                retentionIndex = retentionIndex,
                calibrationConfidence = confidence
            )
            profile.lapseRecoveryFactor <= 0.88 -> MemoryPortraitSummary(
                archetypeLabel = "渐进巩固型",
                badgeTag = "防遗忘加密",
                description = "面对模糊或遗忘词条时，系统已自动缩短回访间隔以稳步夯实记忆。",
                retentionIndex = retentionIndex,
                calibrationConfidence = confidence
            )
            else -> MemoryPortraitSummary(
                archetypeLabel = "均衡适应型",
                badgeTag = "动态校准中",
                description = "记忆斜率与留存倍率贴合你的真实反馈，持续随每日学习细粒度微调。",
                retentionIndex = retentionIndex,
                calibrationConfidence = confidence
            )
        }
    }

    /**
     * Generates normalized (x in 0..1, retention in 0..1) points for drawing the personalized curve.
     */
    fun sampleCurvePoints(
        stabilityDays: Double,
        spanDays: Double = max(3.0, stabilityDays * 4.5),
        steps: Int = 36,
        profile: UserMemoryProfile = UserMemoryProfile.DEFAULT
    ): List<Pair<Float, Float>> {
        val safeS = effectiveStabilityDays(stabilityDays.coerceAtLeast(0.12), profile)
        val safeSpan = spanDays.coerceAtLeast(1.0)
        return (0..steps).map { i ->
            val x = i.toFloat() / steps.toFloat()
            val tDays = x * safeSpan
            val y = rawPowerLawRetention(tDays / safeS, profile.decayExponent).toFloat()
            x to y
        }
    }

    /**
     * Generates the static generic baseline curve points (α = 0.50, κ = 1.00) over the same span
     * so UI charts can visualize how the learner's real curve diverges from the generic curve.
     */
    fun sampleBaselineCurvePoints(
        stabilityDays: Double,
        spanDays: Double = max(3.0, stabilityDays * 4.5),
        steps: Int = 36
    ): List<Pair<Float, Float>> = sampleCurvePoints(
        stabilityDays = stabilityDays,
        spanDays = spanDays,
        steps = steps,
        profile = UserMemoryProfile.DEFAULT
    )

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
