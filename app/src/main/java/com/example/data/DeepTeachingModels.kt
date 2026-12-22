package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class LessonPoint(
    val index: Int,
    val heading: String,
    val bulletPoints: List<String>,
    val keynote: String,
    val notebookInstruction: String,
    val doubtPrompt: String
)

data class StructuredLessonPlan(
    val topicTitle: String,
    val subject: String,
    val language: SpeakLanguage,
    val overview: String,
    val points: List<LessonPoint>
)

data class DailyTestAnswerRecord(
    val question: String,
    val selectedOption: String,
    val correctOption: String,
    val isCorrect: Boolean
) {
    companion object {
        fun toJson(items: List<DailyTestAnswerRecord>): String {
            val arr = JSONArray()
            items.forEach { rec ->
                arr.put(
                    JSONObject()
                        .put("q", rec.question)
                        .put("sel", rec.selectedOption)
                        .put("cor", rec.correctOption)
                        .put("ok", rec.isCorrect)
                )
            }
            return arr.toString()
        }

        fun fromJson(raw: String): List<DailyTestAnswerRecord> {
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { idx ->
                    val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                    DailyTestAnswerRecord(
                        question = obj.optString("q"),
                        selectedOption = obj.optString("sel"),
                        correctOption = obj.optString("cor"),
                        isCorrect = obj.optBoolean("ok", false)
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

enum class ProgressPeriod(val labelMr: String, val daysWindow: Int) {
    MONTHLY("मासिक", 30),
    QUARTERLY("तिमाही", 90),
    YEARLY("वार्षिक", 365)
}
