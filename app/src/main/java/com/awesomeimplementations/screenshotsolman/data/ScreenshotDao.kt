package com.awesomeimplementations.screenshotsolman.data

import androidx.lifecycle.LiveData
import androidx.room.*
import com.awesomeimplementations.screenshotsolman.model.Screenshot

@Dao
interface ScreenshotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(screenshot: Screenshot): Long

    @Update
    suspend fun update(screenshot: Screenshot)

    @Delete
    suspend fun delete(screenshot: Screenshot)

    @Query("DELETE FROM screenshots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM screenshots ORDER BY timestamp DESC")
    fun getAllScreenshots(): LiveData<List<Screenshot>>

    @Query("SELECT * FROM screenshots ORDER BY timestamp ASC")
    fun getAllScreenshotsAsc(): LiveData<List<Screenshot>>

    @Query("SELECT * FROM screenshots WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    fun getScreenshotsByDateRange(startTime: Long, endTime: Long): LiveData<List<Screenshot>>

    @Query("SELECT * FROM screenshots WHERE id = :id")
    suspend fun getScreenshotById(id: Long): Screenshot?

    @Query("SELECT DISTINCT folderName FROM screenshots ORDER BY folderName ASC")
    fun getAllFolders(): LiveData<List<String>>

    @Query("SELECT * FROM screenshots WHERE folderName = :folderName ORDER BY timestamp DESC")
    fun getScreenshotsByFolder(folderName: String): LiveData<List<Screenshot>>

    @Query("SELECT * FROM screenshots WHERE customName LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchScreenshots(query: String): LiveData<List<Screenshot>>
    
    @Query("SELECT * FROM screenshots WHERE tags LIKE '%\"' || :tag || '\"%' ORDER BY timestamp DESC")
    fun getScreenshotsByTag(tag: String): LiveData<List<Screenshot>>

    @Query("SELECT tags FROM screenshots")
    fun getAllTags(): LiveData<List<String>>

    @Query("SELECT * FROM screenshots")
    suspend fun getAllScreenshotsSync(): List<Screenshot>
    
    @Query("SELECT uriString FROM screenshots")
    suspend fun getAllUriStrings(): List<String>
}
