package com.example.productivity

import java.util.UUID

enum class Priority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

enum class GoalStatus(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    COMPLETE("Complete"),
    ABANDONED("Abandoned")
}

val goalCategories = listOf(
    "House",
    "Fitness",
    "Health",
    "Fun",
    "Social",
    "Work",
    "Learning",
    "Finance",
    "Personal",
    "Community"
)

data class Goal(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val priority: Priority,
    val targetDate: Long,
    val category: String,
    val status: GoalStatus = GoalStatus.NOT_STARTED,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val steps: List<GoalStep> = emptyList()
) {
    val progress: Float
        get() = if (steps.isEmpty()) 0f else steps.count { it.isComplete }.toFloat() / steps.size

    val progressPercent: Int
        get() = (progress * 100).toInt()
}

data class GoalStep(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val isComplete: Boolean = false
)

data class SavedPlan(
    val id: String,
    val name: String,
    val goals: List<Goal>,
    val createdAt: Long,
    val modifiedAt: Long
)

data class PlanSession(
    val id: String?,
    val name: String,
    val goals: List<Goal>,
    val createdAt: Long,
    val savedGoals: List<Goal>? = null
) {
    val hasUnsavedChanges: Boolean
        get() = if (savedGoals == null) goals.isNotEmpty() else goals != savedGoals

    companion object {
        fun newPlan() = PlanSession(
            id = null,
            name = "",
            goals = emptyList(),
            createdAt = System.currentTimeMillis()
        )

        fun from(savedPlan: SavedPlan) = PlanSession(
            id = savedPlan.id,
            name = savedPlan.name,
            goals = savedPlan.goals,
            createdAt = savedPlan.createdAt,
            savedGoals = savedPlan.goals
        )
    }
}
