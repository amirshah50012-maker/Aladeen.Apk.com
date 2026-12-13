package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import java.net.URLEncoder

data class BatterySnapshot(
    val levelPercent: Int,
    val isCharging: Boolean
)

data class DeviceContact(
    val name: String,
    val phoneNumber: String
)

data class InstalledAppItem(
    val label: String,
    val packageName: String
)

data class PermissionStatusItem(
    val permission: String,
    val title: String,
    val description: String,
    val granted: Boolean
)

class AndroidDeviceController(private val context: Context) {

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun getBatteryInfo(): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 85
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatterySnapshot(pct, charging)
    }

    fun setFlashlight(enable: Boolean): Result<Boolean> {
        return try {
            val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = camManager.cameraIdList.firstOrNull { id ->
                camManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return Result.failure(IllegalStateException("No camera flash hardware found on this device."))
            camManager.setTorchMode(cameraId, enable)
            Result.success(enable)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getMediaVolumePercent(): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur * 100) / max
    }

    fun setMediaVolumePercent(percent: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun setScreenBrightness(percent: Int): Result<Unit> {
        if (!canWriteSystemSettings()) {
            return Result.failure(IllegalStateException("Modify system settings permission is needed for brightness."))
        }
        return try {
            val value = ((percent.coerceIn(5, 100) / 100f) * 255).toInt()
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openCamera(): Boolean = startSafeActivity(
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun openSystemSettings(): Boolean = startSafeActivity(
        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun openWifiSettings(): Boolean {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_WIFI
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
        return startSafeActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openBluetoothSettings(): Boolean = startSafeActivity(
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun openUrl(url: String): Boolean {
        val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        return startSafeActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun searchGoogle(query: String): Boolean {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return openUrl("https://www.google.com/search?q=$encoded")
    }

    fun searchYouTube(query: String): Boolean {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return openUrl("https://www.youtube.com/results?search_query=$encoded")
    }

    fun openMaps(query: String): Boolean {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (!startSafeActivity(geoIntent)) {
            openUrl("https://maps.google.com/?q=$encoded")
        } else true
    }

    fun openWhatsApp(phoneOrEmpty: String = "", message: String = ""): Boolean {
        val cleanPhone = phoneOrEmpty.filter { it.isDigit() }
        val encodedMsg = URLEncoder.encode(message, "UTF-8")
        val uri = if (cleanPhone.isNotEmpty()) {
            Uri.parse("https://wa.me/$cleanPhone?text=$encodedMsg")
        } else {
            Uri.parse("https://wa.me/?text=$encodedMsg")
        }
        return startSafeActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun draftEmail(to: String, subject: String, body: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(to)}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafeActivity(intent)
    }

    fun placeCall(phoneNumber: String): Result<String> {
        val clean = phoneNumber.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Phone number is empty"))
        val hasCallPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val ok = startSafeActivity(
            Intent(action, Uri.parse("tel:$clean")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return if (ok) {
            Result.success(if (hasCallPermission) "Calling $clean" else "Opened dialer for $clean")
        } else {
            Result.failure(IllegalStateException("No phone dialer app available on this device."))
        }
    }

    fun sendSms(phoneNumber: String, message: String): Result<String> {
        val clean = phoneNumber.trim()
        if (clean.isEmpty() || message.isBlank()) {
            return Result.failure(IllegalArgumentException("Phone number and message are required."))
        }
        val hasSmsPerm = ContextCompat.checkSelfPermission(
            context, Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasSmsPerm) {
            return try {
                val smsManager = context.getSystemService(SmsManager::class.java)
                smsManager.sendTextMessage(clean, null, message, null, null)
                Result.success("SMS sent to $clean")
            } catch (e: Exception) {
                openSmsComposer(clean, message)
            }
        }
        return openSmsComposer(clean, message)
    }

    private fun openSmsComposer(phone: String, message: String): Result<String> {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (startSafeActivity(intent)) {
            Result.success("Opened SMS composer for $phone")
        } else {
            Result.failure(IllegalStateException("No SMS app available on this device."))
        }
    }

    fun searchContacts(query: String): List<DeviceContact> {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return emptyList()

        val result = mutableListOf<DeviceContact>()
        val selection = if (query.isBlank()) null else "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = if (query.isBlank()) null else arrayOf("%${query.trim()}%")
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            selection,
            selectionArgs,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && result.size < 40) {
                val name = cursor.getString(nameIdx).orEmpty()
                val num = cursor.getString(numIdx).orEmpty()
                if (name.isNotBlank() && num.isNotBlank()) {
                    result.add(DeviceContact(name, num))
                }
            }
        }
        return result.distinctBy { it.name + it.phoneNumber }
    }

    fun getQuickLaunchableApps(): List<InstalledAppItem> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(mainIntent, 0)
        return resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            InstalledAppItem(
                label = info.loadLabel(pm).toString(),
                packageName = pkg
            )
        }.distinctBy { it.packageName }.sortedBy { it.label }.take(24)
    }

    fun launchApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafeActivity(intent)
    }

    fun getLastKnownCoords(): Pair<Double, Double>? {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            loc?.let { it.latitude to it.longitude }
        } catch (_: SecurityException) {
            null
        }
    }

    fun getPermissionsDashboard(): List<PermissionStatusItem> {
        val list = mutableListOf(
            PermissionStatusItem(
                Manifest.permission.RECORD_AUDIO,
                "Microphone",
                "Voice commands, Wake word & Voice Cloning Studio",
                isGranted(Manifest.permission.RECORD_AUDIO)
            ),
            PermissionStatusItem(
                Manifest.permission.CAMERA,
                "Camera & Flashlight",
                "Flashlight torch control & camera launch",
                isGranted(Manifest.permission.CAMERA)
            ),
            PermissionStatusItem(
                Manifest.permission.READ_CONTACTS,
                "Contacts",
                "Find contacts for calls, SMS & WhatsApp",
                isGranted(Manifest.permission.READ_CONTACTS)
            ),
            PermissionStatusItem(
                Manifest.permission.CALL_PHONE,
                "Phone Calls",
                "Direct calling after your confirmation",
                isGranted(Manifest.permission.CALL_PHONE)
            ),
            PermissionStatusItem(
                Manifest.permission.SEND_SMS,
                "SMS Messaging",
                "Send SMS directly after your confirmation",
                isGranted(Manifest.permission.SEND_SMS)
            ),
            PermissionStatusItem(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                "Approximate Location",
                "Local weather updates for your city",
                isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(
                PermissionStatusItem(
                    Manifest.permission.POST_NOTIFICATIONS,
                    "Notifications",
                    "Alarms, timers, and scheduled reminders",
                    isGranted(Manifest.permission.POST_NOTIFICATIONS)
                )
            )
        }
        return list
    }

    fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun startSafeActivity(intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
