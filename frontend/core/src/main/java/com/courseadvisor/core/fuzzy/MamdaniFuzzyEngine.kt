package com.courseadvisor.core.fuzzy

import kotlin.math.max
import kotlin.math.min

/**
 * Fuzzy Linguistic Terms
 */
enum class ConfidenceTerm { LOW, MEDIUM, HIGH }
enum class DifficultyTerm { EASY, MODERATE, HARD }
enum class StressCategory { LOW, MODERATE, HIGH }
enum class WorkloadClassification { BALANCED, CHALLENGING, HIGH, OVERLOAD_RISK }

data class FuzzyEvaluationResult(
    val confidenceInput: Double,
    val difficultyInput: Double,
    val plannedCredits: Int,
    val recommendedCreditHours: Int, // Mamdani-derived recommended credits (12..18)
    val stressScore: Double,          // 0.0 .. 100.0%
    val stressCategory: StressCategory,
    val explanation: String,
    val totalSubjects: Int = 0,
    val difficultSubjects: Int = 0,
    val moderateSubjects: Int = 0,
    val easySubjects: Int = 0,
    val estimatedWeeklyStudyHours: Double = 0.0,
    val availableWeeklyStudyHours: Double? = null,
    val commitmentWeeklyHours: Double = 0.0,
    val netAvailableStudyHours: Double? = null,
    val workloadClassification: WorkloadClassification = when (stressCategory) {
        StressCategory.LOW -> WorkloadClassification.BALANCED
        StressCategory.MODERATE -> WorkloadClassification.CHALLENGING
        StressCategory.HIGH -> WorkloadClassification.HIGH
    },
    val recommendations: List<String> = emptyList()
)

/**
 * Mamdani Fuzzy Inference System for CourseAdvisor:
 * Inputs:
 *   1. Student Confidence: C in [1.0, 10.0]
 *   2. Subject/Term Difficulty: D in [1.0, 10.0]
 *   3. Planned Semester Credit Load (optional modifier)
 *
 * Membership Functions:
 *   - Trapezoidal / Triangular for Confidence (Low, Medium, High)
 *   - Trapezoidal / Triangular for Difficulty (Easy, Moderate, Hard)
 *   - Output 1: Recommended Credit Limit (Low: 12-14, Medium: 15-17, High: 18)
 *   - Output 2: Semester Stress Score (0% to 100%)
 *
 * Defuzzification:
 *   - Centroid Defuzzification (Center of Gravity)
 */
class MamdaniFuzzyEngine {

