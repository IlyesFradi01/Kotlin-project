package com.example.kotlinproject.ui.feed

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.kotlinproject.data.local.CommentEntity
import com.example.kotlinproject.databinding.ItemCommentBinding

class CommentAdapter :
    ListAdapter<CommentEntity, CommentAdapter.CommentViewHolder>(DiffCallback) {

    object DiffCallback : DiffUtil.ItemCallback<CommentEntity>() {
        override fun areItemsTheSame(oldItem: CommentEntity, newItem: CommentEntity): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: CommentEntity, newItem: CommentEntity): Boolean =
            oldItem == newItem
    }

    inner class CommentViewHolder(private val binding: ItemCommentBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(comment: CommentEntity) {
            binding.textCommentUsername.text = comment.username
            binding.textCommentText.text = comment.text
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val binding = ItemCommentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CommentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}

