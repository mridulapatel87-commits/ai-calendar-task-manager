package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Gemini API Moshi Models ---

data class Part(
    val text: String? = null
)

data class Content(
    val parts: List<Part>
)

data class GenerationConfig(
    val temperature: Float? = null,
    val responseMimeType: String? = null
)

data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null,
    val generationConfig: GenerationConfig? = null
)

data class PartResponse(
    val text: String? = null
)

data class ContentResponse(
    val parts: List<PartResponse>? = null
)

data class Candidate(
    val content: ContentResponse? = null
)

data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

// --- Retrofit Service Interface ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

// --- Direct REST Retrofit Client ---

object GeminiRetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}

// --- Extracted Intent Structs for AI Task Scheduling & Checklists ---

data class AIParsedIntent(
    val isActionable: Boolean, // True if the user meant to schedule/add something
    val type: String,          // "task" or "event" or "chat"
    val title: String,         // Extracted title
    val description: String,   // Extracted description / notes
    val priority: Int,         // 0 = Low, 1 = Medium, 2 = High
    val category: String,      // "Work", "Personal", "Health", "Finance", "Design", etc.
    val dateOffsetDays: Int,   // 0 = Today, 1 = Tomorrow, 2 = day after tomorrow, etc.
    val startTime: String,     // For events, e.g. "14:00"
    val endTime: String        // For events, e.g. "15:00"
)

data class AICreatedTodoTask(
    val title: String,
    val description: String = "",
    val priority: Int = 1,
    val category: String = "Personal"
)

data class AIGeneratedTodoList(
    val listTitle: String,
    val tasks: List<AICreatedTodoTask>
)

// --- Gemini Executive Service ---

class GeminiService {

    private val apiKey = BuildConfig.GEMINI_API_KEY

    companion object {
        private const val TAG = "GeminiService"
    }

    /**
     * Call the Gemini API for standard conversational replies
     */
    suspend fun askGemini(prompt: String, systemInstruction: String? = null, history: List<Content> = emptyList()): String = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Error: Gemini API Key is missing. Please enter your valid GEMINI_API_KEY in the Secrets / Environment variable settings to use the free AI Assistant!"
        }

        val chatContents = mutableListOf<Content>()
        // Append historic turns if any
        chatContents.addAll(history)
        // Append final user prompt
        chatContents.add(Content(parts = listOf(Part(text = prompt))))

        val systemInst = systemInstruction?.let {
            Content(parts = listOf(Part(text = it)))
        }

        val request = GenerateContentRequest(
            contents = chatContents,
            systemInstruction = systemInst,
            generationConfig = GenerationConfig(temperature = 0.7f)
        )

        try {
            val response = GeminiRetrofitClient.apiService.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "I couldn't fetch a response. Please try again."
        } catch (e: Exception) {
            Log.e(TAG, "Gemini call failed", e)
            "Error contacting Gemini Assistant: ${e.localizedMessage ?: "Unknown network exception"}"
        }
    }

    /**
     * Intercept a task creation or schedule voice command, parse it into a structured JSON
     */
    suspend fun parseVoiceIntent(command: String): AIParsedIntent? = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext null

        val sysPrompt = """
            You are a helpful calendar and task parsing co-pilot.
            Your task is to analyze the user's natural language command (which may come from voice transcription) and determine if they want to create a Task (an item to complete) or an Event (a scheduled calendar entry with start and end times).
            
            Return a JSON object matching this schema. Do not output markdown, preambles, or brackets other than the json.
            Schema fields:
            - isActionable: boolean (true if user represents a clear scheduling intent, false if it's just conversation)
            - type: string ("task" if it is a checklist item/quest, "event" if it is a calendar meeting/schedule, "chat" if unclassifiable)
            - title: string (the core summary or title of the task/event, capitalized elegantly)
            - description: string (the detail, notes, or empty)
            - priority: integer (0 = Low, 1 = Medium, 2 = High priority based on urgency keywords)
            - category: string (Always categorize as one of: "Work", "Personal", "Health", "Finance", "Design")
            - dateOffsetDays: integer (Based on timeline words. 0 = today, 1 = tomorrow, 2 = two days from now, etc. If no date is given, default to 0 for today)
            - startTime: string (Format "HH:MM", e.g. "14:30". Extract start hours for events. Default to "09:00" if event but not specified)
            - endTime: string (Format "HH:MM", e.g. "15:30". Extract end hours for events. Default to "10:00" if event but not specified)
            
            Example transcript: "schedule design review with team tomorrow from 2 til 3:30 pm"
            Output: {"isActionable": true, "type": "event", "title": "Design Review with Team", "description": "Global design alignment session", "priority": 1, "category": "Work", "dateOffsetDays": 1, "startTime": "14:00", "endTime": "15:30"}
            
            Example transcript: "remind me to buy groceries today, high priority"
            Output: {"isActionable": true, "type": "task", "title": "Buy Groceries", "description": "", "priority": 2, "category": "Personal", "dateOffsetDays": 0, "startTime": "", "endTime": ""}
            
            Ensure you output purely the raw JSON block without markdown enclosing.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = command)))),
            systemInstruction = Content(parts = listOf(Part(text = sysPrompt))),
            generationConfig = GenerationConfig(temperature = 0.1f, responseMimeType = "application/json")
        )

        try {
            val response = GeminiRetrofitClient.apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!jsonText.isNullOrEmpty()) {
                val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                val adapter = moshi.adapter(AIParsedIntent::class.java)
                adapter.fromJson(jsonText)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Intent parsing failed", e)
            null
        }
    }

    /**
     * Ask the AI to auto-generate a structured checklist of to-do items based on a theme (e.g. "Plan software launch")
     */
    suspend fun generateTodoList(goal: String): AIGeneratedTodoList? = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext null

        val sysPrompt = """
            You are a master productivity coach.
            Your task is to take a user's high-level goal and automatically break it down into a list of 4 to 6 actionable sub-tasks (to-do items) that can be inserted into their database.
            
            Output a JSON block matching this structure:
            {
              "listTitle": "Elegant title of the list",
              "tasks": [
                {
                  "title": "Sub-task title",
                  "description": "Short explanation",
                  "priority": 1, // integer priority (0=Low, 1=Medium, 2=High)
                  "category": "Work" // "Work", "Personal", "Health", "Finance", "Design" etc
                }
              ]
            }
            
            Keep the sub-tasks clear, action-oriented, and highly pragmatic.
            Do not enclose in markdown. Return just the JSON block.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = goal)))),
            systemInstruction = Content(parts = listOf(Part(text = sysPrompt))),
            generationConfig = GenerationConfig(temperature = 0.5f, responseMimeType = "application/json")
        )

        try {
            val response = GeminiRetrofitClient.apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!jsonText.isNullOrEmpty()) {
                val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                val adapter = moshi.adapter(AIGeneratedTodoList::class.java)
                adapter.fromJson(jsonText)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Checklist generation failed", e)
            null
        }
    }
}