    /**
     * Expanded Mamdani rule system. Study need is an explicit planning heuristic of
     * two independent study hours per weekly credit hour; it is labeled as an estimate.
     * Membership ranges: credits low 0–16, moderate 12–24, high 20–30; demanding
     * courses few 0–2, some 1–4, many 3–6. Difficulty counts use 1–3 easy,
     * 4–6 moderate, and 7–10 demanding. Time adequacy compares net available
     * hours after optional commitments with estimated study need. Consequent stress
     * sets are the same LOW/MODERATE/HIGH sets used by the original engine and
     * aggregation uses max-min with centroid defuzzification.
     * Added rules: HIGH credits AND MANY demanding -> HIGH; MODERATE/HIGH credits
     * AND MANY demanding -> HIGH; SHORT time AND HARD average difficulty -> HIGH;
     * LOW confidence AND (HIGH credits OR SEVERAL demanding) -> HIGH. MODERATE
     * credits AND SEVERAL demanding, SHORT time AND MODERATE difficulty, or
     * MODERATE credits AND MODERATE difficulty -> MODERATE. LOW credits AND FEW
     * demanding, adequate time AND HIGH confidence, or LOW credits AND EASY
     * difficulty -> LOW. Rules combine by minimum antecedent and maximum output
     * aggregation; overlapping memberships deliberately allow gradual transitions.
     */
    fun evaluateDetailed(
        confidence: Double,
        difficulty: Double,
        plannedCredits: Int,
        difficultSubjects: Int,
        moderateSubjects: Int,
        easySubjects: Int,
        availableStudyHours: Double? = null,
        commitmentHours: Double = 0.0,
        maxAllowedCredits: Int = 24
    ): FuzzyEvaluationResult {
        val base = evaluate(confidence, difficulty, plannedCredits)
        val totalSubjects = difficultSubjects + moderateSubjects + easySubjects
        val requiredHours = plannedCredits.coerceAtLeast(0) * 2.0
        val commitments = commitmentHours.coerceAtLeast(0.0)
        val netHours = availableStudyHours?.let { (it.coerceAtLeast(0.0) - commitments).coerceAtLeast(0.0) }
        val cLow = confLow(confidence.coerceIn(1.0, 10.0))
        val cMed = confMedium(confidence.coerceIn(1.0, 10.0))
        val cHigh = confHigh(confidence.coerceIn(1.0, 10.0))
        val dEasy = diffEasy(difficulty.coerceIn(1.0, 10.0))
        val dMod = diffModerate(difficulty.coerceIn(1.0, 10.0))
        val dHard = diffHard(difficulty.coerceIn(1.0, 10.0))
        val creditsLow = trapezoid(plannedCredits.toDouble(), 0.0, 0.0, 12.0, 16.0)
        val creditsModerate = triangle(plannedCredits.toDouble(), 12.0, 18.0, 24.0)
        val creditsHigh = trapezoid(plannedCredits.toDouble(), 20.0, 24.0, 30.0, 30.0)
        val manyDemanding = trapezoid(difficultSubjects.toDouble(), 2.0, 3.0, 6.0, 6.0)
        val severalDemanding = triangle(difficultSubjects.toDouble(), 1.0, 2.5, 4.0)
        val fewDemanding = trapezoid(difficultSubjects.toDouble(), 0.0, 0.0, 1.0, 2.0)
        val hoursRatio = if (netHours == null || requiredHours == 0.0) null else netHours / requiredHours
        val shortTime = hoursRatio?.let { trapezoid(it, 0.0, 0.0, 0.65, 1.0) } ?: 0.0
        val adequateTime = hoursRatio?.let { triangle(it, 0.75, 1.05, 1.4) } ?: 0.0

        // Preserve the original confidence × difficulty rule activations.
        val baseHigh = max(min(cLow, dHard), max(min(cLow, dMod), min(cMed, dHard)))
        val baseModerate = max(min(cLow, dEasy), max(min(cMed, dMod), min(cHigh, dHard)))
        val baseLow = max(min(cMed, dEasy), max(min(cHigh, dMod), min(cHigh, dEasy)))
        // Extended rules add load, concentration of difficult courses, and time adequacy.
        val highActivation = max(baseHigh, max(min(creditsHigh, manyDemanding), max(min(creditsModerate, manyDemanding), max(min(shortTime, dHard), min(cLow, max(creditsHigh, severalDemanding))))))
        val moderateActivation = max(baseModerate, max(min(creditsHigh, severalDemanding), max(min(creditsModerate, severalDemanding), max(min(shortTime, dMod), min(creditsModerate, dMod)))))
        val lowActivation = max(baseLow, max(min(creditsLow, fewDemanding), max(min(adequateTime, cHigh), min(creditsLow, dEasy))))

        var numerator = 0.0
        var denominator = 0.0
        for (step in 0..100) {
            val x = step.toDouble()
            val membership = max(
                min(lowActivation, stressLow(x)),
                max(min(moderateActivation, stressModerate(x)), min(highActivation, stressHigh(x)))
            )
            numerator += x * membership
            denominator += membership
        }
        val stress = if (denominator > 0.0) numerator / denominator else base.stressScore
        val category = when {
            stress < 38.0 -> StressCategory.LOW
            stress < 68.0 -> StressCategory.MODERATE
            else -> StressCategory.HIGH
        }
        val classification = when {
            stress < 38.0 -> WorkloadClassification.BALANCED
            stress < 60.0 -> WorkloadClassification.CHALLENGING
            stress < 80.0 -> WorkloadClassification.HIGH
            else -> WorkloadClassification.OVERLOAD_RISK
        }
        val recommendations = buildList {
            if (difficultSubjects >= 3) add("Several difficult subjects are grouped in this semester; consider moving one that has a valid later placement.")
            if (plannedCredits > base.recommendedCreditHours) add("This plan exceeds the fuzzy recommended load of ${base.recommendedCreditHours} credits.")
            if (plannedCredits > maxAllowedCredits) add("This plan exceeds the configured enrollment limit of $maxAllowedCredits credits and needs an approved valid schedule.")
            if (netHours != null && netHours < requiredHours) add("Available study time after commitments is below the estimated ${requiredHours.toInt()} weekly study hours.")
            if (isEmpty()) add("The proposed workload is within the current estimate; review it against your own circumstances.")
        }
        val why = buildList {
            add("self-reported confidence ${confidence.coerceIn(1.0, 10.0).toInt()}/10")
            add("${plannedCredits} credits across $totalSubjects subjects")
            add("$difficultSubjects difficult, $moderateSubjects moderate, $easySubjects easier subjects")
            if (netHours != null) add("${netHours.toInt()} study hours available after commitments versus about ${requiredHours.toInt()} estimated").also { }
        }.joinToString("; ")
        return base.copy(
            recommendedCreditHours = min(base.recommendedCreditHours, maxAllowedCredits).coerceAtLeast(0),
            stressScore = stress,
            stressCategory = category,
            explanation = "Estimated $classification workload ($why). This is decision support, not a prediction of academic performance.",
            totalSubjects = totalSubjects, difficultSubjects = difficultSubjects, moderateSubjects = moderateSubjects,
            easySubjects = easySubjects, estimatedWeeklyStudyHours = requiredHours,
            availableWeeklyStudyHours = availableStudyHours, commitmentWeeklyHours = commitments,
            netAvailableStudyHours = netHours, workloadClassification = classification,
            recommendations = recommendations
        )
    }

