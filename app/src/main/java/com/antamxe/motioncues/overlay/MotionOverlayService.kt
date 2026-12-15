package com.antamxe.motioncues.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.antamxe.motioncues.MainActivity
import com.antamxe.motioncues.R
import com.antamxe.motioncues.model.MotionConfigStore
import com.antamxe.motioncues.sensor.MotionSensorEngine

class MotionOverlayService : Service(), SharedPreferences.OnSharedPreferenceChangeListener {

    companion object {
        const val ACTION_START = "com.antamxe.motioncues.START"
        const val ACTION_STOP = "com.antamxe.motioncues.STOP"
        private const val CHANNEL_ID = "motion_cues_overlay"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, MotionOverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MotionOverlayService::class.java))
        }
    }

    private lateinit var windowManager: WindowManager
    private var overlayView: MotionDotsOverlayView? = null
    private var sensorEngine: MotionSensorEngine? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        MotionConfigStore.prefs(this).registerOnSharedPreferenceChangeListener(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            MotionConfigStore.setOverlayActive(this, false)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            MotionConfigStore.setOverlayActive(this, false)
            stopSelf()
            return START_NOT_STICKY
        }

        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        attachOverlayIfNeeded()
        MotionConfigStore.setOverlayActive(this, true)
        return START_STICKY
    }

    private fun attachOverlayIfNeeded() {
        if (overlayView != null) return

        val config = MotionConfigStore.load(this)
        val view = MotionDotsOverlayView(this).apply {
            applyConfig(config)
        }

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
        }

        // Cờ quan trọng nhất: NOT_FOCUSABLE + NOT_TOUCHABLE giúp mọi thao tác vuốt/chạm đi xuyên thẳng xuống app bên dưới
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        windowManager.addView(view, params)
        view.startLoop()
        overlayView = view

        sensorEngine = MotionSensorEngine(this) { offsetX, offsetY, _, _, _ ->
            overlayView?.updateMotionTarget(offsetX, offsetY)
        }.apply {
            sensitivity = config.sensitivity
            smoothing = config.smoothing
            deadzone = config.deadzone
            start()
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        val updated = MotionConfigStore.load(this)
        overlayView?.applyConfig(updated)
        sensorEngine?.apply {
            sensitivity = updated.sensitivity
            smoothing = updated.smoothing
            deadzone = updated.deadzone
        }
    }

    override fun onDestroy() {
        MotionConfigStore.prefs(this).unregisterOnSharedPreferenceChangeListener(this)
        sensorEngine?.stop()
        sensorEngine = null
        overlayView?.let { view ->
            view.stopLoop()
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        MotionConfigStore.setOverlayActive(this, false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MotionOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_motion)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_body))
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.action_turn_off), stopIntent)
            .build()
    }
}
