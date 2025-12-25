package com.awesomeimplementations.screenshotsolman.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.awesomeimplementations.screenshotsolman.data.AppDatabase
import com.awesomeimplementations.screenshotsolman.data.ScreenshotRepository
import com.awesomeimplementations.screenshotsolman.model.Screenshot
import kotlinx.coroutines.launch

class ScreenshotViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ScreenshotRepository
    val allScreenshots: LiveData<List<Screenshot>>
    val allFolders: LiveData<List<String>>

    private val _selectedFolder = MutableLiveData<String?>()
    val selectedFolder: LiveData<String?> = _selectedFolder

    private val _filteredScreenshots = MutableLiveData<List<Screenshot>>()
    val filteredScreenshots: LiveData<List<Screenshot>> = _filteredScreenshots

    init {
        val screenshotDao = AppDatabase.getDatabase(application).screenshotDao()
        repository = ScreenshotRepository(screenshotDao)
        allScreenshots = repository.allScreenshots
        allFolders = repository.allFolders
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

    fun selectFolder(folderName: String?) {
        _selectedFolder.value = folderName
    }

    fun getScreenshotsByFolder(folderName: String): LiveData<List<Screenshot>> {
        return repository.getScreenshotsByFolder(folderName)
    }

    fun searchScreenshots(query: String): LiveData<List<Screenshot>> {
        return repository.searchScreenshots(query)
    }

    fun getScreenshotsByTag(tag: String): LiveData<List<Screenshot>> {
        return repository.getScreenshotsByTag(tag)
    }
}
