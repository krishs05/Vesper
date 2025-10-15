package com.assistant.data.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages runtime permissions for the app
 */
@Singleton
class PermissionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Required permissions for the app
     */
    object Permissions {
        const val RECORD_AUDIO = Manifest.permission.RECORD_AUDIO
        const val READ_CALENDAR = Manifest.permission.READ_CALENDAR
        const val WRITE_CALENDAR = Manifest.permission.WRITE_CALENDAR
        const val READ_CONTACTS = Manifest.permission.READ_CONTACTS
        const val POST_NOTIFICATIONS = Manifest.permission.POST_NOTIFICATIONS
        const val SCHEDULE_EXACT_ALARM = Manifest.permission.SCHEDULE_EXACT_ALARM
        
        val ESSENTIAL = arrayOf(
            RECORD_AUDIO
        )
        
        val OPTIONAL = arrayOf(
            READ_CALENDAR,
            WRITE_CALENDAR,
            READ_CONTACTS,
            POST_NOTIFICATIONS,
            SCHEDULE_EXACT_ALARM
        )
        
        val ALL = ESSENTIAL + OPTIONAL
    }
    
    /**
     * Check if a specific permission is granted
     */
    fun isPermissionGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Check if all essential permissions are granted
     */
    fun areEssentialPermissionsGranted(): Boolean {
        return Permissions.ESSENTIAL.all { isPermissionGranted(it) }
    }
    
    /**
     * Check if all optional permissions are granted
     */
    fun areOptionalPermissionsGranted(): Boolean {
        return Permissions.OPTIONAL.all { isPermissionGranted(it) }
    }
    
    /**
     * Get list of missing permissions
     */
    fun getMissingPermissions(): List<String> {
        return Permissions.ALL.filter { !isPermissionGranted(it) }
    }
    
    /**
     * Get permission rationale text
     */
    fun getPermissionRationale(permission: String): String {
        return when (permission) {
            Permissions.RECORD_AUDIO -> 
                "Microphone access is needed for voice input and hands-free conversations."
            Permissions.READ_CALENDAR, Permissions.WRITE_CALENDAR -> 
                "Calendar access allows the assistant to help manage your schedule and events."
            Permissions.READ_CONTACTS -> 
                "Contacts access helps the assistant with communication tasks and finding people."
            Permissions.POST_NOTIFICATIONS -> 
                "Notification access allows the assistant to send proactive suggestions and reminders."
            Permissions.SCHEDULE_EXACT_ALARM -> 
                "Alarm permission is needed to set precise reminders at specific times."
            else -> 
                "This permission is required for full functionality."
        }
    }
}

