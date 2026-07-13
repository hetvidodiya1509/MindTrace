package com.mindtrace.app.ui.habits

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindtrace.app.data.Habit
import com.mindtrace.app.data.HabitRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class HabitsViewModel : ViewModel() {

    private val repo = HabitRepository()

    private val _habits = MutableLiveData<List<Habit>>(emptyList())
    val habits: LiveData<List<Habit>> = _habits

    private val _overallStreak = MutableLiveData(0)
    val overallStreak: LiveData<Int> = _overallStreak

    private val _longestStreak = MutableLiveData(0)
    val longestStreak: LiveData<Int> = _longestStreak

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMsg = MutableLiveData<String?>(null)
    val errorMsg: LiveData<String?> = _errorMsg

    val weekDates: List<String> = repo.getWeekDates()
    val today: String = repo.getTodayString()

    init {
        observeHabits()
    }

    private fun observeHabits() {
        viewModelScope.launch {
            repo.observeHabits()
                .catch { e -> _errorMsg.postValue(e.message) }
                .collect { list ->
                    _habits.postValue(list)
                    _overallStreak.postValue(repo.getOverallCurrentStreak(list))
                    _longestStreak.postValue(repo.getOverallLongestStreak(list))
                }
        }
    }

    fun markDone(habit: Habit) {
        viewModelScope.launch {
            try {
                repo.markHabitDone(habit)
            } catch (e: Exception) {
                _errorMsg.postValue(e.message)
            }
        }
    }

    fun addHabit(habit: Habit) {
        viewModelScope.launch {
            _isLoading.postValue(true)
            try {
                repo.addHabit(habit)
            } catch (e: Exception) {
                _errorMsg.postValue(e.message)
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            try {
                repo.updateHabit(habit)
            } catch (e: Exception) {
                _errorMsg.postValue(e.message)
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            try {
                repo.deleteHabit(habitId)
            } catch (e: Exception) {
                _errorMsg.postValue(e.message)
            }
        }
    }

    fun isCompletedToday(habit: Habit): Boolean =
        habit.lastCompletedDate == today

    fun getProgress(habit: Habit): Int =
        if (habit.targetDays > 0)
            ((habit.completedDays.toFloat() / habit.targetDays) * 100).toInt().coerceIn(0, 100)
        else 0

    fun clearError() { _errorMsg.value = null }
}
