package com.example.productivity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalProgressTest {
    @Test
    fun oneCompletedStepOutOfFiveIsTwentyPercent() {
        val goal = goalWithSteps(
            (1..5).map { index ->
                GoalStep(title = "Step $index", isComplete = index == 1)
            }
        )

        assertEquals(20, goal.progressPercent)
    }

    @Test
    fun goalWithoutStepsHasZeroProgress() {
        assertEquals(0, goalWithSteps(emptyList()).progressPercent)
    }

    @Test
    fun unsavedPlanTracksChangesAgainstItsSavedGoals() {
        val goal = goalWithSteps(emptyList())
        val savedPlan = SavedPlan(
            id = "saved-plan",
            name = "My Plan",
            goals = listOf(goal),
            createdAt = 1L,
            modifiedAt = 2L
        )
        val session = PlanSession.from(savedPlan)

        assertFalse(session.hasUnsavedChanges)
        assertTrue(session.copy(goals = emptyList()).hasUnsavedChanges)
        assertFalse(PlanSession.newPlan().hasUnsavedChanges)
        assertTrue(PlanSession.newPlan().copy(goals = listOf(goal)).hasUnsavedChanges)
    }

    private fun goalWithSteps(steps: List<GoalStep>) = Goal(
        name = "Sample goal",
        description = "",
        priority = Priority.MEDIUM,
        targetDate = 1L,
        category = "Personal",
        steps = steps
    )
}
