package com.assistant.data.action

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Launches apps by package name or app name
 */
@Singleton
class AppLauncher @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "AppLauncher"
    }
    
    private val packageManager = context.packageManager
    
    /**
     * Launch an app by package name
     */
    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                Log.d(TAG, "Launched app: $packageName")
                true
            } else {
                Log.w(TAG, "No launch intent found for: $packageName")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch app: $packageName", e)
            false
        }
    }
    
    /**
     * Launch an app by name
     * Searches installed apps for a matching name
     */
    fun launchAppByName(appName: String): Boolean {
        try {
            val packages = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            
            for (packageInfo in packages) {
                val label = packageManager.getApplicationLabel(packageInfo).toString()
                
                if (label.equals(appName, ignoreCase = true) ||
                    label.contains(appName, ignoreCase = true)) {
                    return launchApp(packageInfo.packageName)
                }
            }
            
            Log.w(TAG, "No app found with name: $appName")
            return false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to search for app: $appName", e)
            return false
        }
    }
    
    /**
     * Get list of installed app names
     */
    fun getInstalledApps(): List<Pair<String, String>> {
        return try {
            val packages = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            packages.mapNotNull { packageInfo ->
                try {
                    val label = packageManager.getApplicationLabel(packageInfo).toString()
                    Pair(label, packageInfo.packageName)
                } catch (e: Exception) {
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get installed apps", e)
            emptyList()
        }
    }
}

