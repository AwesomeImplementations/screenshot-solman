package com.awesomeimplementations.screenshotsolman.ui

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.awesomeimplementations.screenshotsolman.R
import com.awesomeimplementations.screenshotsolman.data.AppDatabase
import com.awesomeimplementations.screenshotsolman.model.Screenshot
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ScreenshotDetailActivity : AppCompatActivity() {

    private lateinit var viewModel: ScreenshotViewModel
    private lateinit var screenshotImageView: ImageView
    private lateinit var nameEditText: TextInputEditText
    private lateinit var tagsEditText: TextInputEditText
    private lateinit var tagsChipGroup: ChipGroup
    private lateinit var folderAutoComplete: AutoCompleteTextView
    private lateinit var infoTextView: TextView
    private lateinit var saveButton: MaterialButton
    private lateinit var deleteButton: MaterialButton
    private lateinit var shareButton: MaterialButton

    private var currentScreenshot: Screenshot? = null
    private var screenshotId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_screenshot_detail)

        viewModel = ViewModelProvider(this)[ScreenshotViewModel::class.java]

        initializeViews()
        setupToolbar()
        
        screenshotId = intent.getLongExtra("screenshot_id", -1)
        val imageUriString = intent.getStringExtra("image_uri")

        if (screenshotId != -1L) {
            loadScreenshot()
        } else if (imageUriString != null) {
            handleNewImage(Uri.parse(imageUriString))
        }

        setupButtons()
        setupFolderAutoComplete()
        setupTagsInput()
    }

    private fun initializeViews() {
        screenshotImageView = findViewById(R.id.screenshotImageView)
        nameEditText = findViewById(R.id.nameEditText)
        tagsEditText = findViewById(R.id.tagsEditText)
        tagsChipGroup = findViewById(R.id.tagsChipGroup)
        folderAutoComplete = findViewById(R.id.folderAutoComplete)
        infoTextView = findViewById(R.id.infoTextView)
        saveButton = findViewById(R.id.saveButton)
        deleteButton = findViewById(R.id.deleteButton)
        shareButton = findViewById(R.id.shareButton)
    }

    private fun setupToolbar() {
        setSupportActionBar(findViewById(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun loadScreenshot() {
        lifecycleScope.launch {
            val screenshot = AppDatabase.getDatabase(applicationContext)
                .screenshotDao()
                .getScreenshotById(screenshotId)

            screenshot?.let {
                currentScreenshot = it
                displayScreenshot(it)
            } ?: run {
                Toast.makeText(this@ScreenshotDetailActivity, 
                    R.string.error_loading_screenshot, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun displayScreenshot(screenshot: Screenshot) {
        val file = File(screenshot.currentPath)
        if (file.exists()) {
            Glide.with(this)
                .load(file)
                .into(screenshotImageView)
        }

        nameEditText.setText(screenshot.customName ?: "")
        folderAutoComplete.setText(screenshot.folderName, false)
        
        // Display tags
        updateTagsDisplay(screenshot.tags)
        
        // Display info
        val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault())
        val sizeInKB = screenshot.fileSize / 1024
        val sizeInMB = sizeInKB / 1024
        val sizeStr = if (sizeInMB > 0) "${sizeInMB}MB" else "${sizeInKB}KB"
        
        val info = """
            ${getString(R.string.file_size, sizeStr)}
            ${getString(R.string.dimensions, screenshot.width, screenshot.height)}
            ${getString(R.string.created, dateFormat.format(Date(screenshot.timestamp)))}
        """.trimIndent()
        
        infoTextView.text = info
    }

    private fun handleNewImage(uri: Uri) {
        Glide.with(this)
            .load(uri)
            .into(screenshotImageView)
        
        // Set default folder
        folderAutoComplete.setText(getString(R.string.uncategorized), false)
    }

    private fun setupButtons() {
        saveButton.setOnClickListener {
            saveScreenshot()
        }

        deleteButton.setOnClickListener {
            showDeleteConfirmation()
        }

        shareButton.setOnClickListener {
            shareScreenshot()
        }
    }

    private fun setupFolderAutoComplete() {
        viewModel.allFolders.observe(this) { folders ->
            val folderList = mutableListOf(getString(R.string.uncategorized))
            folderList.addAll(folders)
            
            val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, folderList)
            folderAutoComplete.setAdapter(adapter)
        }
    }

    private fun setupTagsInput() {
        tagsEditText.setOnEditorActionListener { _, _, _ ->
            addTagFromInput()
            true
        }
    }

    private fun addTagFromInput() {
        val tagText = tagsEditText.text?.toString()?.trim() ?: return
        if (tagText.isEmpty()) return

        val tags = currentScreenshot?.tags?.toMutableList() ?: mutableListOf()
        
        tagText.split(",").forEach { tag ->
            val trimmedTag = tag.trim()
            if (trimmedTag.isNotEmpty() && !tags.contains(trimmedTag)) {
                tags.add(trimmedTag)
            }
        }

        updateTagsDisplay(tags)
        tagsEditText.setText("")
    }

    private fun updateTagsDisplay(tags: List<String>) {
        tagsChipGroup.removeAllViews()
        
        tags.forEach { tag ->
            val chip = Chip(this).apply {
                text = tag
                isCloseIconVisible = true
                setOnCloseIconClickListener {
                    tagsChipGroup.removeView(this)
                }
            }
            tagsChipGroup.addView(chip)
        }
    }

    private fun saveScreenshot() {
        val customName = nameEditText.text?.toString()?.trim()
        val folder = folderAutoComplete.text?.toString() ?: getString(R.string.uncategorized)
        
        // Get tags from chips
        val tags = mutableListOf<String>()
        for (i in 0 until tagsChipGroup.childCount) {
            val chip = tagsChipGroup.getChildAt(i) as? Chip
            chip?.text?.toString()?.let { tags.add(it) }
        }

        currentScreenshot?.let { screenshot ->
            val updatedScreenshot = screenshot.copy(
                customName = if (customName.isNullOrEmpty()) null else customName,
                folderName = folder,
                tags = tags
            )

            viewModel.update(updatedScreenshot)
            Toast.makeText(this, R.string.screenshot_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete)
            .setMessage(R.string.delete_confirmation)
            .setPositiveButton(R.string.yes) { _, _ ->
                deleteScreenshot()
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun deleteScreenshot() {
        currentScreenshot?.let { screenshot ->
            // Delete file
            val file = File(screenshot.currentPath)
            if (file.exists()) {
                file.delete()
            }

            // Delete from database
            viewModel.delete(screenshot)
            Toast.makeText(this, R.string.screenshot_deleted, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun shareScreenshot() {
        currentScreenshot?.let { screenshot ->
            val file = File(screenshot.currentPath)
            if (file.exists()) {
                val uri = FileProvider.getUriForFile(
                    this,
                    "${applicationContext.packageName}.fileprovider",
                    file
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                startActivity(Intent.createChooser(shareIntent, getString(R.string.share)))
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
