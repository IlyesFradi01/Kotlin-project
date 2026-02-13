package com.example.kotlinproject.ui.feed

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import com.example.kotlinproject.data.PostRepository
import com.example.kotlinproject.data.local.PostEntity

class FeedViewModel(application: Application) : AndroidViewModel(application) {

    private val postRepository = PostRepository(application)

    val posts: LiveData<List<PostEntity>> = postRepository.observePosts().asLiveData()
}

