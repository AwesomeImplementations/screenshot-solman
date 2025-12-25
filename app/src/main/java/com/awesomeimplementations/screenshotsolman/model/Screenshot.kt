package com.awesomeimplementations.screenshotsolman.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.awesomeimplementations.screenshotsolman.data.Converters

@Entity(tableName = "screenshots")
@TypeConverters(Converters::class)
data class Screenshot(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val originalPath: String,
    val currentPath: String,
    val customName: String? = null,
    val tags: List<String> = emptyList(),
    val folderName: String = "Uncategorized",
    val timestamp: Long = System.currentTimeMillis(),
    val fileSize: Long = 0,
    val width: Int = 0,
    val height: Int = 0
) {
    fun getDisplayName(): String = customName ?: originalPath.substringAfterLast("/")
}
