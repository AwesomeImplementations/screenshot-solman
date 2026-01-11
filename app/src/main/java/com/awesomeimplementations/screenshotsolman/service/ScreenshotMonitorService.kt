package com.awesomeimplementations.screenshotsolman.service

import android.app.*
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.core.app.NotificationCompat
import com.awesomeimplementations.screenshotsolman.R
import com.awesomeimplementations.screenshotsolman.data.AppDatabase
import com.awesomeimplementations.screenshotsolman.model.Screenshot
import com.awesomeimplementations.screenshotsolman.ui.ScreenshotDetailActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.LinkedList

class ScreenshotMonitorService : Service() {
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private lateinit var contentObserver: ContentObserver
    private lateinit var database: AppDatabase
    private val recentUris = Collections.synchronizedList(LinkedList<Uri>())

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "screenshot_monitor_channel"
        private const val ACTION_NOTIFICATION_ID = 2
        private const val ACTION_CHANNEL_ID = "screenshot_action_channel"
        private const val URI_CACHE_MAX_SIZE = 10
    }

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(applicationContext)
        createNotificationChannels()
        startForeground(NOTIFICATION_ID, createForegroundNotification())
        startMonitoring()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val monitorChannel = NotificationChannel(
                CHANNEL_ID,
                "Screenshot Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors for new screenshots"
            }

            val actionChannel = NotificationChannel(
                ACTION_CHANNEL_ID,
                "Screenshot Actions",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Actions for new screenshots"
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(monitorChannel)
            notificationManager.createNotificationChannel(actionChannel)
        }
    }

    private fun createForegroundNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Screenshot Monitor Active")
            .setContentText("Monitoring for new screenshots")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun startMonitoring() {
        contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                uri ?: return
                if (recentUris.contains(uri)) return
                
                recentUris.add(uri)
                if (recentUris.size > URI_CACHE_MAX_SIZE) {
                    recentUris.removeAt(0)
                }
                queryAndProcess(uri)
            }
        }

        contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            contentObserver
        )
    }

    private fun queryAndProcess(uri: Uri) {
        serviceScope.launch {
            delay(500) // Delay to ensure MediaStore is fully updated
            val projection = arrayOf(MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.RELATIVE_PATH)
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val displayName = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME))
                    val relativePath = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)) ?: ""
                    
                    val interestingPaths = listOf("Screenshots", "Facebook", "Twitter", "X", "WhatsApp", "LinkedIn", "Instagram", "Reddit")
                    val isInteresting = interestingPaths.any { 
                        relativePath.contains(it, ignoreCase = true) 
                    } || displayName.contains("screenshot", ignoreCase = true)

                    if (isInteresting) {
                        handleNewScreenshot(uri, relativePath)
                    }
                }
            }
        }
    }

    private fun handleNewScreenshot(uri: Uri, relativePath: String) {
        serviceScope.launch {
            try {
                var width = 0
                var size = 0L
                var attempts = 0
                val maxAttempts = 25 // 5-second timeout

                do {
                    contentResolver.query(uri, arrayOf(MediaStore.Images.Media.WIDTH, MediaStore.Images.Media.SIZE), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            width = cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH))
                            size = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE))
                        }
                    }
                    if (width > 0 && size > 0) break
                    delay(200)
                    attempts++
                } while (attempts < maxAttempts)

                if (width == 0 || size == 0L) {
                    Log.e("ScreenshotMonitorService", "Could not get valid metadata for $uri after timeout.")
                    return@launch
                }

                contentResolver.query(uri, arrayOf(
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.DISPLAY_NAME,
                    MediaStore.Images.Media.DATE_ADDED,
                    MediaStore.Images.Media.HEIGHT
                ), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                        val displayName = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME))
                        val height = cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT))
                        val timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)) * 1000
                        val contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                        val cleanFolderName = extractFolderName(relativePath)

                        val screenshot = Screenshot(
                            uriString = contentUri.toString(),
                            fileSize = size,
                            width = width,
                            height = height,
                            timestamp = timestamp,
                            customName = displayName,
                            folderName = cleanFolderName
                        )

                        val dbId = database.screenshotDao().insert(screenshot)
                        showScreenshotNotification(dbId, cleanFolderName, displayName)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun extractFolderName(path: String): String {
        val parts = path.split("/").filter { it.isNotEmpty() }
        return if (parts.isNotEmpty()) parts.last() else "Uncategorized"
    }

    private fun showScreenshotNotification(screenshotId: Long, source: String, fileName: String) {
        val intent = Intent(this, ScreenshotDetailActivity::class.java).apply {
            putExtra("screenshot_id", screenshotId)
            putExtra("is_new_capture", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 
            screenshotId.toInt(),
            intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (source.equals("Screenshots", ignoreCase = true)) "New Screenshot Captured" else "New Image from $source"

        val notification = NotificationCompat.Builder(this, ACTION_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText("Tap to organize: $fileName")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(ACTION_NOTIFICATION_ID + screenshotId.toInt(), notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        contentResolver.unregisterContentObserver(contentObserver)
        serviceJob.cancel()
    }
}
