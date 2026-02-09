package com.touati.ppe4heaterapp.data.local

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "kospel_prefs",
        Context.MODE_PRIVATE
    )
    
    companion object {
        private const val KEY_DEVICE_IP = "device_ip"
        private const val KEY_DEVICE_SERIAL = "device_serial"
        private const val KEY_DEVICE_VERSION = "device_version"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
    
    fun saveDevice(ip: String, serialNumber: String? = null, version: String? = null) {
        prefs.edit().apply {
            putString(KEY_DEVICE_IP, ip)
            serialNumber?.let { putString(KEY_DEVICE_SERIAL, it) }
            version?.let { putString(KEY_DEVICE_VERSION, it) }
            apply()
        }
    }
    
    fun getSavedDeviceIp(): String? {
        return prefs.getString(KEY_DEVICE_IP, null)
    }
    
    fun getSavedDeviceSerial(): String? {
        return prefs.getString(KEY_DEVICE_SERIAL, null)
    }
    
    fun getSavedDeviceVersion(): String? {
        return prefs.getString(KEY_DEVICE_VERSION, null)
    }
    
    fun hasSavedDevice(): Boolean {
        return prefs.contains(KEY_DEVICE_IP)
    }
    
    fun clearSavedDevice() {
        prefs.edit().apply {
            remove(KEY_DEVICE_IP)
            remove(KEY_DEVICE_SERIAL)
            remove(KEY_DEVICE_VERSION)
            apply()
        }
    }
    
    fun isOnboardingCompleted(): Boolean {
        return prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    }
    
    fun setOnboardingCompleted() {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, true).apply()
    }
}
