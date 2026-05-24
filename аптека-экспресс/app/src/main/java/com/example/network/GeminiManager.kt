package com.example.network

import android.util.Log
import com.example.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiManager {

    private const val TAG = "GeminiManager"
    private const val MODEL_NAME = "gemini-3.5-flash"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return key.isNotEmpty() && !key.startsWith("MY_") && key != "placeholder"
    }

    suspend fun parsePrescription(text: String): PrescriptionResult = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            Log.d(TAG, "API Key is not configured. Using high-fidelity mock parser.")
            return@withContext mockParse(text)
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent?key=${BuildConfig.GEMINI_API_KEY}"
        
        val prompt = """
            Ты — ИИ-ассистент в аптечной системе "Аптека Экспресс".
            Распознай текст рецепта, написанного врачом, и извлеки структурированную информацию.
            Текст рецепта:
            "$text"
            
            Верни строго JSON объект следующей структуры:
            {
              "patientName": "ФИО пациента (если нет, укажи 'Иванов Иван Иванович')",
              "medication": "Название препарата (если нет, оставь пустым)",
              "activeIngredient": "Действующее вещество (обязательно на русском языке уставной первой заглавной буквой, например: 'Ибупрофен', 'Парацетамол', 'Амоксициллин', 'Бисопролол', 'Цетиризин')",
              "dosage": "Дозировка (например, '400 мг' или '10 мг')",
              "frequency": "Частота приема (например, '3 раза в день' или '1 раз на ночь')",
              "durationText": "Длительность курса лечения (например, '7 дней' или '14 дней')",
              "doctorName": "ФИО врача (если нет, укажи 'Врач-терапевт Соболев А.В.')"
            }
            Верни ТОЛЬКО валидную JSON-строку. Не оборачивай в ```json ... ``` и не добавляй никакой сопроводительный текст. Только фигурные скобки и поля.
        """.trimIndent()

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().apply {
                    put("text", prompt)
                }))
            }))
        }

        val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "API Request failed with code ${response.code}")
                    return@withContext mockParse(text)
                }

                val bodyStr = response.body?.string() ?: ""
                Log.d(TAG, "Response: $bodyStr")
                val responseObj = JSONObject(bodyStr)
                val candidates = responseObj.getJSONArray("candidates")
                val firstCandidate = candidates.getJSONObject(0)
                val content = firstCandidate.getJSONObject("content")
                val parts = content.getJSONArray("parts")
                val rawText = parts.getJSONObject(0).getString("text").trim()

                // Clean JSON markdown
                var cleanedJson = rawText
                if (cleanedJson.startsWith("```json")) {
                    cleanedJson = cleanedJson.substringAfter("```json")
                }
                if (cleanedJson.substringBefore("{").isNotEmpty()) {
                    cleanedJson = "{" + cleanedJson.substringAfter("{")
                }
                if (cleanedJson.contains("```")) {
                    cleanedJson = cleanedJson.substringBeforeLast("```")
                }
                cleanedJson = cleanedJson.trim()

                try {
                    val parsed = JSONObject(cleanedJson)
                    PrescriptionResult(
                        patientName = parsed.optString("patientName", "Иванов Иван Иванович"),
                        medication = parsed.optString("medication", ""),
                        activeIngredient = parsed.optString("activeIngredient", ""),
                        dosage = parsed.optString("dosage", ""),
                        frequency = parsed.optString("frequency", ""),
                        durationText = parsed.optString("durationText", ""),
                        doctorName = parsed.optString("doctorName", "Врач-терапевт Соболев А.В."),
                        isMock = false
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse cleaned JSON: $cleanedJson", e)
                    mockParse(text)
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Network exception calling Gemini API", e)
            mockParse(text)
        }
    }

    private fun mockParse(text: String): PrescriptionResult {
        val lower = text.lowercase()
        return when {
            lower.contains("ибупрофен") || lower.contains("нурофен") -> PrescriptionResult(
                patientName = "Иванов Максим Сергеевич",
                medication = "Ибупрофен 400 мг",
                activeIngredient = "Ибупрофен",
                dosage = "400 мг",
                frequency = "2-3 раза в день после еды",
                durationText = "5 дней",
                doctorName = "Терапевт Карпова О.Н.",
                isMock = true
            )
            lower.contains("амоксиклав") || lower.contains("амоксициллин") -> PrescriptionResult(
                patientName = "Смирнова Елена Викторовна",
                medication = "Амоксиклав таблетки 875+125 мг",
                activeIngredient = "Амоксициллин",
                dosage = "875/125 мг",
                frequency = "2 раза в день во время еды",
                durationText = "7 дней",
                doctorName = "Оториноларинголог Петров К.Р.",
                isMock = true
            )
            lower.contains("сумамед") || lower.contains("азитромицин") -> PrescriptionResult(
                patientName = "Козлов Дмитрий Олегович",
                medication = "Сумамед капсулы 500 мг",
                activeIngredient = "Азитромицин",
                dosage = "500 мг",
                frequency = "1 раз в сутки за 1 час до еды",
                durationText = "3 дня",
                doctorName = "Инфекционист Громова Т.И.",
                isMock = true
            )
            lower.contains("конкор") || lower.contains("бисопролол") -> PrescriptionResult(
                patientName = "Васильева Анна Петровна",
                medication = "Конкор Таблетки 5 мг",
                activeIngredient = "Бисопролол",
                dosage = "5 мг",
                frequency = "1 раз в сутки утром натощак",
                durationText = "Длительно",
                doctorName = "Кардиолог Морозов С.А.",
                isMock = true
            )
            lower.contains("зодак") || lower.contains("цетиризин") || lower.contains("аллергия") || lower.contains("супрастин") -> PrescriptionResult(
                patientName = "Павлов Артем Игоревич",
                medication = "Зодак Express 10 мг",
                activeIngredient = "Цетиризин",
                dosage = "10 мг",
                frequency = "1 раз в день вечером",
                durationText = "10 дней",
                doctorName = "Аллерголог Орлова В.С.",
                isMock = true
            )
            else -> PrescriptionResult(
                patientName = "Иванов Иван Иванович",
                medication = "Ибупрофен 400 мг",
                activeIngredient = "Ибупрофен",
                dosage = "400 мг",
                frequency = "2 раза в день",
                durationText = "5 дней",
                doctorName = "Врач-терапевт Соболев А.В.",
                isMock = true
            )
        }
    }
}

data class PrescriptionResult(
    val patientName: String,
    val medication: String,
    val activeIngredient: String,
    val dosage: String,
    val frequency: String,
    val durationText: String,
    val doctorName: String,
    val isMock: Boolean
)
