package com.example.device

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLEncoder
import java.util.Locale

private const val TAG = "SonaDeviceActions"

sealed interface DeviceActionOutcome {
    data class Handled(
        val spokenConfirmation: String,
        val actionBadge: String
    ) : DeviceActionOutcome

    data object NotADeviceCommand : DeviceActionOutcome
}

class SonaDeviceActionController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private var torchCameraId: String? = null

    init {
        discoverTorchCamera()
        registerTorchCallback()
    }

    private fun discoverTorchCamera() {
        val manager = cameraManager ?: return
        runCatching {
            torchCameraId = manager.cameraIdList.firstOrNull { id ->
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.onFailure {
            Log.w(TAG, "Unable to inspect camera flash units", it)
        }
    }

    private fun registerTorchCallback() {
        val manager = cameraManager ?: return
        runCatching {
            manager.registerTorchCallback(
                object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        if (cameraId == torchCameraId || torchCameraId == null) {
                            _isTorchOn.value = enabled
                        }
                    }

                    override fun onTorchModeUnavailable(cameraId: String) {
                        if (cameraId == torchCameraId) {
                            _isTorchOn.value = false
                        }
                    }
                },
                Handler(Looper.getMainLooper())
            )
        }
    }

    fun setTorch(enable: Boolean): Pair<Boolean, String> {
        val manager = cameraManager
        if (torchCameraId == null) {
            discoverTorchCamera()
        }
        val camId = torchCameraId
        if (manager == null || camId == null) {
            return false to "Camera flashlight is unavailable on this device."
        }
        return try {
            manager.setTorchMode(camId, enable)
            _isTorchOn.value = enable
            true to if (enable) "Torch is now ON." else "Torch is now OFF."
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle torch", e)
            false to "Unable to toggle flashlight: ${e.localizedMessage ?: "hardware busy"}."
        }
    }

    fun toggleTorch(): Pair<Boolean, String> = setTorch(!_isTorchOn.value)

    fun openYouTube(query: String? = null): String {
        val cleanQuery = query?.trim().orEmpty()
        if (cleanQuery.isNotEmpty()) {
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            val searchIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=$encoded")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            // Prefer YouTube app if installed
            val ytPkg = "com.google.android.youtube"
            if (isPackageInstalled(ytPkg)) {
                searchIntent.setPackage(ytPkg)
            }
            return if (launchIntentSafely(searchIntent)) {
                "Opening YouTube for \"$cleanQuery\"."
            } else {
                "Could not launch YouTube."
            }
        }

        val appIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        if (appIntent != null && launchIntentSafely(appIntent)) {
            return "Opening YouTube."
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchIntentSafely(webIntent)) "Opening YouTube in browser." else "Could not open YouTube."
    }

    fun openInstagram(): String {
        val appIntent = context.packageManager.getLaunchIntentForPackage("com.instagram.android")
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        if (appIntent != null && launchIntentSafely(appIntent)) {
            return "Opening Instagram."
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchIntentSafely(webIntent)) "Opening Instagram in browser." else "Could not open Instagram."
    }

    fun openWhatsApp(phoneDigits: String? = null): String {
        val digits = phoneDigits?.filter { it.isDigit() || it == '+' }.orEmpty()
        if (digits.length >= 7) {
            val waIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/${digits.removePrefix("+")}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntentSafely(waIntent)) {
                return "Opening WhatsApp chat for $digits."
            }
        }
        val pkg = when {
            isPackageInstalled("com.whatsapp") -> "com.whatsapp"
            isPackageInstalled("com.whatsapp.w4b") -> "com.whatsapp.w4b"
            else -> null
        }
        if (pkg != null) {
            val appIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (appIntent != null && launchIntentSafely(appIntent)) {
                return "Opening WhatsApp."
            }
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://web.whatsapp.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchIntentSafely(webIntent)) "Opening WhatsApp." else "Could not open WhatsApp."
    }

    fun openPhoneDialer(phoneNumber: String? = null): String {
        val digits = phoneNumber?.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }.orEmpty()
        val uri = if (digits.isNotEmpty()) Uri.parse("tel:$digits") else Uri.parse("tel:")
        val dialIntent = Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchIntentSafely(dialIntent)) {
            if (digits.isNotEmpty()) "Opening phone dialer for $digits." else "Opening phone dialer."
        } else {
            "Phone dialer is unavailable on this device."
        }
    }

    fun openGoogleSearch(query: String? = null): String {
        val clean = query?.trim().orEmpty()
        val url = if (clean.isNotEmpty()) {
            "https://www.google.com/search?q=${URLEncoder.encode(clean, "UTF-8")}"
        } else {
            "https://www.google.com"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchIntentSafely(intent)) {
            if (clean.isNotEmpty()) "Google par \"$clean\" search kar rahi hoon." else "Opening Google Search."
        } else {
            "Could not open Google Search."
        }
    }

    fun openCamera(): String {
        val camIntent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchIntentSafely(camIntent)) {
            "Opening Camera."
        } else {
            "Camera app is unavailable on this device."
        }
    }

    fun tryHandleVoiceCommand(rawInput: String): DeviceActionOutcome {
        val trimmed = rawInput.trim()
        val lower = trimmed.lowercase(Locale.ROOT)

        // 1. Torch ON / OFF (English + Hinglish/Hindi)
        val mentionsTorch = lower.contains("torch") || lower.contains("flashlight") ||
            lower.contains("flash light") || lower.contains("light")
        if (mentionsTorch) {
            val turnOn = lower.contains(" on") || lower.endsWith("on") ||
                lower.contains("chalu") || lower.contains("jalao") || lower.contains("start")
            val turnOff = lower.contains(" off") || lower.endsWith("off") ||
                lower.contains("band") || lower.contains("bujhao") || lower.contains("stop")
            if (turnOn && !turnOff) {
                val (_, msg) = setTorch(true)
                return DeviceActionOutcome.Handled(msg, "Device Action • Torch ON")
            }
            if (turnOff && !turnOn) {
                val (_, msg) = setTorch(false)
                return DeviceActionOutcome.Handled(msg, "Device Action • Torch OFF")
            }
            if (lower.contains("toggle") || lower.trim() in listOf("torch", "flashlight")) {
                val (_, msg) = toggleTorch()
                return DeviceActionOutcome.Handled(msg, "Device Action • Torch")
            }
        }

        // 2. YouTube
        if (lower.contains("youtube") || lower.contains("you tube")) {
            val query = extractYouTubeSearchQuery(trimmed)
            val msg = openYouTube(query)
            return DeviceActionOutcome.Handled(msg, "Voice Launch • YouTube")
        }

        // 3. Google Search
        if (lower.contains("google") || lower.startsWith("search google")) {
            val cleaned = trimmed
                .replace(Regex("""(?i)\b(open|kholo|google|search|karo|par|pe|for)\b"""), "")
                .trim()
            val msg = openGoogleSearch(cleaned.ifEmpty { null })
            return DeviceActionOutcome.Handled(msg, "Voice Launch • Google")
        }

        // 4. Camera
        if (lower.contains("camera") &&
            (lower.contains("open") || lower.contains("khol") || lower.contains("chalu") || lower.contains("start") || lower == "camera")
        ) {
            val msg = openCamera()
            return DeviceActionOutcome.Handled(msg, "Voice Launch • Camera")
        }

        // 5. Instagram
        if (lower.contains("instagram") || lower.contains("insta ")) {
            if (lower.contains("open") || lower.contains("khol") || lower.contains("chalu") ||
                lower.contains("launch") || lower.contains("start") || lower == "instagram" || lower == "insta"
            ) {
                val msg = openInstagram()
                return DeviceActionOutcome.Handled(msg, "Voice Launch • Instagram")
            }
        }

        // 6. WhatsApp & WhatsApp Quick Message
        if (lower.contains("whatsapp") || lower.contains("whats app")) {
            val digits = Regex("""\+?\d[\d\s-]{5,}""").find(trimmed)?.value
            val msg = if (digits == null && (lower.contains("message") || lower.contains("bhejo"))) {
                val waIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/?text=${URLEncoder.encode("Hi from King Queen Sona AI", "UTF-8")}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                if (launchIntentSafely(waIntent)) "WhatsApp quick message open kar rahi hoon." else openWhatsApp(null)
            } else {
                openWhatsApp(digits)
            }
            return DeviceActionOutcome.Handled(msg, "Voice Launch • WhatsApp")
        }

        // 7. Phone Call / Dialer
        val isCallCommand = lower.startsWith("call ") || lower.startsWith("dial ") ||
            lower.contains("phone call") || lower.contains("call karo") ||
            lower.contains("call lagao") || lower == "call"
        if (isCallCommand) {
            val digits = Regex("""\+?\d[\d\s-]{3,}""").find(trimmed)?.value
            val msg = openPhoneDialer(digits)
            return DeviceActionOutcome.Handled(msg, "Voice Launch • Phone Call")
        }

        return DeviceActionOutcome.NotADeviceCommand
    }

    private fun extractYouTubeSearchQuery(raw: String): String? {
        val patterns = listOf(
            Regex("""(?i)(?:play|search|watch|find)\s+(.+?)\s+(?:on|in)\s+you\s?tube"""),
            Regex("""(?i)you\s?tube\s+(?:pe|par|mein|me)\s+(.+?)\s+(?:chalao|search|dekho|kholo)"""),
            Regex("""(?i)(?:search|play)\s+you\s?tube\s+(?:for\s+)?(.+)""")
        )
        for (regex in patterns) {
            val match = regex.find(raw)
            if (match != null && match.groupValues.size > 1) {
                val q = match.groupValues[1].trim()
                if (q.isNotEmpty()) return q
            }
        }
        return null
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    private fun launchIntentSafely(intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start activity for intent: $intent", e)
            false
        }
    }
}
