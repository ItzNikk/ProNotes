package com.pronotes.app.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
enum class TrackerCategory(val label: String, val defaultAccentArgb: Long) {
    STUDY("Study", 0xFF3B82F6),
    READING("Reading", 0xFFF59E0B),
    PROJECT("Project", 0xFF10B981),
    EXAM("Exam Prep", 0xFFEC4899),
    HABIT("Daily Habit", 0xFF8B5CF6),
}

@Immutable
@Serializable
data class TrackerGoal(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: TrackerCategory = TrackerCategory.STUDY,
    val current: Int = 0,
    val target: Int = 10,
    val unit: String = "pages",
    val accentArgb: Long = category.defaultAccentArgb,
    val updatedAt: Long = System.currentTimeMillis(),
    val linkedPdfId: String? = null,
    val note: String = "",
) {
    val safeTarget: Int get() = target.coerceAtLeast(1)
    val safeCurrent: Int get() = current.coerceIn(0, safeTarget)
    val fraction: Float get() = (safeCurrent.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val percent: Int get() = (fraction * 100f).toInt().coerceIn(0, 100)
    val isCompleted: Boolean get() = safeCurrent >= safeTarget
}

/**
 * Pure, unit-testable state engine for in-app Progress Tracker goals.
 */
object ProgressTrackerEngine {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun decode(raw: String): List<TrackerGoal> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(TrackerGoal.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun encode(goals: List<TrackerGoal>): String =
        json.encodeToString(ListSerializer(TrackerGoal.serializer()), goals)

    fun starterGoals(nowMs: Long = System.currentTimeMillis()): List<TrackerGoal> = listOf(
        TrackerGoal(
            id = "starter-study-chapters",
            title = "Weekly Study Chapters",
            category = TrackerCategory.STUDY,
            current = 3,
            target = 10,
            unit = "chapters",
            accentArgb = 0xFF3B82F6,
            updatedAt = nowMs,
        ),
        TrackerGoal(
            id = "starter-pdf-reading",
            title = "PDF Reading Target",
            category = TrackerCategory.READING,
            current = 24,
            target = 100,
            unit = "pages",
            accentArgb = 0xFFF59E0B,
            updatedAt = nowMs,
        ),
    )

    fun addGoal(
        goals: List<TrackerGoal>,
        title: String,
        category: TrackerCategory,
        target: Int,
        unit: String,
        current: Int = 0,
        accentArgb: Long = category.defaultAccentArgb,
        linkedPdfId: String? = null,
        note: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): List<TrackerGoal> {
        val cleanTitle = title.trim().ifBlank { "New Goal" }.take(60)
        val cleanTarget = target.coerceIn(1, 100_000)
        val cleanCurrent = current.coerceIn(0, cleanTarget)
        val cleanUnit = unit.trim().ifBlank { "steps" }.take(20)
        val goal = TrackerGoal(
            title = cleanTitle,
            category = category,
            current = cleanCurrent,
            target = cleanTarget,
            unit = cleanUnit,
            accentArgb = accentArgb,
            updatedAt = nowMs,
            linkedPdfId = linkedPdfId?.takeIf { it.isNotBlank() },
            note = note.trim().take(120),
        )
        return listOf(goal) + goals
    }

    fun stepProgress(
        goals: List<TrackerGoal>,
        id: String,
        delta: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): List<TrackerGoal> = goals.map { g ->
        if (g.id != id) g
        else g.copy(
            current = (g.current + delta).coerceIn(0, g.safeTarget),
            updatedAt = nowMs,
        )
    }

    fun setProgress(
        goals: List<TrackerGoal>,
        id: String,
        newCurrent: Int,
        nowMs: Long = System.currentTimeMillis(),
    ): List<TrackerGoal> = goals.map { g ->
        if (g.id != id) g
        else g.copy(
            current = newCurrent.coerceIn(0, g.safeTarget),
            updatedAt = nowMs,
        )
    }

    fun toggleComplete(
        goals: List<TrackerGoal>,
        id: String,
        nowMs: Long = System.currentTimeMillis(),
    ): List<TrackerGoal> = goals.map { g ->
        if (g.id != id) g
        else g.copy(
            current = if (g.isCompleted) 0 else g.safeTarget,
            updatedAt = nowMs,
        )
    }

    fun updateGoal(
        goals: List<TrackerGoal>,
        id: String,
        title: String,
        category: TrackerCategory,
        current: Int,
        target: Int,
        unit: String,
        accentArgb: Long,
        note: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): List<TrackerGoal> {
        val cleanTarget = target.coerceIn(1, 100_000)
        return goals.map { g ->
            if (g.id != id) g
            else g.copy(
                title = title.trim().ifBlank { g.title }.take(60),
                category = category,
                current = current.coerceIn(0, cleanTarget),
                target = cleanTarget,
                unit = unit.trim().ifBlank { g.unit }.take(20),
                accentArgb = accentArgb,
                note = note.trim().take(120),
                updatedAt = nowMs,
            )
        }
    }

    fun removeGoal(goals: List<TrackerGoal>, id: String): List<TrackerGoal> =
        goals.filterNot { it.id == id }

    fun overallCompletion(goals: List<TrackerGoal>): Float {
        if (goals.isEmpty()) return 0f
        return (goals.sumOf { it.fraction.toDouble() } / goals.size.toDouble()).toFloat().coerceIn(0f, 1f)
    }
}

/**
 * Persistent SharedPreferences store for optional in-app Progress Tracker goals.
 */
class ProgressTrackerStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("progress_trackers", Context.MODE_PRIVATE)
    private val _goals = MutableStateFlow(loadInitial())
    val goals: StateFlow<List<TrackerGoal>> = _goals

    private fun loadInitial(): List<TrackerGoal> {
        val raw = prefs.getString("goals_json", "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return ProgressTrackerEngine.decode(raw)
    }

    private fun persist(next: List<TrackerGoal>) {
        _goals.value = next
        prefs.edit()
            .putBoolean("initialized_v1", true)
            .putString("goals_json", ProgressTrackerEngine.encode(next))
            .apply()
    }

    fun addGoal(
        title: String,
        category: TrackerCategory,
        target: Int,
        unit: String,
        current: Int = 0,
        accentArgb: Long = category.defaultAccentArgb,
        linkedPdfId: String? = null,
        note: String = "",
    ) {
        persist(
            ProgressTrackerEngine.addGoal(
                goals = _goals.value,
                title = title,
                category = category,
                target = target,
                unit = unit,
                current = current,
                accentArgb = accentArgb,
                linkedPdfId = linkedPdfId,
                note = note,
            ),
        )
    }

    fun stepProgress(id: String, delta: Int): Boolean {
        val before = _goals.value.firstOrNull { it.id == id }
        val next = ProgressTrackerEngine.stepProgress(_goals.value, id, delta)
        persist(next)
        val after = next.firstOrNull { it.id == id }
        return before != null && !before.isCompleted && after?.isCompleted == true
    }

    fun setProgress(id: String, newCurrent: Int): Boolean {
        val before = _goals.value.firstOrNull { it.id == id }
        val next = ProgressTrackerEngine.setProgress(_goals.value, id, newCurrent)
        persist(next)
        val after = next.firstOrNull { it.id == id }
        return before != null && !before.isCompleted && after?.isCompleted == true
    }

    fun toggleComplete(id: String): Boolean {
        val before = _goals.value.firstOrNull { it.id == id }
        val next = ProgressTrackerEngine.toggleComplete(_goals.value, id)
        persist(next)
        val after = next.firstOrNull { it.id == id }
        return before != null && !before.isCompleted && after?.isCompleted == true
    }

    fun updateGoal(
        id: String,
        title: String,
        category: TrackerCategory,
        current: Int,
        target: Int,
        unit: String,
        accentArgb: Long,
        note: String = "",
    ) {
        persist(
            ProgressTrackerEngine.updateGoal(
                goals = _goals.value,
                id = id,
                title = title,
                category = category,
                current = current,
                target = target,
                unit = unit,
                accentArgb = accentArgb,
                note = note,
            ),
        )
    }

    fun deleteGoal(id: String) {
        persist(ProgressTrackerEngine.removeGoal(_goals.value, id))
    }

    companion object {
        @Volatile private var instance: ProgressTrackerStore? = null

        fun get(context: Context): ProgressTrackerStore =
            instance ?: synchronized(this) {
                instance ?: ProgressTrackerStore(context.applicationContext).also { instance = it }
            }
    }
}
