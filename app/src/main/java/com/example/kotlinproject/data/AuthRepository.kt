package com.example.kotlinproject.data

import android.app.Application
import com.example.kotlinproject.data.local.AppDatabase
import com.example.kotlinproject.data.local.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepository(application: Application) {

    private val app = application
    private val userDao = AppDatabase.getInstance(app).userDao()
    private val sessionManager = SessionManager(app)

    suspend fun register(username: String, email: String, password: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            val existing = userDao.getUserByEmail(email)
            if (existing != null) {
                return@withContext Result.failure(IllegalStateException("Email already registered"))
            }

            // Note: for demo purposes we store the password as plain text.
            // In a real app, always store a secure hash instead.
            val user = UserEntity(
                email = email,
                username = username,
                passwordHash = password,
                createdAt = System.currentTimeMillis()
            )
            val id = userDao.insertUser(user)
            sessionManager.saveUserId(id)
            Result.success(Unit)
        }
    }

    suspend fun login(email: String, password: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            val user = userDao.getUserByEmail(email)
                ?: return@withContext Result.failure(IllegalArgumentException("User not found"))

            if (user.passwordHash != password) {
                return@withContext Result.failure(IllegalArgumentException("Incorrect password"))
            }

            sessionManager.saveUserId(user.id)
            Result.success(Unit)
        }
    }

    suspend fun logout() {
        withContext(Dispatchers.IO) {
            sessionManager.clear()
        }
    }

    fun getCurrentUserId(): Long? = sessionManager.getUserId()
}

