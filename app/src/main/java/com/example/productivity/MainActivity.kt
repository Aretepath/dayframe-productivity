package com.example.productivity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import org.json.JSONException
import java.io.IOException

internal val Canvas = Color(0xFF101114)

private data class PlanLoadResult(
    val plans: List<SavedPlan>,
    val lastSavedPlanId: String?,
    val error: String?
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFFC7F36B),
                    onPrimary = Color(0xFF101114),
                    secondary = Color(0xFFC6B8FF),
                    background = Color(0xFF101114),
                    onBackground = Color(0xFFF4F2EE),
                    surface = Color(0xFF1A1C20),
                    onSurface = Color(0xFFF4F2EE),
                    error = Color(0xFFFFB4AB)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Canvas
                ) {
                    ProductivityApp()
                }
            }
        }
    }
}

@Composable
private fun ProductivityApp() {
    val context = LocalContext.current.applicationContext
    val planStore = remember(context) { PlanStore(context) }
    val legacyGoalStore = remember(context) { GoalStore(context) }
    val loadResult = remember(planStore, legacyGoalStore) {
        try {
            val plans = planStore.listPlans().toMutableList()
            if (plans.isEmpty()) {
                val oldGoals = legacyGoalStore.load()
                if (oldGoals.isNotEmpty()) {
                    val migratedPlan = planStore.savePlan(
                        name = "My Plan",
                        session = PlanSession(
                            id = null,
                            name = "",
                            goals = oldGoals,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    legacyGoalStore.clear()
                    plans.add(migratedPlan)
                }
            }
            PlanLoadResult(plans, planStore.lastSavedPlanId(), null)
        } catch (error: IOException) {
            PlanLoadResult(emptyList(), null, "Saved plans could not be read: ${error.message}")
        } catch (error: JSONException) {
            PlanLoadResult(emptyList(), null, "Saved plans contain invalid data: ${error.message}")
        } catch (error: IllegalArgumentException) {
            PlanLoadResult(emptyList(), null, "Saved plans contain invalid data: ${error.message}")
        }
    }
    var storageError by remember(loadResult) { mutableStateOf(loadResult.error) }
    var savedPlans by remember(loadResult) { mutableStateOf(loadResult.plans) }
    var lastSavedPlanId by remember(loadResult) { mutableStateOf(loadResult.lastSavedPlanId) }
    var activePlan by remember { mutableStateOf<PlanSession?>(null) }
    var destination by remember { mutableStateOf(AppDestination.MENU) }

    fun savePlan(name: String): Boolean {
        val session = activePlan ?: return false
        try {
            val savedPlan = planStore.savePlan(name, session)
            savedPlans = (savedPlans.filterNot { it.id == savedPlan.id } + savedPlan)
                .sortedByDescending { it.modifiedAt }
            lastSavedPlanId = savedPlan.id
            activePlan = PlanSession.from(savedPlan)
            storageError = null
            return true
        } catch (error: IOException) {
            storageError = "Plan could not be saved: ${error.message}"
        } catch (error: JSONException) {
            storageError = "Plan could not be saved: ${error.message}"
        } catch (error: IllegalArgumentException) {
            storageError = "Plan could not be saved: ${error.message}"
        }
        return false
    }

    fun loadPlan(id: String) {
        try {
            val savedPlan = planStore.loadPlan(id)
            activePlan = PlanSession.from(savedPlan)
            savedPlans = savedPlans.map { if (it.id == id) savedPlan else it }
            destination = AppDestination.HOME
            storageError = null
        } catch (error: IOException) {
            storageError = "Plan could not be loaded: ${error.message}"
        } catch (error: JSONException) {
            storageError = "Plan could not be loaded: ${error.message}"
        } catch (error: IllegalArgumentException) {
            storageError = "Plan could not be loaded: ${error.message}"
        }
    }

    fun addOrUpdateGoal(goal: Goal) {
        val session = activePlan ?: return
        val updatedGoals = session.goals.toMutableList()
        val index = updatedGoals.indexOfFirst { it.id == goal.id }
        if (index == -1) updatedGoals.add(goal) else updatedGoals[index] = goal
        activePlan = session.copy(goals = updatedGoals)
    }

    fun updateStatus(goal: Goal, status: GoalStatus) {
        val completedAt = when {
            status != GoalStatus.COMPLETE -> null
            goal.status == GoalStatus.COMPLETE -> goal.completedAt
            else -> System.currentTimeMillis()
        }
        addOrUpdateGoal(goal.copy(status = status, completedAt = completedAt))
    }

    fun toggleStep(goal: Goal, stepId: String) {
        val updatedSteps = goal.steps.map { step ->
            if (step.id == stepId) step.copy(isComplete = !step.isComplete) else step
        }
        addOrUpdateGoal(goal.copy(steps = updatedSteps))
    }

    if (destination == AppDestination.MENU) {
        MainMenu(
            storageError = storageError,
            canContinue = savedPlans.isNotEmpty(),
            onStartNewPlan = {
                activePlan = PlanSession.newPlan()
                destination = AppDestination.HOME
            },
            onContinuePlan = {
                val id = lastSavedPlanId
                    ?.takeIf { savedId -> savedPlans.any { it.id == savedId } }
                    ?: savedPlans.firstOrNull()?.id
                if (id != null) loadPlan(id)
            },
            onLoadPreviousPlan = { destination = AppDestination.LOAD_PLAN }
        )
    } else {
        MainScreens(
            plan = activePlan,
            savedPlans = savedPlans,
            storageError = storageError,
            destination = destination,
            onDestinationChange = { destination = it },
            onSaveGoal = ::addOrUpdateGoal,
            onUpdateStatus = ::updateStatus,
            onToggleStep = ::toggleStep,
            onSavePlan = ::savePlan,
            onClosePlan = {
                activePlan = null
                destination = AppDestination.MENU
            },
            onLoadPlan = ::loadPlan,
            onReturnToMenu = { destination = AppDestination.MENU }
        )
    }
}