    // --- Membership Functions for Confidence (1 to 10) ---
    // Low: Left trapezoid [1, 1, 3, 5]
    fun confLow(c: Double): Double = trapezoid(c, 1.0, 1.0, 3.0, 5.0)

    // Medium: Triangle [3.5, 5.5, 7.5]
    fun confMedium(c: Double): Double = triangle(c, 3.5, 5.5, 7.5)

    // High: Right trapezoid [6.0, 8.0, 10.0, 10.0]
    fun confHigh(c: Double): Double = trapezoid(c, 6.0, 8.0, 10.0, 10.0)

    // --- Membership Functions for Difficulty (1 to 10) ---
    // Easy: Left trapezoid [1, 1, 3, 5]
    fun diffEasy(d: Double): Double = trapezoid(d, 1.0, 1.0, 3.0, 5.0)

    // Moderate: Triangle [3.5, 5.5, 7.5]
    fun diffModerate(d: Double): Double = triangle(d, 3.5, 5.5, 7.5)

    // Hard: Right trapezoid [6.0, 8.0, 10.0, 10.0]
    fun diffHard(d: Double): Double = trapezoid(d, 6.0, 8.0, 10.0, 10.0)

    // --- Output Stress Consequent Functions (0 to 100) ---
    // Low Stress: [0, 0, 20, 40]
    fun stressLow(s: Double): Double = trapezoid(s, 0.0, 0.0, 20.0, 40.0)

    // Moderate Stress: [30, 50, 70]
    fun stressModerate(s: Double): Double = triangle(s, 30.0, 50.0, 70.0)

    // High Stress: [60, 80, 100, 100]
    fun stressHigh(s: Double): Double = trapezoid(s, 60.0, 80.0, 100.0, 100.0)

    // --- Output Credit Recommendation Consequent Functions (12 to 18) ---
    // Light Credit: [12, 12, 13, 15]
    fun creditLight(cr: Double): Double = trapezoid(cr, 12.0, 12.0, 13.0, 15.0)

    // Standard Credit: [14, 15.5, 17]
    fun creditStandard(cr: Double): Double = triangle(cr, 14.0, 15.5, 17.0)

    // Heavy Credit: [16, 17.5, 18, 18]
    fun creditHeavy(cr: Double): Double = trapezoid(cr, 16.0, 17.5, 18.0, 18.0)

