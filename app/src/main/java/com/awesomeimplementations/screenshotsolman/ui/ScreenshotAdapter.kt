package com.awesomeimplementations.screenshotsolman.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.awesomeimplementations.screenshotsolman.R
import com.awesomeimplementations.screenshotsolman.model.Screenshot
import com.bumptech.glide.Glide
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ScreenshotAdapter(
    private val onItemClick: (Screenshot) -> Unit
) : ListAdapter<Screenshot, ScreenshotAdapter.ScreenshotViewHolder>(ScreenshotDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScreenshotViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_screenshot, parent, false)
        return ScreenshotViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: ScreenshotViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ScreenshotViewHolder(
        itemView: View,
        private val onItemClick: (Screenshot) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val imageView: ImageView = itemView.findViewById(R.id.screenshotImageView)
        private val nameTextView: TextView = itemView.findViewById(R.id.screenshotNameTextView)
        private val folderTextView: TextView = itemView.findViewById(R.id.screenshotFolderTextView)
        private val dateTextView: TextView = itemView.findViewById(R.id.screenshotDateTextView)
        private val tagsChipGroup: ChipGroup = itemView.findViewById(R.id.tagsChipGroup)

        private val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

        fun bind(screenshot: Screenshot) {
            itemView.setOnClickListener { onItemClick(screenshot) }

            nameTextView.text = screenshot.getDisplayName()
            folderTextView.text = "Folder: ${screenshot.folderName}"
            dateTextView.text = dateFormat.format(Date(screenshot.timestamp))

            // Load image
            val file = File(screenshot.currentPath)
            if (file.exists()) {
                Glide.with(itemView.context)
                    .load(file)
                    .centerCrop()
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .into(imageView)
            }

            // Display tags
            tagsChipGroup.removeAllViews()
            screenshot.tags.take(3).forEach { tag ->
                val chip = Chip(itemView.context).apply {
                    text = tag
                    isClickable = false
                    isCheckable = false
                }
                tagsChipGroup.addView(chip)
            }
            
            if (screenshot.tags.size > 3) {
                val chip = Chip(itemView.context).apply {
                    text = "+${screenshot.tags.size - 3}"
                    isClickable = false
                    isCheckable = false
                }
                tagsChipGroup.addView(chip)
            }
        }
    }

    class ScreenshotDiffCallback : DiffUtil.ItemCallback<Screenshot>() {
        override fun areItemsTheSame(oldItem: Screenshot, newItem: Screenshot): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Screenshot, newItem: Screenshot): Boolean {
            return oldItem == newItem
        }
    }
}
