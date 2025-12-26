package com.awesomeimplementations.screenshotsolman.ui

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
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
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

import android.widget.Filter

class ScreenshotDetailActivity : AppCompatActivity() {

    private lateinit var viewModel: ScreenshotViewModel
    private lateinit var screenshotImageView: ImageView
    private lateinit var infoTextView: TextView
    private lateinit var metadataContainer: View

    // View Mode UI
    private lateinit var viewModeLayout: LinearLayout
    private lateinit var nameTextView: TextView
    private lateinit var folderTextView: TextView
    private lateinit var tagsChipGroupView: ChipGroup

    // Edit Mode UI
    private lateinit var editModeLayout: LinearLayout
    private lateinit var nameEditText: TextInputEditText
    private lateinit var tagsEditText: AutoCompleteTextView
    private lateinit var tagsChipGroup: ChipGroup
    private lateinit var folderAutoComplete: AutoCompleteTextView
    private lateinit var newFolderButton: MaterialButton
    private lateinit var saveButton: MaterialButton
    
    // Bottom Bar
    private lateinit var btnInfo: View
    private lateinit var btnEdit: View
    private lateinit var btnShare: View
    private lateinit var btnDelete: View

    private var currentScreenshot: Screenshot? = null
    private var screenshotId: Long = -1
    private var imageUri: Uri? = null
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_screenshot_detail)

        viewModel = ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(application))[ScreenshotViewModel::class.java]

        initializeViews()
        setupToolbar()

        screenshotId = intent.getLongExtra("screenshot_id", -1)
        val isNewCapture = intent.getBooleanExtra("is_new_capture", false)

        if (screenshotId != -1L) {
            setEditMode(isNewCapture)
            loadScreenshot()
        } else {
            imageUri = intent.getParcelableExtra("image_uri")
            if (imageUri != null) {
                handleNewImage(imageUri!!)
                setEditMode(true)
            } else {
                Toast.makeText(this, "Error: No image URI provided", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        setupButtons()
        setupFolderAutoComplete()
        setupTagsInput()
    }

    private fun initializeViews() {
        screenshotImageView = findViewById(R.id.screenshotImageView)
        infoTextView = findViewById(R.id.infoTextView)
        metadataContainer = findViewById(R.id.metadataContainer)

        // View mode views
        viewModeLayout = findViewById(R.id.viewModeLayout)
        nameTextView = findViewById(R.id.nameTextView)
        folderTextView = findViewById(R.id.folderTextView)
        tagsChipGroupView = findViewById(R.id.tagsChipGroupView)

        // Edit mode views
        editModeLayout = findViewById(R.id.editModeLayout)
        nameEditText = findViewById(R.id.nameEditText)
        tagsEditText = findViewById(R.id.tagsEditText)
        tagsChipGroup = findViewById(R.id.tagsChipGroup)
        folderAutoComplete = findViewById(R.id.folderAutoComplete)
        newFolderButton = findViewById(R.id.newFolderButton)
        saveButton = findViewById(R.id.saveButton)
        
        // Bottom Bar
        btnInfo = findViewById(R.id.btnInfo)
        btnEdit = findViewById(R.id.btnEdit)
        btnShare = findViewById(R.id.btnShare)
        btnDelete = findViewById(R.id.btnDelete)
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
                displayViewModeData(it)
                if (isEditMode) {
                    populateEditFields(it)
                }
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

    private fun displayViewModeData(screenshot: Screenshot) {
        nameTextView.text = screenshot.getDisplayName()
        folderTextView.text = screenshot.folderName
        updateTagsDisplay(tagsChipGroupView, screenshot.tags, false)
    }

    private fun populateEditFields(screenshot: Screenshot) {
        nameEditText.setText(screenshot.customName ?: "")
        folderAutoComplete.setText(screenshot.folderName)
        tagsEditText.setText(screenshot.tags.joinToString(", "))
        updateTagsDisplay(tagsChipGroup, screenshot.tags, true)
    }

    private fun handleNewImage(uri: Uri) {
        Glide.with(this)
            .load(uri)
            .into(screenshotImageView)
        folderAutoComplete.setText(getString(R.string.uncategorized))
    }

    private fun setupButtons() {
        saveButton.setOnClickListener { saveScreenshot() }
        newFolderButton.setOnClickListener { showNewFolderDialog() }
        
        btnInfo.setOnClickListener { toggleInfo() }
        btnEdit.setOnClickListener { setEditMode(true) }
        btnShare.setOnClickListener { shareScreenshot() }
        btnDelete.setOnClickListener { showDeleteConfirmation() }
    }

    private fun toggleInfo() {
        if (metadataContainer.visibility == View.VISIBLE && !isEditMode) {
            metadataContainer.visibility = View.GONE
        } else {
            metadataContainer.visibility = View.VISIBLE
            setEditMode(false)
        }
    }

    private fun setEditMode(enabled: Boolean) {
        isEditMode = enabled
        if (enabled) {
            metadataContainer.visibility = View.VISIBLE
            viewModeLayout.visibility = View.GONE
            editModeLayout.visibility = View.VISIBLE
            currentScreenshot?.let {
                populateEditFields(it)
            }
        } else {
            viewModeLayout.visibility = View.VISIBLE
            editModeLayout.visibility = View.GONE
        }
    }

    private fun setupFolderAutoComplete() {
        viewModel.allFolders.observe(this) { folders ->
            val adapter = SmartFilterAdapter(this, android.R.layout.simple_dropdown_item_1line, folders.distinct())
            folderAutoComplete.setAdapter(adapter)
        }
        
        // Ensure suggestions are shown even if text is empty
        folderAutoComplete.threshold = 1
        
        folderAutoComplete.setOnClickListener {
            folderAutoComplete.showDropDown()
        }
        
        folderAutoComplete.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                folderAutoComplete.showDropDown()
            }
        }
    }

    private fun setupTagsInput() {
        viewModel.allTags.observe(this) { tags ->
            val adapter = SmartFilterAdapter(this, android.R.layout.simple_dropdown_item_1line, tags)
            tagsEditText.setAdapter(adapter)
        }

        // Ensure suggestions are shown even if text is empty
        tagsEditText.threshold = 1

        tagsEditText.setOnClickListener {
            tagsEditText.showDropDown()
        }

        tagsEditText.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                tagsEditText.showDropDown()
            }
        }

        tagsEditText.setOnEditorActionListener { _, _, _ ->
            addTagFromInput()
            true
        }
        
        tagsEditText.setOnItemClickListener { _, _, _, _ ->
            addTagFromInput()
        }
    }

    inner class SmartFilterAdapter<T>(context: android.content.Context, layout: Int, private val allItems: List<T>) : 
        ArrayAdapter<T>(context, layout, ArrayList<T>()) {
        
        init {
            addAll(allItems)
        }
        
        private val filter = object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val results = FilterResults()
                val query = constraint?.toString()?.lowercase()?.trim()

                val filteredList = if (query.isNullOrEmpty()) {
                    allItems
                } else {
                    // If the query exactly matches an item (case-insensitive), show all items
                    // This allows "switching" when a valid value is already entered
                    if (allItems.any { it.toString().equals(query, ignoreCase = true) }) {
                        allItems
                    } else {
                        allItems.filter { it.toString().lowercase().contains(query) }
                    }
                }

                results.values = filteredList
                results.count = filteredList.size
                return results
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                clear()
                if (results?.values != null) {
                    @Suppress("UNCHECKED_CAST")
                    addAll(results.values as List<T>)
                    notifyDataSetChanged()
                } else {
                    notifyDataSetInvalidated()
                }
            }
        }

        override fun getFilter(): Filter {
            return filter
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
        val tagText = tagsEditText.text.toString().trim()
        if (tagText.isEmpty()) return

        val currentTags = getTagsFromUI()
        val newTags = tagText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val allTags = (currentTags + newTags).distinct()

        updateTagsDisplay(tagsChipGroup, allTags, true)
        tagsEditText.setText("")
    }

    private fun updateTagsDisplay(chipGroup: ChipGroup, tags: List<String>, isEditable: Boolean) {
        chipGroup.removeAllViews()
        tags.forEach { tag ->
            val chip = Chip(this).apply {
                text = tag
                if (isEditable) {
                    isCloseIconVisible = true
                    setOnCloseIconClickListener { chipGroup.removeView(it) }
                }
            }
            chipGroup.addView(chip)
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
        val customName = nameEditText.text.toString().trim()
        val folder = folderAutoComplete.text.toString().trim()

        currentScreenshot?.let { screenshot ->
            val updatedScreenshot = screenshot.copy(
                customName = if (customName.isEmpty()) null else customName,
                folderName = folder,
                tags = getTagsFromUI()
            )
            viewModel.update(updatedScreenshot)
            currentScreenshot = updatedScreenshot
            displayViewModeData(updatedScreenshot)
            setEditMode(false)
            Toast.makeText(this, R.string.screenshot_saved, Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveNewScreenshot() {
        val customName = nameEditText.text.toString().trim()
        val folder = folderAutoComplete.text.toString().trim()

        imageUri?.let { uri ->
            val newScreenshot = Screenshot(
                uriString = uri.toString(),
                customName = if (customName.isEmpty()) null else customName,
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
            .setPositiveButton(R.string.yes) { _, _ -> deleteScreenshot() }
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
        if (isEditMode) {
            setEditMode(false)
            return false // Prevent navigating up
        }
        finish()
        return true
    }
}
