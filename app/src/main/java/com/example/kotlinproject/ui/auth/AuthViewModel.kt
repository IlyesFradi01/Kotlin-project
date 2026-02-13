package com.example.kotlinproject.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.kotlinproject.data.AuthRepository
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository(application)

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _authSuccess = MutableLiveData<Boolean>()
    val authSuccess: LiveData<Boolean> = _authSuccess

    fun register(username: String, email: String, password: String) {
        if (username.isBlank() || email.isBlank() || password.length < 4) {
            _errorMessage.value = "Please enter valid username, email, and password (min 4 characters)."
            return
        }
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            val result = authRepository.register(username, email, password)
            _isLoading.value = false
            result.onSuccess {
                _authSuccess.value = true
            }.onFailure {
                _errorMessage.value = it.message
            }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _errorMessage.value = "Please enter email and password."
            return
        }
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            val result = authRepository.login(email, password)
            _isLoading.value = false
            result.onSuccess {
                _authSuccess.value = true
            }.onFailure {
                _errorMessage.value = it.message
            }
        }
    }
}

