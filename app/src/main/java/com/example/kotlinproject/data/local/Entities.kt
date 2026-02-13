package com.example.kotlinproject.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val email: String,
    val username: String,
    val passwordHash: String,
    val createdAt: Long,
    val avatarUri: String? = null
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: Long,
    val username: String,
    val imageUri: String,
    val caption: String,
    val createdAt: Long,
    val authorAvatarUri: String? = null
)

@Entity(tableName = "likes")
data class LikeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val postId: Long,
    val userId: Long,
    val createdAt: Long
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val postId: Long,
    val userId: Long,
    val username: String,
    val text: String,
    val createdAt: Long
)

