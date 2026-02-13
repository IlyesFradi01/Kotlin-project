package com.example.kotlinproject.ui.feed

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.GravityCompat
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.example.kotlinproject.R
import com.example.kotlinproject.data.SessionManager
import com.example.kotlinproject.data.local.AppDatabase
import com.example.kotlinproject.data.local.LikeEntity
import com.example.kotlinproject.databinding.ActivityFeedBinding
import com.example.kotlinproject.ui.auth.AuthActivity
import com.example.kotlinproject.ui.create.CreatePostActivity
import com.example.kotlinproject.ui.profile.EditProfileActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FeedActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeedBinding
    private val viewModel: FeedViewModel by viewModels()

    private lateinit var adapter: PostAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityFeedBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sessionManager = SessionManager(this)
        val currentUserId = sessionManager.getUserId()
        if (currentUserId == null) {
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
            return
        }
        setSupportActionBar(binding.topAppBar)

        // Set up drawer toggle to handle the side menu button
        val toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            binding.topAppBar,
            R.string.app_name,
            R.string.app_name
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Initial header load
        loadDrawerHeader(currentUserId)

        val db = AppDatabase.getInstance(this)
        val likeDao = db.likeDao()
        val commentDao = db.commentDao()

        adapter = PostAdapter(
            onPostClick = { post ->
                val intent = Intent(this, PostDetailActivity::class.java).apply {
                    putExtra("postId", post.id)
                    putExtra("imageUri", post.imageUri)
                    putExtra("username", post.username)
                    putExtra("caption", post.caption)
                }
                startActivity(intent)
            },
            onLikeClick = { post, liked ->
                lifecycleScope.launch(Dispatchers.IO) {
                    if (liked) {
                        likeDao.insertLike(
                            LikeEntity(
                                postId = post.id,
                                userId = currentUserId,
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    } else {
                        likeDao.deleteLike(post.id, currentUserId)
                    }
                }
            },
            onCommentClick = { post ->
                val intent = Intent(this, PostDetailActivity::class.java).apply {
                    putExtra("postId", post.id)
                    putExtra("imageUri", post.imageUri)
                    putExtra("username", post.username)
                    putExtra("caption", post.caption)
                }
                startActivity(intent)
            }
        )
        binding.recyclerViewPosts.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewPosts.adapter = adapter

        binding.fabCreatePost.setOnClickListener {
            startActivity(Intent(this, CreatePostActivity::class.java))
        }

        binding.navigationView.setNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_edit_profile -> {
                    startActivity(Intent(this, EditProfileActivity::class.java))
                    true
                }
                R.id.nav_add_post -> {
                    startActivity(Intent(this, CreatePostActivity::class.java))
                    true
                }
                R.id.nav_logout -> {
                    sessionManager.clear()
                    startActivity(Intent(this, AuthActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }.also {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            }
        }

        viewModel.posts.observe(this) { posts ->
            adapter.submitList(posts)
            binding.textEmpty.visibility =
                if (posts.isNullOrEmpty()) android.view.View.VISIBLE else android.view.View.GONE

            // Fetch like & comment counts for each post and update adapter
            lifecycleScope.launch(Dispatchers.IO) {
                val likeCounts = mutableMapOf<Long, Int>()
                val commentCounts = mutableMapOf<Long, Int>()
                posts.forEach { post ->
                    likeCounts[post.id] = likeDao.getLikeCount(post.id)
                    commentCounts[post.id] = commentDao.getCommentCount(post.id)
                }
                withContext(Dispatchers.Main) {
                    adapter.updateCounts(likeCounts, commentCounts)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val sessionManager = SessionManager(this)
        val currentUserId = sessionManager.getUserId() ?: return
        loadDrawerHeader(currentUserId)
    }

    private fun loadDrawerHeader(userId: Long) {
        val headerView: View = binding.navigationView.getHeaderView(0)
        val headerAvatar = headerView.findViewById<ImageView>(R.id.imageAvatarHeader)
        val headerUsername = headerView.findViewById<TextView>(R.id.textUsernameHeader)

        lifecycleScope.launch(Dispatchers.IO) {
            val user = AppDatabase.getInstance(this@FeedActivity).userDao().getUserById(userId)
            withContext(Dispatchers.Main) {
                headerUsername.text = user?.username ?: ""
                val avatarUri = user?.avatarUri
                if (!avatarUri.isNullOrEmpty()) {
                    headerAvatar.load(avatarUri)
                }
            }
        }
    }
}

