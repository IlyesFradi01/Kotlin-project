package com.example.kotlinproject.ui.feed

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.example.kotlinproject.data.SessionManager
import com.example.kotlinproject.data.local.AppDatabase
import com.example.kotlinproject.data.local.CommentEntity
import com.example.kotlinproject.data.local.LikeEntity
import com.example.kotlinproject.databinding.ActivityPostDetailBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PostDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPostDetailBinding
    private lateinit var commentAdapter: CommentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityPostDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val postId = intent.getLongExtra("postId", -1L)
        val imageUri = intent.getStringExtra("imageUri")
        val username = intent.getStringExtra("username")
        val caption = intent.getStringExtra("caption")

        if (postId == -1L) {
            Toast.makeText(this, "Post not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.textUsername.text = username ?: ""
        binding.textCaption.text = caption ?: ""

        if (!imageUri.isNullOrEmpty()) {
            binding.imageFull.load(Uri.parse(imageUri))
        }

        commentAdapter = CommentAdapter()
        binding.recyclerViewComments.apply {
            layoutManager = LinearLayoutManager(this@PostDetailActivity)
            adapter = commentAdapter
        }

        val db = AppDatabase.getInstance(this)
        val likeDao = db.likeDao()
        val commentDao = db.commentDao()
        val userDao = db.userDao()
        val sessionManager = SessionManager(this)
        val currentUserId = sessionManager.getUserId()

        if (currentUserId == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Initial like count
        lifecycleScope.launch(Dispatchers.IO) {
            val count = likeDao.getLikeCount(postId)
            withContext(Dispatchers.Main) {
                binding.textLikeCount.text = "$count likes"
            }
        }

        // Observe comments
        lifecycleScope.launch(Dispatchers.IO) {
            commentDao.observeComments(postId).collectLatest { comments ->
                withContext(Dispatchers.Main) {
                    commentAdapter.submitList(comments)
                }
            }
        }

        // Initialize like button state
        lifecycleScope.launch(Dispatchers.IO) {
            val liked = likeDao.isLiked(postId, currentUserId)
            withContext(Dispatchers.Main) {
                updateLikeButton(liked)
            }
        }

        binding.buttonLike.setOnClickListener {
            lifecycleScope.launch(Dispatchers.IO) {
                val isCurrentlyLiked = likeDao.isLiked(postId, currentUserId)
                if (isCurrentlyLiked) {
                    likeDao.deleteLike(postId, currentUserId)
                    val newCount = likeDao.getLikeCount(postId)
                    withContext(Dispatchers.Main) {
                        updateLikeButton(false)
                        binding.textLikeCount.text = "$newCount likes"
                    }
                } else {
                    likeDao.insertLike(
                        LikeEntity(
                            postId = postId,
                            userId = currentUserId,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    val newCount = likeDao.getLikeCount(postId)
                    withContext(Dispatchers.Main) {
                        updateLikeButton(true)
                        binding.textLikeCount.text = "$newCount likes"
                    }
                }
            }
        }

        binding.buttonSendComment.setOnClickListener {
            val text = binding.inputComment.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener

            lifecycleScope.launch(Dispatchers.IO) {
                val user = userDao.getUserById(currentUserId)
                if (user == null) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@PostDetailActivity, "User not found", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }
                val comment = CommentEntity(
                    postId = postId,
                    userId = currentUserId,
                    username = user.username,
                    text = text,
                    createdAt = System.currentTimeMillis()
                )
                commentDao.insertComment(comment)
                withContext(Dispatchers.Main) {
                    binding.inputComment.setText("")
                }
            }
        }
    }

    private fun updateLikeButton(liked: Boolean) {
        binding.buttonLike.text = if (liked) "Unlike" else "Like"
    }
}


