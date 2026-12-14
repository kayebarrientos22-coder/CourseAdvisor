package com.courseadvisor.core.planner

import com.courseadvisor.core.model.SharedPlan

data class TermStressFinding(
    val termIndex: Int,
    val stressScore: Double,
    val credits: Int,
    val recommendedCredits: Int,
    val message: String
)

data class StressReport(
    val averageStress: Double,
    val peakStress: Double,
    val peakTermIndex: Int?,
    val highStressTerms: List<Int>,
    val overloadedTerms: List<Int>,
    val findings: List<TermStressFinding>,
    val verdict: String
)

/**
 * Advisor "Check Stress Level": summarizes the fuzzy stress scores embedded in a shared plan and
 * flags terms that are high-stress or carry more units than the student's recommended load.
 */
object PlanStressAnalyzer {
    const val HIGH_STRESS_THRESHOLD = 65.0

    fun analyze(plan: SharedPlan): StressReport {
        if (plan.terms.isEmpty()) {
            return StressReport(0.0, 0.0, null, emptyList(), emptyList(), emptyList(), "Plan has no remaining terms.")
        }
        val avg = plan.terms.map { it.stressScore }.average()
        val peak = plan.terms.maxBy { it.stressScore }
        val high = plan.terms.filter { it.stressScore >= HIGH_STRESS_THRESHOLD || it.stressCategory == "HIGH" }
        val overloaded = plan.terms.filter { it.totalCredits > it.recommendedCredits }

        val findings = plan.terms.mapNotNull { t ->
            val isHigh = t in high
            val isOver = t in overloaded
            when {
                isHigh && isOver -> TermStressFinding(t.index, t.stressScore, t.totalCredits, t.recommendedCredits,
                    "High stress (${t.stressScore.toInt()}%) with ${t.totalCredits}u vs recommended ${t.recommendedCredits}u — consider moving a course out.")
                isHigh -> TermStressFinding(t.index, t.stressScore, t.totalCredits, t.recommendedCredits,
                    "High stress (${t.stressScore.toInt()}%) driven by course difficulty.")
                isOver -> TermStressFinding(t.index, t.stressScore, t.totalCredits, t.recommendedCredits,
                    "${t.totalCredits}u exceeds the recommended ${t.recommendedCredits}u load.")
                else -> null
            }
        }

        val verdict = when {
            high.isEmpty() && overloaded.isEmpty() -> "Balanced plan: no high-stress or overloaded terms."
            high.size >= 3 -> "Heavy plan: ${high.size} high-stress terms. Recommend redistributing difficult courses."
            else -> "Mostly manageable: review ${findings.size} flagged term(s)."
        }

        return StressReport(
            averageStress = avg,
            peakStress = peak.stressScore,
            peakTermIndex = peak.index,
            highStressTerms = high.map { it.index },
            overloadedTerms = overloaded.map { it.index },
            findings = findings,
            verdict = verdict
        )
    }
}
