package com.awesomeimplementations.screenshotsolman.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.awesomeimplementations.screenshotsolman.R
import com.awesomeimplementations.screenshotsolman.data.AppDatabase
import com.awesomeimplementations.screenshotsolman.model.Screenshot
import com.awesomeimplementations.screenshotsolman.ui.ScreenshotDetailActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class ScreenshotMonitorService : Service() {
    
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)
    
    private var fileObserver: FileObserver? = null
    private lateinit var database: AppDatabase
    
    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "screenshot_monitor_channel"
        private const val ACTION_NOTIFICATION_ID = 2
        private const val ACTION_CHANNEL_ID = "screenshot_action_channel"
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
        val screenshotDirs = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath + "/Screenshots",
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM).absolutePath + "/Screenshots"
        )

        screenshotDirs.forEach { path ->
            val dir = File(path)
            if (dir.exists()) {
                observeDirectory(dir)
            }
        }
    }

    private fun observeDirectory(directory: File) {
        fileObserver = object : FileObserver(directory, CREATE) {
            override fun onEvent(event: Int, path: String?) {
                if (event == CREATE && path != null && 
                    (path.endsWith(".png", ignoreCase = true) || 
                     path.endsWith(".jpg", ignoreCase = true) ||
                     path.endsWith(".jpeg", ignoreCase = true))) {
                    
                    val file = File(directory, path)
                    if (file.exists()) {
                        handleNewScreenshot(file)
                    }
                }
            }
        }
        fileObserver?.startWatching()
    }

    private fun handleNewScreenshot(file: File) {
        serviceScope.launch {
            try {
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(file.absolutePath, options)

                val screenshot = Screenshot(
                    originalPath = file.absolutePath,
                    currentPath = file.absolutePath,
                    fileSize = file.length(),
                    width = options.outWidth,
                    height = options.outHeight
                )

                val id = database.screenshotDao().insert(screenshot)
                showScreenshotNotification(id, file.name)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun showScreenshotNotification(screenshotId: Long, fileName: String) {
        val intent = Intent(this, ScreenshotDetailActivity::class.java).apply {
            putExtra("screenshot_id", screenshotId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 
            screenshotId.toInt(),
            intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, ACTION_CHANNEL_ID)
            .setContentTitle("New Screenshot Captured")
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
        fileObserver?.stopWatching()
        serviceJob.cancel()
    }
}
