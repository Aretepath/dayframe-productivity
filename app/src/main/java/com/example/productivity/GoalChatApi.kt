package com.example.productivity

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.net.HttpURLConnection

internal const val DEFAULT_GOAL_CHAT_BACKEND_URL = "http://10.0.2.2:8787"

internal data class GoalChatMessage(
    val role: String,
    val content: String
)

internal data class GoalChatDraft(
    val name: String,
    val description: String,
    val priority: String,
    val targetDate: String,
    val category: String,
    val steps: List<String>
) {
    fun toGoal(): Goal {
        val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }
        val parsedDate = try {
            dateFormatter.parse(targetDate)
        } catch (error: ParseException) {
            throw IllegalArgumentException("The AI returned an invalid target date.", error)
        } ?: throw IllegalArgumentException("The AI returned an invalid target date.")
        require(dateFormatter.format(parsedDate) == targetDate) {
            "The AI returned an invalid target date."
        }
        require(category in goalCategories) { "The AI returned an unknown goal category." }
        val parsedPriority = try {
            Priority.valueOf(priority)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("The AI returned an unknown goal priority.", error)
        }
        val targetDateMillis = Calendar.getInstance().apply {
            time = parsedDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return Goal(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            priority = parsedPriority,
            targetDate = targetDateMillis,
            category = category,
            steps = steps.map { GoalStep(title = it) }
        )
    }
}

internal data class GoalChatResponse(
    val reply: String,
    val goalDraft: GoalChatDraft?
)

internal suspend fun sendGoalChatRequest(
    backendUrl: String,
    accessToken: String,
    messages: List<GoalChatMessage>
): GoalChatResponse = withContext(Dispatchers.IO) {
    require(accessToken.isNotBlank()) { "Enter the backend access token in Connection Settings." }
    val endpoint = createChatEndpoint(backendUrl)
    val connection = (endpoint.openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 10_000
        readTimeout = 70_000
        doOutput = true
        setRequestProperty("Authorization", "Bearer $accessToken")
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        setRequestProperty("Accept", "application/json")
    }

    try {
        val requestBody = JSONObject().put("messages", JSONArray().apply {
            messages.takeLast(20).forEach { message ->
                put(JSONObject().put("role", message.role).put("content", message.content))
            }
        }).toString()
        connection.outputStream.use { output ->
            output.write(requestBody.toByteArray(Charsets.UTF_8))
        }

        val statusCode = connection.responseCode
        val responseBody = (if (statusCode in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream
        })?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val responseJson = try {
            JSONObject(responseBody)
        } catch (error: JSONException) {
            if (statusCode !in 200..299) {
                throw IOException("The AI backend returned HTTP $statusCode.")
            }
            throw IOException("The AI backend returned an invalid response.", error)
        }

        if (statusCode !in 200..299) {
            throw IOException(responseJson.optString("error").ifBlank {
                "The AI backend returned HTTP $statusCode."
            })
        }
        responseJson.toGoalChatResponse()
    } finally {
        connection.disconnect()
    }
}

private fun createChatEndpoint(backendUrl: String): URL {
    val baseUri = try {
        URI(backendUrl.trim())
    } catch (error: URISyntaxException) {
        throw IllegalArgumentException("Enter a valid backend URL.", error)
    }
    require(baseUri.scheme == "https" || baseUri.scheme == "http") {
        "The backend URL must start with http:// or https://."
    }
    require(baseUri.host != null && baseUri.userInfo == null && baseUri.query == null && baseUri.fragment == null) {
        "Enter a backend URL without credentials, query parameters, or fragments."
    }
    return URI(
        baseUri.scheme,
        null,
        baseUri.host,
        baseUri.port,
        "${baseUri.path.trimEnd('/')}/api/chat",
        null,
        null
    ).toURL()
}

private fun JSONObject.toGoalChatResponse(): GoalChatResponse {
    val reply = optString("reply").trim()
    if (reply.isEmpty()) throw IOException("The AI backend returned an empty reply.")
    val draftJson = opt("goalDraft")
    val draft = if (draftJson == null || draftJson == JSONObject.NULL) {
        null
    } else {
        if (draftJson !is JSONObject) throw IOException("The AI backend returned an invalid goal draft.")
        val stepsJson = draftJson.optJSONArray("steps")
            ?: throw IOException("The AI backend returned an invalid goal draft.")
        GoalChatDraft(
            name = draftJson.optString("name"),
            description = draftJson.optString("description"),
            priority = draftJson.optString("priority"),
            targetDate = draftJson.optString("targetDate"),
            category = draftJson.optString("category"),
            steps = (0 until stepsJson.length()).map { index ->
                stepsJson.optString(index)
            }
        ).also { parsedDraft ->
            if (
                parsedDraft.name.isBlank() ||
                parsedDraft.name.length > 120 ||
                parsedDraft.description.length > 1000 ||
                parsedDraft.steps.size > 20 ||
                parsedDraft.steps.any { it.isBlank() || it.length > 200 }
            ) {
                throw IOException("The AI backend returned an invalid goal draft.")
            }
        }
    }
    return GoalChatResponse(reply, draft)
}
