package com.example.productivity

import android.content.Context
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class GoalStore(context: Context) {
    private val preferences = context.getSharedPreferences("dayframe_goals", Context.MODE_PRIVATE)

    fun load(): List<Goal> {
        val savedGoals = preferences.getString(KEY_GOALS, null) ?: return emptyList()
        return GoalJsonCodec.decode(JSONArray(savedGoals))
    }

    fun clear() {
        preferences.edit().remove(KEY_GOALS).apply()
    }

    private companion object {
        const val KEY_GOALS = "goals"
    }
}

internal object GoalJsonCodec {
    fun encode(goals: List<Goal>): JSONArray = JSONArray().apply {
        goals.forEach { goal ->
            put(
                JSONObject()
                    .put("id", goal.id)
                    .put("name", goal.name)
                    .put("description", goal.description)
                    .put("priority", goal.priority.name)
                    .put("targetDate", goal.targetDate)
                    .put("category", goal.category)
                    .put("status", goal.status.name)
                    .put("createdAt", goal.createdAt)
                    .put("completedAt", goal.completedAt ?: JSONObject.NULL)
                    .put("steps", JSONArray().apply {
                        goal.steps.forEach { step ->
                            put(
                                JSONObject()
                                    .put("id", step.id)
                                    .put("title", step.title)
                                    .put("isComplete", step.isComplete)
                            )
                        }
                    })
            )
        }
    }

    fun decode(jsonGoals: JSONArray): List<Goal> =
        List(jsonGoals.length()) { index ->
            val item = jsonGoals.getJSONObject(index)
            val steps = if (!item.has("steps")) {
                emptyList()
            } else {
                val jsonSteps = item.getJSONArray("steps")
                List(jsonSteps.length()) { stepIndex ->
                    val jsonStep = jsonSteps.getJSONObject(stepIndex)
                    GoalStep(
                        id = jsonStep.getString("id"),
                        title = jsonStep.getString("title"),
                        isComplete = jsonStep.getBoolean("isComplete")
                    )
                }
            }

            Goal(
                id = item.getString("id"),
                name = item.getString("name"),
                description = item.getString("description"),
                priority = enumValue(item.getString("priority"), Priority.values()),
                targetDate = item.getLong("targetDate"),
                category = item.getString("category"),
                status = enumValue(item.getString("status"), GoalStatus.values()),
                createdAt = item.getLong("createdAt"),
                completedAt = if (item.isNull("completedAt")) null else item.getLong("completedAt"),
                steps = steps
            )
        }

    private fun <T : Enum<T>> enumValue(value: String, values: Array<T>): T =
        values.firstOrNull { it.name == value }
            ?: throw JSONException("Unknown saved goal value: $value")
}
