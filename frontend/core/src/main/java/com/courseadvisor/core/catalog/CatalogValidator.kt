package com.courseadvisor.core.catalog

import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CurriculumData

enum class IssueSeverity { ERROR, WARNING }

enum class IssueType {
    DUPLICATE_CODE,
    EMPTY_TITLE,
    INVALID_UNITS,
    SELF_PREREQUISITE,
    UNKNOWN_PREREQUISITE,
    CYCLE,
    PREREQUISITE_SCHEDULED_LATER,
    UNIT_TOTAL_MISMATCH
}

sealed class CatalogFix {
    abstract val label: String

    /** Remove the edge "courseCode requires prerequisiteCode". */
    data class RemovePrerequisite(val courseCode: String, val prerequisiteCode: String) : CatalogFix() {
        override val label: String get() = "Remove $prerequisiteCode from $courseCode prerequisites"
    }

    data class SyncTotalUnits(val newTotal: Int) : CatalogFix() {
        override val label: String get() = "Set declared total units to $newTotal"
    }
}

data class CatalogIssue(
    val severity: IssueSeverity,
    val type: IssueType,
    val courseCode: String?,
    val message: String,
    val cyclePath: List<String> = emptyList(),
    /** Candidate fixes; the first one is the recommended fix. */
    val fixes: List<CatalogFix> = emptyList()
)

data class ValidationReport(val issues: List<CatalogIssue>) {
    val errors: List<CatalogIssue> get() = issues.filter { it.severity == IssueSeverity.ERROR }
    val warnings: List<CatalogIssue> get() = issues.filter { it.severity == IssueSeverity.WARNING }
    val cycles: List<CatalogIssue> get() = issues.filter { it.type == IssueType.CYCLE }
    val isPublishable: Boolean get() = errors.isEmpty()
}

/**
 * Admin-side curriculum validation ("Validate Cycles" + "Fix Cycle Errors").
 *
 * Unlike the planner's single-cycle guard, this finds EVERY cyclic region by computing
 * strongly connected components (Tarjan), then extracts a concrete shortest cycle per region
 * and proposes which prerequisite edge to remove.
 */
object CatalogValidator {

    fun validate(curriculum: CurriculumData): ValidationReport {
        val issues = mutableListOf<CatalogIssue>()
        val courses = curriculum.courses
        val byCode = courses.groupBy { it.code }

        byCode.filter { it.value.size > 1 }.forEach { (code, dupes) ->
            issues += CatalogIssue(
                IssueSeverity.ERROR, IssueType.DUPLICATE_CODE, code,
                "Course code $code is defined ${dupes.size} times."
            )
        }

        val codeSet = byCode.keys
        for (c in courses) {
            if (c.title.isBlank()) {
                issues += CatalogIssue(IssueSeverity.ERROR, IssueType.EMPTY_TITLE, c.code, "${c.code} has no title.")
            }
            if (c.totalUnits <= 0 || c.lectureUnits < 0 || c.labUnits < 0) {
                issues += CatalogIssue(
                    IssueSeverity.ERROR, IssueType.INVALID_UNITS, c.code,
                    "${c.code} has invalid units (lec ${c.lectureUnits}, lab ${c.labUnits}, total ${c.totalUnits})."
                )
            }
            if (c.code in c.prerequisites) {
                issues += CatalogIssue(
                    IssueSeverity.ERROR, IssueType.SELF_PREREQUISITE, c.code,
                    "${c.code} lists itself as a prerequisite.",
                    cyclePath = listOf(c.code),
                    fixes = listOf(CatalogFix.RemovePrerequisite(c.code, c.code))
                )
            }
            c.prerequisites.filter { it != c.code && it !in codeSet }.forEach { missing ->
                issues += CatalogIssue(
                    IssueSeverity.ERROR, IssueType.UNKNOWN_PREREQUISITE, c.code,
                    "${c.code} requires $missing, which is not in the catalog.",
                    fixes = listOf(CatalogFix.RemovePrerequisite(c.code, missing))
                )
            }
        }

        // Cycles
        for (cycle in findCycles(courses)) {
            val path = cycle + cycle.first()
            val edges = cycle.indices.map { i -> cycle[i] to cycle[(i + 1) % cycle.size] }
            val lookup = courses.associateBy { it.code }
            // Recommend removing the edge that points "forward" in the prospectus (a course requiring
            // something scheduled at the same time or later is the most likely data-entry mistake).
            val ranked = edges.sortedByDescending { (course, prereq) ->
                val ct = lookup[course]?.curriculumTerm?.orderIndex ?: 0
                val pt = lookup[prereq]?.curriculumTerm?.orderIndex ?: 0
                pt - ct
            }
            issues += CatalogIssue(
                severity = IssueSeverity.ERROR,
                type = IssueType.CYCLE,
                courseCode = cycle.first(),
                message = "Circular prerequisites: ${path.joinToString(" → ")}",
                cyclePath = path,
                fixes = ranked.map { (course, prereq) -> CatalogFix.RemovePrerequisite(course, prereq) }
            )
        }

        // Ordering warnings (not blocking)
        val lookup = courses.associateBy { it.code }
        for (c in courses) {
            for (p in c.prerequisites) {
                val pc = lookup[p] ?: continue
                if (p != c.code && pc.curriculumTerm.orderIndex >= c.curriculumTerm.orderIndex) {
                    issues += CatalogIssue(
                        IssueSeverity.WARNING, IssueType.PREREQUISITE_SCHEDULED_LATER, c.code,
                        "${c.code} (${c.curriculumTerm.displayName}) requires $p, which the prospectus places in ${pc.curriculumTerm.displayName}.",
                        fixes = listOf(CatalogFix.RemovePrerequisite(c.code, p))
                    )
                }
            }
        }

        val actualTotal = courses.sumOf { it.totalUnits }
        if (actualTotal != curriculum.totalUnits) {
            issues += CatalogIssue(
                IssueSeverity.WARNING, IssueType.UNIT_TOTAL_MISMATCH, null,
                "Declared total is ${curriculum.totalUnits} units but courses sum to $actualTotal units.",
                fixes = listOf(CatalogFix.SyncTotalUnits(actualTotal))
            )
        }

        return ValidationReport(issues)
    }

