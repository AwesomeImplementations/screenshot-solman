package com.awesomeimplementations.screenshotsolman.ui

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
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
import java.text.SimpleDateFormat
import java.util.*

class ScreenshotDetailActivity : AppCompatActivity() {

    private lateinit var viewModel: ScreenshotViewModel
    private lateinit var screenshotImageView: ImageView
    private lateinit var nameEditText: TextInputEditText
    private lateinit var tagsEditText: TextInputEditText
    private lateinit var tagsChipGroup: ChipGroup
    private lateinit var folderAutoComplete: AutoCompleteTextView
    private lateinit var newFolderButton: MaterialButton
    private lateinit var infoTextView: TextView
    private lateinit var saveButton: MaterialButton
    private lateinit var deleteButton: MaterialButton
    private lateinit var shareButton: MaterialButton

    private var currentScreenshot: Screenshot? = null
    private var screenshotId: Long = -1
    private var imageUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_screenshot_detail)

        viewModel = ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(application))[ScreenshotViewModel::class.java]

        initializeViews()
        setupToolbar()

        screenshotId = intent.getLongExtra("screenshot_id", -1)
        val imageUriString = intent.getStringExtra("image_uri")

        if (screenshotId != -1L) {
            loadScreenshot()
        } else if (imageUriString != null) {
            imageUri = Uri.parse(imageUriString)
            handleNewImage(imageUri!!)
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
        newFolderButton = findViewById(R.id.newFolderButton)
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
                imageUri = Uri.parse(it.uriString)
                displayScreenshot(it)
            } ?: run {
                Toast.makeText(
                    this@ScreenshotDetailActivity,
                    R.string.error_loading_screenshot, Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        }
    }

    private fun displayScreenshot(screenshot: Screenshot) {
        val uri = Uri.parse(screenshot.uriString)
        Glide.with(this)
            .load(uri)
            .into(screenshotImageView)

        nameEditText.setText(screenshot.customName ?: "")
        folderAutoComplete.setText(screenshot.folderName)

        // Display tags
        updateTagsDisplay(screenshot.tags)
        tagsEditText.setText(screenshot.tags.joinToString(", "))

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
        folderAutoComplete.setText(getString(R.string.uncategorized))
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

        newFolderButton.setOnClickListener {
            showNewFolderDialog()
        }
    }

    private fun setupFolderAutoComplete() {
        viewModel.allFolders.observe(this) { folders ->
            val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, folders.distinct())
            folderAutoComplete.setAdapter(adapter)
        }
    }

    private fun setupTagsInput() {
        tagsEditText.setOnEditorActionListener { _, _, _ ->
            addTagFromInput()
            true
        }
    }

    private fun showNewFolderDialog() {
        val editText = EditText(this)
        AlertDialog.Builder(this)
            .setTitle("New Folder")
            .setView(editText)
            .setPositiveButton("Create") { _, _ ->
                val newFolderName = editText.text.toString()
                if (newFolderName.isNotEmpty()) {
                    folderAutoComplete.setText(newFolderName)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addTagFromInput() {
        val tagText = tagsEditText.text?.toString()?.trim() ?: return
        if (tagText.isEmpty()) return

        val tags = currentScreenshot?.tags?.toMutableList() ?: mutableListOf()

        tagText.split(",").map { it.trim() }.forEach { tag ->
            if (tag.isNotEmpty() && !tags.contains(tag)) {
                tags.add(tag)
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
        if (currentScreenshot != null) {
            updateScreenshot()
        } else {
            saveNewScreenshot()
        }
    }

    private fun getTagsFromUI(): List<String> {
        val tags = mutableListOf<String>()
        for (i in 0 until tagsChipGroup.childCount) {
            val chip = tagsChipGroup.getChildAt(i) as? Chip
            chip?.text?.toString()?.let { tags.add(it) }
        }
        val pendingTags = tagsEditText.text.toString().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        tags.addAll(pendingTags)
        return tags.distinct()
    }

    private fun updateScreenshot() {
        val customName = nameEditText.text?.toString()?.trim()
        val folder = folderAutoComplete.text?.toString() ?: getString(R.string.uncategorized)

        currentScreenshot?.let { screenshot ->
            val updatedScreenshot = screenshot.copy(
                customName = if (customName.isNullOrEmpty()) null else customName,
                folderName = folder,
                tags = getTagsFromUI()
            )

            viewModel.update(updatedScreenshot)
            Toast.makeText(this, R.string.screenshot_saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun saveNewScreenshot() {
        val customName = nameEditText.text?.toString()?.trim()
        val folder = folderAutoComplete.text?.toString() ?: getString(R.string.uncategorized)

        imageUri?.let { uri ->
            val newScreenshot = Screenshot(
                uriString = uri.toString(),
                customName = if (customName.isNullOrEmpty()) null else customName,
                folderName = folder,
                tags = getTagsFromUI(),
                timestamp = System.currentTimeMillis()
            )
            viewModel.insert(newScreenshot)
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
            try {
                val uri = Uri.parse(screenshot.uriString)
                contentResolver.delete(uri, null, null)
            } catch (e: SecurityException) {
                Toast.makeText(this, "Could not delete file. Permission denied.", Toast.LENGTH_SHORT).show()
            }

            viewModel.delete(screenshot)
            Toast.makeText(this, R.string.screenshot_deleted, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun shareScreenshot() {
        currentScreenshot?.let { screenshot ->
            val uri = Uri.parse(screenshot.uriString)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share Screenshot"))
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
