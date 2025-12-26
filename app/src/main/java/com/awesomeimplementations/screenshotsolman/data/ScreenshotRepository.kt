package com.awesomeimplementations.screenshotsolman.data

import androidx.lifecycle.LiveData
import com.awesomeimplementations.screenshotsolman.model.Screenshot

class ScreenshotRepository(private val screenshotDao: ScreenshotDao) {
    
    val allScreenshots: LiveData<List<Screenshot>> = screenshotDao.getAllScreenshots()
    val allScreenshotsAsc: LiveData<List<Screenshot>> = screenshotDao.getAllScreenshotsAsc()
    val allFolders: LiveData<List<String>> = screenshotDao.getAllFolders()
    val allTags: LiveData<List<String>> = screenshotDao.getAllTags()

    suspend fun insert(screenshot: Screenshot): Long {
        return screenshotDao.insert(screenshot)
    }

    suspend fun update(screenshot: Screenshot) {
        screenshotDao.update(screenshot)
    }

    suspend fun delete(screenshot: Screenshot) {
        screenshotDao.delete(screenshot)
    }

    suspend fun deleteById(id: Long) {
        screenshotDao.deleteById(id)
    }

    suspend fun getScreenshotById(id: Long): Screenshot? {
        return screenshotDao.getScreenshotById(id)
    }

    fun getScreenshotsByFolder(folderName: String): LiveData<List<Screenshot>> {
        return screenshotDao.getScreenshotsByFolder(folderName)
    }

    fun getScreenshotsByTag(tag: String): LiveData<List<Screenshot>> {
        return screenshotDao.getScreenshotsByTag(tag)
    }

    fun searchScreenshots(query: String): LiveData<List<Screenshot>> {
        return screenshotDao.searchScreenshots(query)
    }

    fun getScreenshotsByDateRange(startTime: Long, endTime: Long): LiveData<List<Screenshot>> {
        return screenshotDao.getScreenshotsByDateRange(startTime, endTime)
    }

    suspend fun getAllUriStrings(): List<String> {
        return screenshotDao.getAllUriStrings()
    }
}
