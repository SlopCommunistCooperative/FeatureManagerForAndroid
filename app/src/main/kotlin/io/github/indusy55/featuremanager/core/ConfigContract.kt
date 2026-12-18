package io.github.indusy55.featuremanager.core

import android.content.pm.PackageManager
import androidx.annotation.StringRes
import io.github.indusy55.featuremanager.R

/**
 * Shared IPC contract between the module UI process ([io.github.indusy55.featuremanager.service.ConfigProvider]),
 * the broadcast receiver ([io.github.indusy55.featuremanager.service.LoadedReceiver]),
 * and the Xposed hook running inside target processes ([io.github.indusy55.featuremanager.xposed.FeatureManagerModule]).
 */
object ConfigContract {
    const val APP_ID = "io.github.indusy55.featuremanager"
    const val AUTHORITY = "$APP_ID.config"
    const val URI_STRING = "content://$AUTHORITY"

    const val METHOD_RESOLVE = "resolve"
    const val METHOD_PING = "ping"

    const val KEY_ADD = "add"
    const val KEY_REMOVE = "remove"
    const val KEY_VERSION = "version"
    const val KEY_Configured = "configured"
    const val KEY_ERROR = "error"

    /** Broadcast sent by hooked target process to notify settings UI that rules took effect. */
    const val ACTION_CONFIG_LOADED = "$APP_ID.CONFIG_LOADED"

    /** Broadcast sent by settings UI when rules change. */
    const val ACTION_CONFIG_CHANGED = "$APP_ID.CONFIG_CHANGED"

    const val EXTRA_PACKAGE = "pkg"
    const val EXTRA_PROCESS = "process"
    const val EXTRA_VERSION = "version"
    const val EXTRA_TIMESTAMP = "timestamp"
    const val EXTRA_ADDED_COUNT = "added_count"
    const val EXTRA_REMOVED_COUNT = "removed_count"
    const val EXTRA_FINGERPRINT = "fingerprint"

    private val PACKAGE_REGEX = Regex("^[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)+$")

    fun isValidPackageName(pkg: String?): Boolean {
        if (pkg.isNullOrBlank() || pkg.length > 255) return false
        return PACKAGE_REGEX.matches(pkg)
    }

    /** Stable identity of the actual rule content, independent of revision bumps. */
    fun fingerprint(add: Collection<String>, remove: Collection<String>): String {
        return add.sorted().joinToString(",") + "|" + remove.sorted().joinToString(",")
    }
}

enum class FeatureCategory(@param:StringRes val titleRes: Int) {
    CUSTOM(R.string.category_custom),
    FORM_FACTOR(R.string.category_form_factor),
    INPUT_DISPLAY(R.string.category_input_display),
    CONNECTIVITY(R.string.category_connectivity),
    MEDIA_CAMERA(R.string.category_media_camera),
    SENSORS_BIOMETRICS(R.string.category_sensors_biometrics),
    SYSTEM_SOFTWARE(R.string.category_system_software),
    DEVICE(R.string.category_device)
}

data class FeatureSpec(
    val name: String,
    @param:StringRes val labelRes: Int = 0,
    val labelText: String = "",
    val category: FeatureCategory,
    @param:StringRes val descriptionRes: Int = 0,
    val descriptionText: String = ""
)

object FeatureCatalog {
    // CommonChromeOS / ARC feature strings checked by apps for PC mode
    const val FEATURE_CHROME_ARC = "org.chromium.arc"
    const val FEATURE_CHROME_ARC_DEVICE_MGMT = "org.chromium.arc.device_management"
    const val FEATURE_GOOGLE_AT_HOME = "com.google.android.tv"
    const val FEATURE_DESKTOP_GMS = "com.google.desktop.gms"
    const val FEATURE_TELEVISION = "android.hardware.type.television"

