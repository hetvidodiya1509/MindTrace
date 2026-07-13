package com.mindtrace.app.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.mindtrace.app.data.HabitRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProfileViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val habitRepo = HabitRepository()

    // User info
    private val _userName = MutableLiveData<String>()
    val userName: LiveData<String> = _userName

    private val _userEmail = MutableLiveData<String>()
    val userEmail: LiveData<String> = _userEmail

    // Stats pulled from Firestore
    private val _dayStreak = MutableLiveData(0)
    val dayStreak: LiveData<Int> = _dayStreak

    private val _addictionScore = MutableLiveData(0)
    val addictionScore: LiveData<Int> = _addictionScore

    private val _habitCount = MutableLiveData(0)
    val habitCount: LiveData<Int> = _habitCount

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMsg = MutableLiveData<String?>(null)
    val errorMsg: LiveData<String?> = _errorMsg

    private val _updateSuccess = MutableLiveData(false)
    val updateSuccess: LiveData<Boolean> = _updateSuccess

    init {
        loadProfile()
    }

    fun loadProfile() {
        val user = auth.currentUser ?: return
        _userName.value = user.displayName ?: "User"
        _userEmail.value = user.email ?: ""

        // Load habit stats from Firestore in real-time
        viewModelScope.launch(Dispatchers.IO) {
            try {
                habitRepo.observeHabits().collect { habits ->
                    _dayStreak.postValue(habitRepo.getOverallCurrentStreak(habits))
                    _habitCount.postValue(habits.count { it.status == "Active" })
                }
            } catch (e: Exception) {
                _errorMsg.postValue(e.message)
            }
        }
    }

    fun updateAddictionScore(score: Int) {
        _addictionScore.postValue(score)
    }

    fun updateDisplayName(newName: String) {
        if (newName.isBlank()) {
            _errorMsg.value = "Name cannot be empty"
            return
        }
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val user = auth.currentUser ?: return@launch
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(newName.trim())
                    .build()
                user.updateProfile(profileUpdate).await()
                _userName.postValue(newName.trim())
                _updateSuccess.postValue(true)
            } catch (e: Exception) {
                _errorMsg.postValue(e.message)
            } finally {
                _isLoading.postValue(false)
            }
        }
    }

    fun signOut() {
        auth.signOut()
    }

    fun clearError() { _errorMsg.value = null }
    fun clearUpdateSuccess() { _updateSuccess.value = false }
}