    /**
     * Evaluate rule base and compute centroid defuzzification.
     */
    fun evaluate(
        confidence: Double,
        difficulty: Double,
        plannedCredits: Int = 15
    ): FuzzyEvaluationResult {
        val clampedC = confidence.coerceIn(1.0, 10.0)
        val clampedD = difficulty.coerceIn(1.0, 10.0)

        // Fuzzification
        val cLow = confLow(clampedC)
        val cMed = confMedium(clampedC)
        val cHigh = confHigh(clampedC)

        val dEasy = diffEasy(clampedD)
        val dMod = diffModerate(clampedD)
        val dHard = diffHard(clampedD)

        // Rule Matrix for Stress:
        // 1. IF C is Low AND D is Hard -> Stress High
        val r1 = min(cLow, dHard)
        // 2. IF C is Low AND D is Mod -> Stress High
        val r2 = min(cLow, dMod)
        // 3. IF C is Low AND D is Easy -> Stress Moderate
        val r3 = min(cLow, dEasy)
        // 4. IF C is Med AND D is Hard -> Stress High
        val r4 = min(cMed, dHard)
        // 5. IF C is Med AND D is Mod -> Stress Moderate
        val r5 = min(cMed, dMod)
        // 6. IF C is Med AND D is Easy -> Stress Low
        val r6 = min(cMed, dEasy)
        // 7. IF C is High AND D is Hard -> Stress Moderate
        val r7 = min(cHigh, dHard)
        // 8. IF C is High AND D is Mod -> Stress Low
        val r8 = min(cHigh, dMod)
        // 9. IF C is High AND D is Easy -> Stress Low
        val r9 = min(cHigh, dEasy)

        // Aggregated firing strengths for Stress:
        val stressRuleHigh = max(r1, max(r2, r4))
        val stressRuleMod = max(r3, max(r5, r7))
        val stressRuleLow = max(r6, max(r8, r9))

        // Rule Matrix for Credits:
        // High Stress / Low Confidence -> Light Credits (12-14)
        // Moderate Stress -> Standard Credits (15-16)
        // Low Stress / High Confidence -> Heavy Credits (17-18)
        val creditRuleLight = stressRuleHigh
        val creditRuleStandard = stressRuleMod
        val creditRuleHeavy = stressRuleLow

        // Defuzzification: Centroid for Stress (Domain 0 to 100 in steps of 1.0)
        var stressNumerator = 0.0
        var stressDenominator = 0.0
        for (x in 0..100) {
            val sx = x.toDouble()
            val muLow = min(stressRuleLow, stressLow(sx))
            val muMod = min(stressRuleMod, stressModerate(sx))
            val muHigh = min(stressRuleHigh, stressHigh(sx))
            val muAgg = max(muLow, max(muMod, muHigh))

            stressNumerator += sx * muAgg
            stressDenominator += muAgg
        }
        val crispBaseStress = if (stressDenominator > 0.0) {
            stressNumerator / stressDenominator
        } else 50.0

        // Additional credit-load modifier for stress:
        // Blueprint baseline assumes 15 credits is standard.
        // If planned credits > 18 or < 12, adjust stress smoothly:
        val creditOverloadRatio = ((plannedCredits - 15) / 10.0).coerceIn(-0.3, 0.4)
        val finalStress = (crispBaseStress * (1.0 + creditOverloadRatio)).coerceIn(0.0, 100.0)

        // Defuzzification: Centroid for Credits (Domain 12 to 18 in steps of 0.2)
        var creditNumerator = 0.0
        var creditDenominator = 0.0
        var step = 12.0
        while (step <= 18.0) {
            val muLight = min(creditRuleLight, creditLight(step))
            val muStd = min(creditRuleStandard, creditStandard(step))
            val muHvy = min(creditRuleHeavy, creditHeavy(step))
            val muAgg = max(muLight, max(muStd, muHvy))

            creditNumerator += step * muAgg
            creditDenominator += muAgg
            step += 0.2
        }
        val crispCredits = if (creditDenominator > 0.0) {
            (creditNumerator / creditDenominator).toInt()
        } else 15

        val category = when {
            finalStress < 38.0 -> StressCategory.LOW
            finalStress < 68.0 -> StressCategory.MODERATE
            else -> StressCategory.HIGH
        }

        val explanation = buildString {
            append("Estimated stress is ${finalStress.toInt()}% ($category) ")
            append("based on student confidence ($clampedC/10) and course difficulty ($clampedD/10). ")
            append("Mamdani inference recommends an optimal cap of $crispCredits credit units this semester.")
        }

        return FuzzyEvaluationResult(
            confidenceInput = clampedC,
            difficultyInput = clampedD,
            plannedCredits = plannedCredits,
            recommendedCreditHours = crispCredits.coerceIn(12, 18),
            stressScore = finalStress,
            stressCategory = category,
            explanation = explanation
        )
    }

    private fun triangle(x: Double, a: Double, b: Double, c: Double): Double {
        return when {
            x <= a || x >= c -> 0.0
            x == b -> 1.0
            x < b -> (x - a) / (b - a)
            else -> (c - x) / (c - b)
        }
    }

    private fun trapezoid(x: Double, a: Double, b: Double, c: Double, d: Double): Double {
        return when {
            x <= a || x >= d -> 0.0
            x in b..c -> 1.0
            x < b -> (x - a) / (b - a)
            else -> (d - x) / (d - c)
        }
    }
}
