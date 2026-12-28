package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences

class NotificationPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var arePushNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_PUSH_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_PUSH_ENABLED, value).apply()

    companion object {
        const val PREFS_NAME = "void_notification_prefs"
        const val KEY_PUSH_ENABLED = "push_notifications_enabled"

        @Volatile
        private var instance: NotificationPreferences? = null

        fun getInstance(context: Context): NotificationPreferences {
            return instance ?: synchronized(this) {
                instance ?: NotificationPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
