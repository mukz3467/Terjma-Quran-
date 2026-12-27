package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.local.AppPreferences
import com.example.data.local.TarjumaDatabase

class TarjumaApp : Application() {
    lateinit var database: TarjumaDatabase
        private set
    lateinit var preferences: AppPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        database = TarjumaDatabase.getInstance(this)
        preferences = AppPreferences(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(
                NotificationChannel(
                    "tarjuma_playback",
                    getString(R.string.notification_channel_playback),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.notification_channel_playback_desc)
                }
            )
            nm?.createNotificationChannel(
                NotificationChannel(
                    "tarjuma_export",
                    getString(R.string.notification_channel_export),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.notification_channel_export_desc)
                }
            )
        }
    }
}
