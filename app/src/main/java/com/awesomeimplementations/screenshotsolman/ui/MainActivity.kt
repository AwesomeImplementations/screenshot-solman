package com.awesomeimplementations.screenshotsolman.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.awesomeimplementations.screenshotsolman.R
import com.awesomeimplementations.screenshotsolman.model.Screenshot
import com.awesomeimplementations.screenshotsolman.service.ScreenshotMonitorService
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: ScreenshotViewModel
    private lateinit var adapter: ScreenshotAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateTextView: TextView
    private lateinit var searchEditText: TextInputEditText
    private lateinit var folderChipGroup: ChipGroup
    private lateinit var tagChipGroup: ChipGroup
    private lateinit var fab: FloatingActionButton

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            startMonitoringService()
        } else {
            Toast.makeText(this, R.string.permission_required, Toast.LENGTH_LONG).show()
        }
    }

    private val selectImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            // Handle selected image
            val intent = Intent(this, ScreenshotDetailActivity::class.java).apply {
                putExtra("image_uri", it.toString())
            }
            startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewModel = ViewModelProvider(this).get(ScreenshotViewModel::class.java)

        initializeViews()
        setupRecyclerView()
        setupSearch()
        setupFolderFilter()
        setupTagFilter()
        observeData()
        checkPermissions()

        fab.setOnClickListener {
            selectImageLauncher.launch("image/*")
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_sort_newest -> {
                viewModel.setSortOrder(SortOrder.DATE_DESC)
                true
            }
            R.id.action_sort_oldest -> {
                viewModel.setSortOrder(SortOrder.DATE_ASC)
                true
            }
            R.id.action_filter_date -> {
                showDatePicker()
                true
            }
            R.id.action_toggle_theme -> {
                toggleTheme()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun toggleTheme() {
        val currentNightMode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        if (currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_NO) {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO)
        }
    }

    private fun showDatePicker() {
        val datePicker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText("Select dates")
            .build()

        datePicker.addOnPositiveButtonClickListener { selection ->
            val start = selection.first
            val end = selection.second
            viewModel.setDateRange(start, end)
        }
        
        datePicker.show(supportFragmentManager, "DATE_PICKER")
    }

    private fun initializeViews() {
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        recyclerView = findViewById(R.id.screenshotRecyclerView)
        emptyStateTextView = findViewById(R.id.emptyStateTextView)
        searchEditText = findViewById(R.id.searchEditText)
        folderChipGroup = findViewById(R.id.folderChipGroup)
        tagChipGroup = findViewById(R.id.tagChipGroup)
        fab = findViewById(R.id.fab)
    }

    private fun setupRecyclerView() {
        adapter = ScreenshotAdapter { screenshot ->
            val intent = Intent(this, ScreenshotDetailActivity::class.java).apply {
                putExtra("screenshot_id", screenshot.id)
            }
            startActivity(intent)
        }

        recyclerView.layoutManager = GridLayoutManager(this, 2)
        recyclerView.adapter = adapter
    }

    private fun setupSearch() {
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()
                viewModel.setSearchQuery(if (query.isNullOrEmpty()) null else query)
            }
        })
    }

    private fun setupFolderFilter() {
        val allChip = Chip(this).apply {
            text = getString(R.string.all_screenshots)
            isCheckable = true
            isChecked = true
            setOnClickListener {
                viewModel.setFolder(null)
            }
        }
        folderChipGroup.addView(allChip)

        viewModel.allFolders.observe(this) { folders ->
            // Remove all chips except "All"
            while (folderChipGroup.childCount > 1) {
                folderChipGroup.removeViewAt(1)
            }

            folders.forEach { folder ->
                val chip = Chip(this).apply {
                    text = folder
                    isCheckable = true
                    setOnClickListener {
                        viewModel.setFolder(folder)
                    }
                }
                folderChipGroup.addView(chip)
            }
        }
    }

    private fun setupTagFilter() {
        viewModel.allTags.observe(this) { tags ->
            tagChipGroup.removeAllViews()
            tags.forEach { tag ->
                val chip = Chip(this).apply {
                    text = tag
                    isCheckable = true
                    setOnClickListener {
                        viewModel.setTag(tag)
                    }
                }
                tagChipGroup.addView(chip)
            }
        }
    }

    private fun observeData() {
        viewModel.screenshots.observe(this) { screenshots ->
            updateScreenshots(screenshots)
        }
    }

    private fun updateScreenshots(screenshots: List<Screenshot>) {
        adapter.submitList(screenshots)
        
        if (screenshots.isEmpty()) {
            emptyStateTextView.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyStateTextView.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                    permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }

        if (permissions.isNotEmpty()) {
            requestPermissionLauncher.launch(permissions.toTypedArray())
        } else {
            startMonitoringService()
        }
    }

    private fun startMonitoringService() {
        val intent = Intent(this, ScreenshotMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
