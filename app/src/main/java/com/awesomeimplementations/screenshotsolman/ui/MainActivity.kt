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
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.tabs.TabLayout
import androidx.recyclerview.widget.LinearLayoutManager

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: ScreenshotViewModel
    private lateinit var screenshotAdapter: ScreenshotAdapter
    private lateinit var folderAdapter: SimpleListAdapter
    private lateinit var tagAdapter: SimpleListAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyStateTextView: TextView
    private lateinit var searchEditText: TextInputEditText
    private lateinit var tabLayout: TabLayout
    private lateinit var activeFilterChip: Chip
    private lateinit var fab: FloatingActionButton
    
    private var isNavigatingFromSelection = false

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
        setupAdapters()
        setupSearch()
        setupTabs()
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
        tabLayout = findViewById(R.id.tabLayout)
        activeFilterChip = findViewById(R.id.activeFilterChip)
        fab = findViewById(R.id.fab)
        
        activeFilterChip.setOnCloseIconClickListener {
            viewModel.setFolder(null)
            viewModel.setTag(null)
        }
    }

    private fun setupAdapters() {
        screenshotAdapter = ScreenshotAdapter { screenshot ->
            val intent = Intent(this, ScreenshotDetailActivity::class.java).apply {
                putExtra("screenshot_id", screenshot.id)
            }
            startActivity(intent)
        }

        folderAdapter = SimpleListAdapter(R.drawable.ic_folder) { folder ->
            isNavigatingFromSelection = true
            viewModel.setFolder(folder)
            tabLayout.getTabAt(0)?.select()
        }

        tagAdapter = SimpleListAdapter(R.drawable.ic_tag) { tag ->
            isNavigatingFromSelection = true
            viewModel.setTag(tag)
            tabLayout.getTabAt(0)?.select()
        }

        // Default to screenshots
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        recyclerView.adapter = screenshotAdapter
    }

    private fun setupTabs() {
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> { // All
                        recyclerView.layoutManager = GridLayoutManager(this@MainActivity, 2)
                        recyclerView.adapter = screenshotAdapter
                        
                        if (!isNavigatingFromSelection) {
                            viewModel.setFolder(null)
                            viewModel.setTag(null)
                        }
                        isNavigatingFromSelection = false
                        
                        emptyStateTextView.text = getString(R.string.no_screenshots)
                    }
                    1 -> { // Folders
                        recyclerView.layoutManager = LinearLayoutManager(this@MainActivity)
                        recyclerView.adapter = folderAdapter
                        emptyStateTextView.text = "No folders found"
                        updateEmptyState(folderAdapter.itemCount == 0)
                    }
                    2 -> { // Tags
                        recyclerView.layoutManager = LinearLayoutManager(this@MainActivity)
                        recyclerView.adapter = tagAdapter
                        emptyStateTextView.text = "No tags found"
                        updateEmptyState(tagAdapter.itemCount == 0)
                    }
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {
                 if (tab?.position == 0) {
                     viewModel.setFolder(null)
                     viewModel.setTag(null)
                 }
            }
        })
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

    private fun observeData() {
        viewModel.screenshots.observe(this) { screenshots ->
            screenshotAdapter.submitList(screenshots)
            if (tabLayout.selectedTabPosition == 0) {
                updateEmptyState(screenshots.isEmpty())
            }
        }
        
        viewModel.filterParams.observe(this) { params ->
            if (!params.folder.isNullOrEmpty()) {
                activeFilterChip.text = "Folder: ${params.folder}"
                activeFilterChip.visibility = View.VISIBLE
            } else if (!params.tag.isNullOrEmpty()) {
                activeFilterChip.text = "Tag: ${params.tag}"
                activeFilterChip.visibility = View.VISIBLE
            } else {
                activeFilterChip.visibility = View.GONE
            }
        }

        viewModel.allFolders.observe(this) { folders ->
            folderAdapter.submitList(folders)
            if (tabLayout.selectedTabPosition == 1) {
                updateEmptyState(folders.isEmpty())
            }
        }

        viewModel.allTags.observe(this) { tags ->
            tagAdapter.submitList(tags)
            if (tabLayout.selectedTabPosition == 2) {
                updateEmptyState(tags.isEmpty())
            }
        }
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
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
