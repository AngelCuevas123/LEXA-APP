package com.cuevas.lexa.data.security

import android.content.Context

object SecurityPreferences {
    private const val PREFERENCES = "lexa_security_preferences"

    fun isBiometricEnabled(context: Context, ownerId: String): Boolean =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(keyFor(ownerId), false)

    fun setBiometricEnabled(context: Context, ownerId: String, enabled: Boolean) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(keyFor(ownerId), enabled)
            .apply()
    }

    private fun keyFor(ownerId: String): String = "biometric_enabled_$ownerId"
}
