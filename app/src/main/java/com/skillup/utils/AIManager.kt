package com.skillup.utils

import android.util.Log
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.BlockThreshold
import com.google.ai.client.generativeai.type.FinishReason
import com.google.ai.client.generativeai.type.GenerateContentResponse
import com.google.ai.client.generativeai.type.HarmCategory
import com.google.ai.client.generativeai.type.SafetySetting
import com.google.ai.client.generativeai.type.generationConfig
import com.skillup.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AIManager {
    private const val TAG = "AIManager"

    /** Try in order — model availability varies by region/API version; empty candidates or 404 skips to next. */
    private val MODEL_NAMES = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
        "gemini-flash-latest",
        "gemini-2.5-pro",
        "gemini-2.0-flash",
    )

    private val safetySettings = listOf(
        SafetySetting(HarmCategory.HARASSMENT, BlockThreshold.NONE),
        SafetySetting(HarmCategory.HATE_SPEECH, BlockThreshold.NONE),
        SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, BlockThreshold.NONE),
        SafetySetting(HarmCategory.DANGEROUS_CONTENT, BlockThreshold.NONE),
    )

    private val config = generationConfig {
        temperature = 0.7f
        topK = 32
        topP = 1f
        maxOutputTokens = 2048
    }

    private fun modelFor(name: String) = GenerativeModel(
        modelName = name,
        apiKey = BuildConfig.GEMINI_API_KEY,
        generationConfig = config,
        safetySettings = safetySettings,
    )

    private fun extractText(response: GenerateContentResponse): String? {
        if (response.candidates.isEmpty()) {
            val feedback = response.promptFeedback
            Log.e(TAG, "No candidates in response (prompt blocked or empty). promptFeedback=$feedback")
            return null
        }
        val first = response.candidates.first()
        if (first.finishReason == FinishReason.SAFETY) {
            Log.e(TAG, "Candidate finished with SAFETY; ratings=${first.safetyRatings}")
            return null
        }
        return try {
            response.text?.trim()?.takeIf { it.isNotEmpty() }
        } catch (e: NoSuchElementException) {
            Log.e(TAG, "response.text threw (no parts): ${e.message}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "response.text failed: ${e.message}")
            null
        }
    }

    suspend fun askAi(prompt: String): String? = withContext(Dispatchers.IO) {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) {
            Log.e(
                TAG,
                "GEMINI_API_KEY is empty. Add GEMINI_API_KEY=your_key to local.properties " +
                    "(https://aistudio.google.com/apikey ). Rebuild after editing."
            )
            return@withContext null
        }
        var lastError: Throwable? = null
        for (name in MODEL_NAMES) {
            try {
                Log.d(TAG, "Trying model: $name")
                val response = modelFor(name).generateContent(prompt)
                val text = extractText(response)
                if (text != null) {
                    Log.d(TAG, "Success with $name")
                    return@withContext text
                }
                Log.w(TAG, "Model $name returned no usable text (finish=${response.candidates.firstOrNull()?.finishReason})")
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Model $name failed: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        Log.e(TAG, "All models failed.", lastError)
        lastError?.printStackTrace()
        null
    }

    suspend fun generateQuiz(courseTitle: String, topic: String): String? = withContext(Dispatchers.IO) {
        val prompt = "Generate 5 multiple choice questions for the topic '$topic' in the course '$courseTitle'. " +
            "Format the response ONLY as a raw JSON array of objects, each having 'question', 'options' (array of 4 strings), and 'correctOptionIndex' (0-3). " +
            "IMPORTANT: Do not include markdown formatting, triple backticks (```), or any other text. Just the JSON array."

        val result = askAi(prompt)

        result?.replace("```json", "")?.replace("```", "")?.trim()
    }

    suspend fun summarizeVideo(videoTitle: String, description: String): String? = withContext(Dispatchers.IO) {
        val prompt =
            "Provide a concise summary and 3 key takeaways for a video titled '$videoTitle' with the following description: $description"
        askAi(prompt)
    }

    suspend fun getRecommendations(userInterests: List<String>, completedCourses: List<String>): String? =
        withContext(Dispatchers.IO) {
            val prompt =
                "Based on the user's interests in ${userInterests.joinToString()} and completed courses ${completedCourses.joinToString()}, " +
                    "suggest 3 advanced topics or related courses they should take next. Keep it short and helpful."
            askAi(prompt)
        }
}