    fun applyFix(curriculum: CurriculumData, fix: CatalogFix): CurriculumData = when (fix) {
        is CatalogFix.RemovePrerequisite -> curriculum.copy(
            courses = curriculum.courses.map { c ->
                if (c.code == fix.courseCode) c.copy(prerequisites = c.prerequisites - fix.prerequisiteCode) else c
            }
        )
        is CatalogFix.SyncTotalUnits -> curriculum.copy(totalUnits = fix.newTotal)
    }

    /**
     * Returns one representative cycle per strongly connected component (size > 1).
     * Each cycle is listed in "requires" order: c[0] requires c[1], ..., c[n-1] requires c[0].
     * Self-loops are reported separately as SELF_PREREQUISITE.
     */
    fun findCycles(courses: List<Course>): List<List<String>> {
        val codes = courses.map { it.code }.distinct()
        val codeSet = codes.toSet()
        val adj: Map<String, List<String>> = courses.groupBy { it.code }.mapValues { (code, list) ->
            list.flatMap { it.prerequisites }.filter { it in codeSet && it != code }.distinct()
        }

        // Iterative Tarjan SCC
        var index = 0
        val idx = HashMap<String, Int>()
        val low = HashMap<String, Int>()
        val onStack = HashSet<String>()
        val stack = ArrayDeque<String>()
        val sccs = mutableListOf<List<String>>()

        for (start in codes) {
            if (start in idx) continue
            val work = ArrayDeque<Pair<String, Int>>()
            work.addLast(start to 0)
            while (work.isNotEmpty()) {
                val (v, i) = work.removeLast()
                if (i == 0) {
                    idx[v] = index; low[v] = index; index++
                    stack.addLast(v); onStack += v
                }
                val neighbors = adj[v].orEmpty()
                if (i < neighbors.size) {
                    work.addLast(v to i + 1)
                    val w = neighbors[i]
                    if (w !in idx) {
                        work.addLast(w to 0)
                    } else if (w in onStack) {
                        low[v] = minOf(low[v]!!, idx[w]!!)
                    }
                } else {
                    // finished v: propagate low-link to parent
                    if (low[v] == idx[v]) {
                        val comp = mutableListOf<String>()
                        while (true) {
                            val w = stack.removeLast()
                            onStack -= w
                            comp += w
                            if (w == v) break
                        }
                        if (comp.size > 1) sccs += comp
                    }
                    val parent = work.lastOrNull()?.first
                    if (parent != null) low[parent] = minOf(low[parent]!!, low[v]!!)
                }
            }
        }

        // Shortest cycle through the smallest code of each SCC (deterministic output)
        return sccs.map { comp ->
            val inComp = comp.toSet()
            val s = comp.minOrNull()!!
            val prev = HashMap<String, String>()
            val queue = ArrayDeque<String>()
            val seen = HashSet<String>()
            var closing: String? = null
            for (n in adj[s].orEmpty().filter { it in inComp }) {
                if (seen.add(n)) { prev[n] = s; queue.addLast(n) }
            }
            while (queue.isNotEmpty() && closing == null) {
                val u = queue.removeFirst()
                for (n in adj[u].orEmpty()) {
                    if (n !in inComp) continue
                    if (n == s) { closing = u; break }
                    if (seen.add(n)) { prev[n] = u; queue.addLast(n) }
                }
            }
            val path = mutableListOf<String>()
            var cur: String? = closing
            while (cur != null && cur != s) { path += cur; cur = prev[cur] }
            path += s
            path.reverse()
            path
        }.sortedBy { it.first() }
    }
}
