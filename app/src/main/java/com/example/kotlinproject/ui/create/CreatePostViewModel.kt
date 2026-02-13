package com.example.kotlinproject.ui.create

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.kotlinproject.data.PostRepository
import kotlinx.coroutines.launch

class CreatePostViewModel(application: Application) : AndroidViewModel(application) {

    private val postRepository = PostRepository(application)

    private val _selectedImageUri = MutableLiveData<Uri?>()
    val selectedImageUri: LiveData<Uri?> = _selectedImageUri

    private val _isPosting = MutableLiveData(false)
    val isPosting: LiveData<Boolean> = _isPosting

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _postSuccess = MutableLiveData<Boolean>()
    val postSuccess: LiveData<Boolean> = _postSuccess

    fun setImageUri(uri: Uri?) {
        _selectedImageUri.value = uri
    }

    fun createPost(caption: String) {
        val uri = _selectedImageUri.value
        if (uri == null) {
            _errorMessage.value = "Please select an image."
            return
        }
        if (caption.isBlank()) {
            _errorMessage.value = "Please enter a caption."
            return
        }
        _isPosting.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            val result = postRepository.createPost(uri.toString(), caption)
            _isPosting.value = false
            result.onSuccess {
                _postSuccess.value = true
            }.onFailure {
                _errorMessage.value = it.message
            }
        }
    }
}

