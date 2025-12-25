package com.awesomeimplementations.screenshotsolman.ui

import android.net.Uri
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

class ScreenshotAdapter(private val onClick: (Screenshot) -> Unit) :
    ListAdapter<Screenshot, ScreenshotAdapter.ScreenshotViewHolder>(ScreenshotDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScreenshotViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_screenshot, parent, false)
        return ScreenshotViewHolder(view, onClick)
    }

    override fun onBindViewHolder(holder: ScreenshotViewHolder, position: Int) {
        val screenshot = getItem(position)
        holder.bind(screenshot)
    }

    class ScreenshotViewHolder(itemView: View, val onClick: (Screenshot) -> Unit) :
        RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView = itemView.findViewById(R.id.screenshotImageView)
        private val nameTextView: TextView = itemView.findViewById(R.id.screenshotNameTextView)
        private var currentScreenshot: Screenshot? = null

        init {
            itemView.setOnClickListener {
                currentScreenshot?.let {
                    onClick(it)
                }
            }
        }

        fun bind(screenshot: Screenshot) {
            currentScreenshot = screenshot
            nameTextView.text = screenshot.getDisplayName()

            val uri = Uri.parse(screenshot.uriString)
            Glide.with(imageView.context)
                .load(uri)
                .into(imageView)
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
