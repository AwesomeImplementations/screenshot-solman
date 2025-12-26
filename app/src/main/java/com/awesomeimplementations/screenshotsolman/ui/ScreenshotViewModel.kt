package com.awesomeimplementations.screenshotsolman.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.awesomeimplementations.screenshotsolman.data.AppDatabase
import com.awesomeimplementations.screenshotsolman.data.ScreenshotRepository
import com.awesomeimplementations.screenshotsolman.model.Screenshot
import android.content.ContentUris
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

enum class SortOrder { DATE_DESC, DATE_ASC }

data class FilterParams(
    val folder: String? = null,
    val tag: String? = null,
    val query: String? = null,
    val sortOrder: SortOrder = SortOrder.DATE_DESC,
    val dateRange: Pair<Long, Long>? = null
)

class ScreenshotViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ScreenshotRepository = ScreenshotRepository(
        AppDatabase.getDatabase(application).screenshotDao()
    )
    val allFolders: LiveData<List<String>> = repository.allFolders
    val allTags: LiveData<List<String>>

    private val _filterParams = MutableLiveData(FilterParams())
    val filterParams: LiveData<FilterParams> = _filterParams

    val screenshots: LiveData<List<Screenshot>> = _filterParams.switchMap { params ->
        val source = when {
            !params.query.isNullOrEmpty() -> repository.searchScreenshots(params.query!!)
            !params.tag.isNullOrEmpty() -> repository.getScreenshotsByTag(params.tag!!)
            !params.folder.isNullOrEmpty() -> repository.getScreenshotsByFolder(params.folder!!)
            else -> repository.allScreenshots
        }

        source.map { list ->
            var result = list

            // Date Filter
            params.dateRange?.let { (start, end) ->
                result = result.filter { it.timestamp in start..end }
            }

            // Sort
            if (params.sortOrder == SortOrder.DATE_ASC) {
                result = result.sortedBy { it.timestamp }
            } else {
                result = result.sortedByDescending { it.timestamp }
            }

            result
        }
    }
    
    private val _isSyncing = MutableLiveData<Boolean>(false)
    val isSyncing: LiveData<Boolean> = _isSyncing

    init {
        // Process the raw list of tags into a unique, sorted list
        val rawTags = repository.allTags
        allTags = MediatorLiveData<List<String>>().apply {
            addSource(rawTags) { tags ->
                val uniqueTags = tags.flatMap { fromJson(it) }.filter { it.isNotEmpty() }.distinct().sorted()
                value = uniqueTags
            }
        }
        
        syncScreenshots()
    }

    fun syncScreenshots() = viewModelScope.launch(Dispatchers.IO) {
        _isSyncing.postValue(true)
        try {
            val context = getApplication<Application>().applicationContext
            val existingUris = repository.getAllUriStrings().toHashSet()
            val newScreenshots = mutableListOf<Screenshot>()

            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.RELATIVE_PATH
            )

            // Query for images that look like screenshots
            val selection = "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ? OR ${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            val selectionArgs = arrayOf("%screenshot%", "%Screenshots%")
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    val uriString = contentUri.toString()

                    if (!existingUris.contains(uriString)) {
                        val name = cursor.getString(nameColumn)
                        val timestamp = cursor.getLong(dateColumn) * 1000
                        val width = cursor.getInt(widthColumn)
                        val height = cursor.getInt(heightColumn)
                        val size = cursor.getLong(sizeColumn)

                        newScreenshots.add(
                            Screenshot(
                                uriString = uriString,
                                customName = name,
                                folderName = "Uncategorized",
                                timestamp = timestamp,
                                width = width,
                                height = height,
                                fileSize = size
                            )
                        )
                    }
                }
            }

            // Batch insert new screenshots
            newScreenshots.forEach { repository.insert(it) }
            
            // Optional: Clean up DB entries that no longer exist in MediaStore?
            // For now, let's just add new ones to be safe.
            
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            _isSyncing.postValue(false)
        }
    }

    private fun fromJson(json: String?): List<String> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            val listType = object : TypeToken<List<String>>() {}.type
            Gson().fromJson(json, listType)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun insert(screenshot: Screenshot) = viewModelScope.launch {
        repository.insert(screenshot)
    }

    fun update(screenshot: Screenshot) = viewModelScope.launch {
        repository.update(screenshot)
    }

    fun delete(screenshot: Screenshot) = viewModelScope.launch {
        repository.delete(screenshot)
    }

    fun deleteById(id: Long) = viewModelScope.launch {
        repository.deleteById(id)
    }

    fun setSortOrder(sortOrder: SortOrder) {
        val current = _filterParams.value ?: FilterParams()
        _filterParams.value = current.copy(sortOrder = sortOrder)
    }

    fun setDateRange(start: Long, end: Long) {
        val current = _filterParams.value ?: FilterParams()
        _filterParams.value = current.copy(dateRange = Pair(start, end))
    }

    fun clearDateRange() {
        val current = _filterParams.value ?: FilterParams()
        _filterParams.value = current.copy(dateRange = null)
    }

    fun setFolder(folder: String?) {
        val current = _filterParams.value ?: FilterParams()
        _filterParams.value = current.copy(folder = folder, tag = null, query = null)
    }

    fun setTag(tag: String?) {
        val current = _filterParams.value ?: FilterParams()
        _filterParams.value = current.copy(tag = tag, folder = null, query = null)
    }

    fun setSearchQuery(query: String?) {
        val current = _filterParams.value ?: FilterParams()
        _filterParams.value = current.copy(query = query, folder = null, tag = null)
    }
    
    fun clearFilters() {
        _filterParams.value = FilterParams()
    }
}
