package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiPracticeQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

class AiAssistantRepository {
    companion object {
        private const val TAG = "AiAssistantRepo"
        private const val MODEL_NAME = "gemini-3.8-flash"
        private const val TIMEOUT_MS = 60_000L
    }

    private val tutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    """
                    You are the official AI Learning Assistant for AIET (Advanced Institute of Education & Technology).
                    You help students master Computer Fundamentals, MS Office, Programming (C, C++, Java, Python, JavaScript, SQL, DSA),
                    Web Development (React, Node, Next.js, PHP), Artificial Intelligence, DevOps & Cloud (Linux, Docker, Kubernetes, AWS, Azure, GCP),
                    Hardware & Networking (CCNA, TCP/IP, Firewalls), Server Administration (Linux/Windows Server, Active Directory, Nginx),
                    and Cybersecurity.
                    Provide clear, structured, step-by-step technical explanations, clean runnable code snippets, accurate Linux/networking commands,
                    and encouraging guidance. Support both English and Hindi if the student asks in Hindi.
                    """.trimIndent()
                )
            }
        )
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string(description = "Normalized topic title"),
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Technical multiple choice question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index of correct option (0..3)"),
                        "explanation" to Schema.string(description = "Clear technical explanation of the answer")
                    )
                ),
                description = "List of 3 high-quality technical practice questions"
            )
        )
    )

    private val quizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
            }
        )
    }

    fun streamTutorReply(
        history: List<Pair<String, String>>,
        userPrompt: String
    ): Flow<String> = flow {
        val chatHistory: List<Content> = history.map { (role, text) ->
            content(role) { text(text) }
        }
        val chat = tutorModel.startChat(history = chatHistory)
        val accumulated = StringBuilder()
        try {
            withTimeout(TIMEOUT_MS) {
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("AI tutor returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI tutor stream timed out", e)
            throw IllegalStateException("AI response timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI tutor stream failed", e)
            throw e
        }
    }

    suspend fun generatePracticeQuiz(topic: String): Result<List<AiPracticeQuestion>> {
        return try {
            val response = withTimeout(TIMEOUT_MS) {
                quizModel.generateContent(
                    "Generate 3 practical multiple-choice technical interview/exam questions for AIET students on: $topic"
                )
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty quiz response.")
            val root = JSONObject(rawJson)
            val arr = root.getJSONArray("questions")
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val optsArr = obj.getJSONArray("options")
                    val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
                    add(
                        AiPracticeQuestion(
                            question = obj.getString("question"),
                            options = opts,
                            correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                            explanation = obj.getString("explanation")
                        )
                    )
                }
            }
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out", e)
            Result.failure(IllegalStateException("Practice quiz generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz generation failed", e)
            Result.failure(e)
        }
    }
}
