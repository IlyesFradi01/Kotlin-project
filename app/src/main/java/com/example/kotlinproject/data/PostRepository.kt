package com.example.kotlinproject.data

import android.app.Application
import com.example.kotlinproject.data.local.AppDatabase
import com.example.kotlinproject.data.local.PostEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PostRepository(application: Application) {

    private val app = application
    private val db = AppDatabase.getInstance(app)
    private val postDao = db.postDao()
    private val userDao = db.userDao()
    private val sessionManager = SessionManager(app)

    fun observePosts(): Flow<List<PostEntity>> = postDao.observePosts()

    suspend fun createPost(imageUri: String, caption: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            val userId = sessionManager.getUserId()
                ?: return@withContext Result.failure(IllegalStateException("Not logged in"))

            val user = userDao.getUserById(userId)
                ?: return@withContext Result.failure(IllegalStateException("User not found"))

            val post = PostEntity(
                userId = user.id,
                username = user.username,
                imageUri = imageUri,
                caption = caption,
                createdAt = System.currentTimeMillis(),
                authorAvatarUri = user.avatarUri
            )
            postDao.insertPost(post)
            Result.success(Unit)
        }
    }
}

