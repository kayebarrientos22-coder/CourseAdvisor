package com.courseadvisor.core.graph

import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus

sealed class CycleCheckResult {
    data object NoCycle : CycleCheckResult()
    data class HasCycle(val cyclePath: List<String>, val message: String) : CycleCheckResult()
}

data class PrerequisiteResolution(
    val targetCourseCode: String,
    val requiredCourseCodes: List<String>,      // All prerequisites in topological dependency order (deepest prerequisite first)
    val missingCourseCodes: List<String>,       // Incomplete prerequisites that student still needs
    val satisfiedCourseCodes: List<String>,     // Prerequisites already marked COMPLETED
    val inProgressCourseCodes: List<String>,    // Prerequisites currently IN_PROGRESS (not yet counted as satisfied)
    val directPrerequisites: List<String>,      // Direct dependencies of target
    val isEligibleNow: Boolean,                 // True if all prerequisites are COMPLETED
    val blockingReasons: List<String>           // Human-readable transparent explanation
)

class PrerequisiteGraphEngine(
    coursesList: List<Course>
) {
    // Map by course code for quick O(1) lookups
    private val courseMap: Map<String, Course> = coursesList.associateBy { it.code }

    // Adjacency list: Course -> List of direct prerequisites it depends on (u requires v)
    private val prereqMap: Map<String, List<String>> = coursesList.associate { course ->
        course.code to course.prerequisites.filter { prereqCode -> courseMap.containsKey(prereqCode) }
    }

    // Reverse adjacency list: Prereq -> List of courses that require it
    private val dependentsMap: Map<String, List<String>> = run {
        val map = mutableMapOf<String, MutableList<String>>()
        for ((courseCode, prereqs) in prereqMap) {
            for (p in prereqs) {
                map.getOrPut(p) { mutableListOf() }.add(courseCode)
            }
        }
        map
    }

    /**
     * Cycle detection using Tarjan's / DFS with 3-color marking:
     * 0 = Unvisited (White), 1 = Visiting/Active Stack (Gray), 2 = Visited (Black).
     */
    fun detectCycle(): CycleCheckResult {
        val color = mutableMapOf<String, Int>() // 0: White, 1: Gray, 2: Black
        val parent = mutableMapOf<String, String>()

        for (code in courseMap.keys) {
            if (color.getOrDefault(code, 0) == 0) {
                val cycle = dfsCycle(code, color, parent)
                if (cycle != null) {
                    val cycleStr = cycle.joinToString(" -> ")
                    return CycleCheckResult.HasCycle(
                        cyclePath = cycle,
                        message = "Circular prerequisite dependency detected: $cycleStr"
                    )
                }
            }
        }
        return CycleCheckResult.NoCycle
    }

    private fun dfsCycle(
        u: String,
        color: MutableMap<String, Int>,
        parent: MutableMap<String, String>
    ): List<String>? {
        color[u] = 1 // Gray (in progress)

        for (v in prereqMap[u].orEmpty()) {
            if (color.getOrDefault(v, 0) == 1) {
                // Back edge found -> Cycle detected!
                val cycle = mutableListOf(v, u)
                var curr = u
                while (parent.containsKey(curr) && parent[curr] != v) {
                    curr = parent[curr]!!
                    cycle.add(curr)
                }
                cycle.reverse()
                return cycle
            }
            if (color.getOrDefault(v, 0) == 0) {
                parent[v] = u
                val res = dfsCycle(v, color, parent)
                if (res != null) return res
            }
        }

        color[u] = 2 // Black (done)
        return null
    }

    /**
     * Backward Chaining Prerequisite Traversal:
     * Traverses backward from targetCourseCode, gathering all ancestor prerequisites.
     * Orders them topologically so that foundational prerequisites come first.
     */
    fun resolvePrerequisites(
        targetCourseCode: String,
        studentStatusMap: Map<String, CourseStatus>
    ): PrerequisiteResolution {
        val target = courseMap[targetCourseCode]
            ?: return PrerequisiteResolution(
                targetCourseCode = targetCourseCode,
                requiredCourseCodes = emptyList(),
                missingCourseCodes = emptyList(),
                satisfiedCourseCodes = emptyList(),
                inProgressCourseCodes = emptyList(),
                directPrerequisites = emptyList(),
                isEligibleNow = false,
                blockingReasons = listOf("Course $targetCourseCode not found in curriculum.")
            )

        // Cycle check guard
        val cycleCheck = detectCycle()
        if (cycleCheck is CycleCheckResult.HasCycle) {
            return PrerequisiteResolution(
                targetCourseCode = targetCourseCode,
                requiredCourseCodes = emptyList(),
                missingCourseCodes = emptyList(),
                satisfiedCourseCodes = emptyList(),
                inProgressCourseCodes = emptyList(),
                directPrerequisites = target.prerequisites,
                isEligibleNow = false,
                blockingReasons = listOf(cycleCheck.message)
            )
        }

        // Backward traversal via DFS to collect all required ancestors (excluding target itself)
        val allRequiredSet = mutableSetOf<String>()
        val directPrereqs = target.prerequisites.filter { courseMap.containsKey(it) }

        fun collectPrereqs(code: String) {
            val prereqs = prereqMap[code].orEmpty()
            for (p in prereqs) {
                if (allRequiredSet.add(p)) {
                    collectPrereqs(p)
                }
            }
        }
        collectPrereqs(targetCourseCode)

        // Topological ordering of allRequiredSet:
        // A node with no pending prerequisites in this subgraph comes first.
        val inDegree = mutableMapOf<String, Int>()
        for (code in allRequiredSet) {
            inDegree[code] = 0
        }
        for (code in allRequiredSet) {
            for (p in prereqMap[code].orEmpty()) {
                if (allRequiredSet.contains(p)) {
                    // code depends on p, so in dependency order p must come BEFORE code.
                    // If we define graph as p -> code, inDegree of code increases.
                    inDegree[code] = inDegree.getOrDefault(code, 0) + 1
                }
            }
        }

        val queue = ArrayDeque<String>()
        for ((code, deg) in inDegree) {
            if (deg == 0) queue.add(code)
        }

        val sortedList = mutableListOf<String>()
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            sortedList.add(curr)

            // For any course in allRequiredSet that directly depends on curr:
            for (dependent in dependentsMap[curr].orEmpty()) {
                if (allRequiredSet.contains(dependent)) {
                    val newDeg = inDegree.getOrDefault(dependent, 0) - 1
                    inDegree[dependent] = newDeg
                    if (newDeg == 0) {
                        queue.add(dependent)
                    }
                }
            }
        }

        // Partition by student status
        val satisfied = mutableListOf<String>()
        val inProgress = mutableListOf<String>()
        val missing = mutableListOf<String>()
        val blockingReasons = mutableListOf<String>()

        for (code in sortedList) {
            val status = studentStatusMap[code] ?: CourseStatus.NOT_TAKEN
            when (status) {
                CourseStatus.COMPLETED -> satisfied.add(code)
                CourseStatus.IN_PROGRESS -> {
                    inProgress.add(code)
                    missing.add(code) // In progress is NOT yet completed
                    blockingReasons.add("$code is currently in progress (must be passed first)")
                }
                CourseStatus.NOT_TAKEN -> {
                    missing.add(code)
                    blockingReasons.add("$code is not yet taken")
                }
            }
        }

        val isEligibleNow = directPrereqs.all { prereqCode ->
            studentStatusMap[prereqCode] == CourseStatus.COMPLETED
        }

        if (isEligibleNow) {
            blockingReasons.clear()
            blockingReasons.add("Eligible: All direct prerequisites are completed.")
        }

        return PrerequisiteResolution(
            targetCourseCode = targetCourseCode,
            requiredCourseCodes = sortedList,
            missingCourseCodes = missing,
            satisfiedCourseCodes = satisfied,
            inProgressCourseCodes = inProgress,
            directPrerequisites = directPrereqs,
            isEligibleNow = isEligibleNow,
            blockingReasons = blockingReasons
        )
    }

    /**
     * Compute tier levels (Tier 0: no unfulfilled prerequisites; Tier N: depends on Tier N-1).
     */
    fun computeTopologicalTiers(
        courseCodes: Set<String>,
        completedSet: Set<String>
    ): Map<String, Int> {
        val tiers = mutableMapOf<String, Int>()

        fun getTier(code: String, visitedInPath: MutableSet<String>): Int {
            if (tiers.containsKey(code)) return tiers[code]!!
            if (completedSet.contains(code)) return -1 // Already completed

            visitedInPath.add(code)
            val prereqs = prereqMap[code].orEmpty()
            var maxPrereqTier = -1

            for (p in prereqs) {
                if (!completedSet.contains(p) && courseCodes.contains(p)) {
                    if (visitedInPath.contains(p)) {
                        // Cycle detected, break to avoid infinite loop
                        continue
                    }
                    val pTier = getTier(p, visitedInPath)
                    if (pTier > maxPrereqTier) {
                        maxPrereqTier = pTier
                    }
                }
            }
            visitedInPath.remove(code)

            val myTier = maxPrereqTier + 1
            tiers[code] = myTier
            return myTier
        }

        for (c in courseCodes) {
            if (!completedSet.contains(c)) {
                getTier(c, mutableSetOf())
            }
        }
        return tiers
    }

    fun getCourse(code: String): Course? = courseMap[code]
    fun getAllCourses(): List<Course> = courseMap.values.toList()
    fun getDirectPrerequisites(code: String): List<String> = prereqMap[code].orEmpty()
    fun getDirectDependents(code: String): List<String> = dependentsMap[code].orEmpty()
}
