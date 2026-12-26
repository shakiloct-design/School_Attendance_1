package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object DeviceBinding {

    // Ye aapki secret key hai — ise kisi ko mat batana aur apne HTML generator mein bhi YAHI same rakhna
    private const val SECRET_KEY = "SCHL_ATTEND_2026_PRIVATE_SALT"
    private const val PREFS_NAME = "app_setup_prefs"
    private const val KEY_ACTIVATED_CODE = "saved_setup_code"

    @SuppressLint("HardwareIds")
    fun getDeviceId(context: Context): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "UNKNOWN"

        // Short 8-character Device ID banata hai (e.g., A1B2-C3D4)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("DEV:$androidId".toByteArray())
        val hex = digest.joinToString("") { "%02X".format(it) }.take(8)
        return "${hex.substring(0, 4)}-${hex.substring(4, 8)}"
    }

    fun generateExpectedSetupCode(deviceId: String): String {
        val cleanId = deviceId.trim().uppercase().replace("-", "")
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(SECRET_KEY.toByteArray(), "HmacSHA256"))
        val hash = mac.doFinal(cleanId.toByteArray())
        val hex = hash.joinToString("") { "%02X".format(it) }.take(8)
        return "${hex.substring(0, 4)}-${hex.substring(4, 8)}"
    }

    fun verifyAndSaveSetupCode(context: Context, inputCode: String): Boolean {
        val deviceId = getDeviceId(context)
        val expected = generateExpectedSetupCode(deviceId)
        val normalizedInput = inputCode.trim().uppercase().replace("-", "")
        val normalizedExpected = expected.replace("-", "")

        return if (normalizedInput == normalizedExpected) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_ACTIVATED_CODE, expected).apply()
            true
        } else {
            false
        }
    }

    fun isActivated(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedCode = prefs.getString(KEY_ACTIVATED_CODE, null) ?: return false
        val expected = generateExpectedSetupCode(getDeviceId(context))
        return savedCode == expected
    }
}
