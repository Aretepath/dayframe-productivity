package com.example.productivity

import android.content.Context
import android.util.AtomicFile
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.UUID

class PlanStore(context: Context) {
    private val planDirectory = File(context.filesDir, "saved_plans")
    private val preferences = context.getSharedPreferences("dayframe_plans", Context.MODE_PRIVATE)

    fun listPlans(): List<SavedPlan> {
        ensureDirectory()
        val files = planDirectory.listFiles()
            ?: throw IOException("Could not read saved plans.")
        val planIds = files.mapNotNull { file ->
            when {
                file.isFile && file.name.endsWith(".json") ->
                    file.name.removeSuffix(".json")
                file.isFile && file.name.endsWith(".json.bak") ->
                    file.name.removeSuffix(".json.bak")
                else -> null
            }
        }.distinct()

        return planIds
            .map { readPlan(planFile(it)) }
            .sortedByDescending { it.modifiedAt }
    }

    fun loadPlan(id: String): SavedPlan = readPlan(planFile(id))

    fun lastSavedPlanId(): String? = preferences.getString(KEY_LAST_SAVED_PLAN_ID, null)

    fun savePlan(name: String, session: PlanSession): SavedPlan {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Plan name cannot be empty." }

        val id = session.id ?: UUID.randomUUID().toString()
        val savedPlan = SavedPlan(
            id = id,
            name = trimmedName,
            goals = session.goals,
            createdAt = session.createdAt,
            modifiedAt = System.currentTimeMillis()
        )
        writePlan(savedPlan)
        preferences.edit().putString(KEY_LAST_SAVED_PLAN_ID, id).apply()
        return savedPlan
    }

    private fun readPlan(file: File): SavedPlan {
        val atomicFile = AtomicFile(file)
        val json = atomicFile.openRead().bufferedReader(Charsets.UTF_8).use {
            JSONObject(it.readText())
        }
        val id = json.getString("id")
        if (file.nameWithoutExtension != id) {
            throw JSONException("Saved plan filename does not match its ID.")
        }
        return SavedPlan(
            id = id,
            name = json.getString("name"),
            goals = GoalJsonCodec.decode(json.getJSONArray("goals")),
            createdAt = json.getLong("createdAt"),
            modifiedAt = json.getLong("modifiedAt")
        )
    }

    private fun writePlan(plan: SavedPlan) {
        val file = planFile(plan.id)
        val json = JSONObject()
            .put("id", plan.id)
            .put("name", plan.name)
            .put("createdAt", plan.createdAt)
            .put("modifiedAt", plan.modifiedAt)
            .put("goals", GoalJsonCodec.encode(plan.goals))
        val atomicFile = AtomicFile(file)
        val output = atomicFile.startWrite()
        try {
            output.write(json.toString().toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(output)
        } catch (error: IOException) {
            atomicFile.failWrite(output)
            throw error
        }
    }

    private fun ensureDirectory() {
        if (!planDirectory.exists() && !planDirectory.mkdirs() && !planDirectory.exists()) {
            throw IOException("Could not create the saved plans folder.")
        }
    }

    private fun planFile(id: String): File {
        try {
            UUID.fromString(id)
        } catch (error: IllegalArgumentException) {
            throw IOException("Invalid saved plan ID.", error)
        }
        ensureDirectory()
        return File(planDirectory, "$id.json")
    }

    private companion object {
        const val KEY_LAST_SAVED_PLAN_ID = "last_saved_plan_id"
    }
}