    val KNOWN_FEATURES: List<FeatureSpec> = listOf(
        // Form factor / Variant (PC, TV, Watch, Automotive, Embedded)
        FeatureSpec(
            name = PackageManager.FEATURE_PC,
            labelRes = R.string.feat_pc_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_pc_desc
        ),
        FeatureSpec(
            name = FEATURE_CHROME_ARC,
            labelRes = R.string.feat_arc_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_arc_desc
        ),
        FeatureSpec(
            name = FEATURE_CHROME_ARC_DEVICE_MGMT,
            labelRes = R.string.feat_arc_device_mgmt_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_arc_device_mgmt_desc
        ),
        FeatureSpec(
            name = FEATURE_DESKTOP_GMS,
            labelRes = R.string.feat_desktop_gms_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_desktop_gms_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_LEANBACK,
            labelRes = R.string.feat_leanback_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_leanback_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_LEANBACK_ONLY,
            labelRes = R.string.feat_leanback_only_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_leanback_only_desc
        ),
        FeatureSpec(
            name = FEATURE_TELEVISION,
            labelRes = R.string.feat_television_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_television_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_LIVE_TV,
            labelRes = R.string.feat_live_tv_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_live_tv_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_AUTOMOTIVE,
            labelRes = R.string.feat_automotive_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_automotive_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_WATCH,
            labelRes = R.string.feat_watch_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_watch_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_EMBEDDED,
            labelRes = R.string.feat_embedded_label,
            category = FeatureCategory.FORM_FACTOR,
            descriptionRes = R.string.feat_embedded_desc
        ),

        // Input & Display / Window Management
        FeatureSpec(
            name = PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT,
            labelRes = R.string.feat_freeform_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_freeform_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_PICTURE_IN_PICTURE,
            labelRes = R.string.feat_pip_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_pip_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS,
            labelRes = R.string.feat_secondary_display_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_secondary_display_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_TOUCHSCREEN,
            labelRes = R.string.feat_touchscreen_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_touchscreen_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH,
            labelRes = R.string.feat_multitouch_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_multitouch_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH_DISTINCT,
            labelRes = R.string.feat_multitouch_distinct_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_multitouch_distinct_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH_JAZZHAND,
            labelRes = R.string.feat_jazzhand_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_jazzhand_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_FAKETOUCH,
            labelRes = R.string.feat_faketouch_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_faketouch_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_GAMEPAD,
            labelRes = R.string.feat_gamepad_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_gamepad_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_SCREEN_LANDSCAPE,
            labelRes = R.string.feat_landscape_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_landscape_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_SCREEN_PORTRAIT,
            labelRes = R.string.feat_portrait_label,
            category = FeatureCategory.INPUT_DISPLAY,
            descriptionRes = R.string.feat_portrait_desc
        ),

        // Connectivity
        FeatureSpec(
            name = PackageManager.FEATURE_TELEPHONY,
            labelRes = R.string.feat_telephony_label,
            category = FeatureCategory.CONNECTIVITY,
            descriptionRes = R.string.feat_telephony_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_WIFI,
            labelRes = R.string.feat_wifi_label,
            category = FeatureCategory.CONNECTIVITY,
            descriptionRes = R.string.feat_wifi_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_ETHERNET,
            labelRes = R.string.feat_ethernet_label,
            category = FeatureCategory.CONNECTIVITY,
            descriptionRes = R.string.feat_ethernet_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_BLUETOOTH,
            labelRes = R.string.feat_bluetooth_label,
            category = FeatureCategory.CONNECTIVITY,
            descriptionRes = R.string.feat_bluetooth_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_BLUETOOTH_LE,
            labelRes = R.string.feat_ble_label,
            category = FeatureCategory.CONNECTIVITY,
            descriptionRes = R.string.feat_ble_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_NFC,
            labelRes = R.string.feat_nfc_label,
            category = FeatureCategory.CONNECTIVITY,
            descriptionRes = R.string.feat_nfc_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_USB_HOST,
            labelRes = R.string.feat_usb_host_label,
            category = FeatureCategory.CONNECTIVITY,
            descriptionRes = R.string.feat_usb_host_desc
        ),

        // Media & Camera
        FeatureSpec(
            name = PackageManager.FEATURE_CAMERA_ANY,
            labelRes = R.string.feat_camera_any_label,
            category = FeatureCategory.MEDIA_CAMERA,
            descriptionRes = R.string.feat_camera_any_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_CAMERA,
            labelRes = R.string.feat_camera_label,
            category = FeatureCategory.MEDIA_CAMERA,
            descriptionRes = R.string.feat_camera_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_CAMERA_FRONT,
            labelRes = R.string.feat_camera_front_label,
            category = FeatureCategory.MEDIA_CAMERA,
            descriptionRes = R.string.feat_camera_front_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_MICROPHONE,
            labelRes = R.string.feat_microphone_label,
            category = FeatureCategory.MEDIA_CAMERA,
            descriptionRes = R.string.feat_microphone_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_AUDIO_OUTPUT,
            labelRes = R.string.feat_audio_output_label,
            category = FeatureCategory.MEDIA_CAMERA,
            descriptionRes = R.string.feat_audio_output_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_AUDIO_LOW_LATENCY,
            labelRes = R.string.feat_audio_low_latency_label,
            category = FeatureCategory.MEDIA_CAMERA,
            descriptionRes = R.string.feat_audio_low_latency_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_AUDIO_PRO,
            labelRes = R.string.feat_audio_pro_label,
            category = FeatureCategory.MEDIA_CAMERA,
            descriptionRes = R.string.feat_audio_pro_desc
        ),

        // Sensors & Biometrics
        FeatureSpec(
            name = PackageManager.FEATURE_FINGERPRINT,
            labelRes = R.string.feat_fingerprint_label,
            category = FeatureCategory.SENSORS_BIOMETRICS,
            descriptionRes = R.string.feat_fingerprint_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_FACE,
            labelRes = R.string.feat_face_label,
            category = FeatureCategory.SENSORS_BIOMETRICS,
            descriptionRes = R.string.feat_face_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_LOCATION_GPS,
            labelRes = R.string.feat_location_gps_label,
            category = FeatureCategory.SENSORS_BIOMETRICS,
            descriptionRes = R.string.feat_location_gps_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_SENSOR_ACCELEROMETER,
            labelRes = R.string.feat_accelerometer_label,
            category = FeatureCategory.SENSORS_BIOMETRICS,
            descriptionRes = R.string.feat_accelerometer_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_SENSOR_GYROSCOPE,
            labelRes = R.string.feat_gyroscope_label,
            category = FeatureCategory.SENSORS_BIOMETRICS,
            descriptionRes = R.string.feat_gyroscope_desc
        ),

        // System & Software
        FeatureSpec(
            name = PackageManager.FEATURE_WEBVIEW,
            labelRes = R.string.feat_webview_label,
            category = FeatureCategory.SYSTEM_SOFTWARE,
            descriptionRes = R.string.feat_webview_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_BACKUP,
            labelRes = R.string.feat_backup_label,
            category = FeatureCategory.SYSTEM_SOFTWARE,
            descriptionRes = R.string.feat_backup_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_PRINTING,
            labelRes = R.string.feat_printing_label,
            category = FeatureCategory.SYSTEM_SOFTWARE,
            descriptionRes = R.string.feat_printing_desc
        ),
        FeatureSpec(
            name = PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL,
            labelRes = R.string.feat_vulkan_label,
            category = FeatureCategory.SYSTEM_SOFTWARE,
            descriptionRes = R.string.feat_vulkan_desc
        )
    )

    private val BY_NAME: Map<String, FeatureSpec> = KNOWN_FEATURES.associateBy { it.name }

    fun findSpec(name: String): FeatureSpec? = BY_NAME[name]

    fun apiInfo(name: String): FeatureApiInfo? = FEATURE_API_METADATA[name]

    fun simplifyFeatureName(name: String): String {
        return name
            .removePrefix("android.hardware.")
            .removePrefix("android.software.")
            .removePrefix("com.google.android.")
    }
}
