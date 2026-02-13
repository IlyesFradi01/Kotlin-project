package com.example.kotlinproject.ui.feed

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.kotlinproject.data.local.PostEntity
import com.example.kotlinproject.databinding.ItemPostBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PostAdapter(
    private val onPostClick: (PostEntity) -> Unit,
    private val onLikeClick: (post: PostEntity, liked: Boolean) -> Unit,
    private val onCommentClick: (PostEntity) -> Unit
) : ListAdapter<PostEntity, PostAdapter.PostViewHolder>(DiffCallback) {

    object DiffCallback : DiffUtil.ItemCallback<PostEntity>() {
        override fun areItemsTheSame(oldItem: PostEntity, newItem: PostEntity): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: PostEntity, newItem: PostEntity): Boolean =
            oldItem == newItem
    }

    // Remember liked state and counts in the UI so taps feel responsive
    private val likedState = mutableMapOf<Long, Boolean>()
    private var likeCounts: Map<Long, Int> = emptyMap()
    private var commentCounts: Map<Long, Int> = emptyMap()

    inner class PostViewHolder(private val binding: ItemPostBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(post: PostEntity) {
            binding.textUsername.text = post.username
            binding.textCaption.text = post.caption
            val date = Date(post.createdAt)
            val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
            binding.textTimestamp.text = formatter.format(date)

            // Post image
            binding.imagePost.load(post.imageUri)

            // Author avatar (fallback to gradient background only if null)
            if (!post.authorAvatarUri.isNullOrEmpty()) {
                binding.imageAvatar.load(post.authorAvatarUri)
            }

            // Initial liked state for this row
            val isLiked = likedState[post.id] == true
            updateLikeIcon(isLiked)

            // Counts
            val likeCount = likeCounts[post.id] ?: 0
            val commentCount = commentCounts[post.id] ?: 0
            binding.textLikeCount.text = likeCount.toString()
            // Optionally show comment count in caption or via contentDescription
            binding.buttonComment.contentDescription = "Comments: $commentCount"

            binding.root.setOnClickListener {
                onPostClick(post)
            }

            binding.buttonLike.setOnClickListener {
                val newLiked = !(likedState[post.id] == true)
                likedState[post.id] = newLiked
                updateLikeIcon(newLiked)
                onLikeClick(post, newLiked)
            }

            binding.buttonComment.setOnClickListener {
                onCommentClick(post)
            }
        }

        private fun updateLikeIcon(liked: Boolean) {
            binding.buttonLike.setImageResource(
                if (liked) android.R.drawable.btn_star_big_on
                else android.R.drawable.btn_star_big_off
            )
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val binding = ItemPostBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PostViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    fun updateCounts(
        likeCounts: Map<Long, Int>,
        commentCounts: Map<Long, Int>
    ) {
        this.likeCounts = likeCounts
        this.commentCounts = commentCounts
        notifyDataSetChanged()
    }
}

