package com.mindtrace.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

class HabitRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private fun userId(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("User not logged in")

    private fun habitsCollection() =
        db.collection("users").document(userId()).collection("habits")

    fun getTodayString(): String = dateFormat.format(Date())

    fun getYesterdayString(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return dateFormat.format(cal.time)
    }

    // ── Real-time habit list ─────────────────────────────────────────────────

    fun observeHabits(): Flow<List<Habit>> = callbackFlow {
        val reg: ListenerRegistration = habitsCollection()
            .orderBy("createdAt")
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val habits = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Habit::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(habits)
            }
        awaitClose { reg.remove() }
    }

    // ── Add habit ────────────────────────────────────────────────────────────

    suspend fun addHabit(habit: Habit): String {
        val ref = habitsCollection().document()
        ref.set(habit.copy(id = ref.id)).await()
        return ref.id
    }

    // ── Update habit ─────────────────────────────────────────────────────────

    suspend fun updateHabit(habit: Habit) {
        habitsCollection().document(habit.id).set(habit).await()
    }

    // ── Delete habit ─────────────────────────────────────────────────────────

    suspend fun deleteHabit(habitId: String) {
        habitsCollection().document(habitId).delete().await()
    }

    // ── Mark habit as done for today ─────────────────────────────────────────

    suspend fun markHabitDone(habit: Habit): Habit {
        val today = getTodayString()

        // Guard: already done today
        if (habit.lastCompletedDate == today) return habit

        val yesterday = getYesterdayString()
        val newCompletedDays = habit.completedDays + 1

        // Streak logic
        val newCurrentStreak = if (
            habit.lastCompletedDate == yesterday || habit.lastCompletedDate.isEmpty()
        ) habit.currentStreak + 1
        else 1  // missed a day → reset

        val newLongestStreak = maxOf(habit.longestStreak, newCurrentStreak)

        // Status: mark Completed when target reached
        val newStatus = if (newCompletedDays >= habit.targetDays) "Completed" else "Active"

        val newDates = habit.completedDates + today

        val updated = habit.copy(
            completedDays = newCompletedDays,
            currentStreak = newCurrentStreak,
            longestStreak = newLongestStreak,
            lastCompletedDate = today,
            status = newStatus,
            completedDates = newDates
        )
        habitsCollection().document(habit.id).set(updated).await()
        return updated
    }

    // ── Get overall streak (across all habits, for the streak card) ──────────

    fun getOverallCurrentStreak(habits: List<Habit>): Int =
        habits.filter { it.status == "Active" }
            .maxOfOrNull { it.currentStreak } ?: 0

    fun getOverallLongestStreak(habits: List<Habit>): Int =
        habits.maxOfOrNull { it.longestStreak } ?: 0

    // ── Weekly completion map for a habit ────────────────────────────────────
    // Returns a map: "yyyy-MM-dd" -> true (completed on that date)

    fun getWeekDates(): List<String> {
        val today = Calendar.getInstance()
        val dow = today.get(Calendar.DAY_OF_WEEK)
        val mondayOffset = when (dow) {
            Calendar.SUNDAY    -> -6
            Calendar.MONDAY    -> 0
            Calendar.TUESDAY   -> -1
            Calendar.WEDNESDAY -> -2
            Calendar.THURSDAY  -> -3
            Calendar.FRIDAY    -> -4
            Calendar.SATURDAY  -> -5
            else -> 0
        }
        return (0..6).map { i ->
            val cal = today.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, mondayOffset + i)
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
        }
    }
}
