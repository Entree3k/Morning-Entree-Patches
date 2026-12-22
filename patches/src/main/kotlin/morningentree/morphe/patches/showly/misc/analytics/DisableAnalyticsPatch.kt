package morningentree.morphe.patches.showly.misc.analytics

import app.morphe.patcher.extensions.InstructionExtensions.removeInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import morningentree.morphe.patches.showly.shared.Constants
import morningentree.morphe.util.returnEarly
import org.w3c.dom.Element

private val removedPermissions = setOf(
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_ADSERVICES_TOPICS",
    "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
    "android.permission.CHANGE_NETWORK_STATE",
)

private val analyticsManifestPatch = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { doc ->
            val app = doc.getElementsByTagName("application").item(0) as Element
            val metas = app.getElementsByTagName("meta-data")
            for ((name, value) in mapOf(
                "firebase_analytics_collection_enabled" to "false",
                "firebase_analytics_collection_deactivated" to "true",
                "firebase_crashlytics_collection_enabled" to "false",
                "firebase_sessions_enabled" to "false",
                "google_analytics_adid_collection_enabled" to "false",
                "google_analytics_ssaid_collection_enabled" to "false",
                "com.facebook.sdk.AutoLogAppEventsEnabled" to "false",
                "com.facebook.sdk.AdvertiserIDCollectionEnabled" to "false",
            )) {
                var existing: Element? = null
                for (i in 0 until metas.length) {
                    val m = metas.item(i) as? Element ?: continue
                    if (m.parentNode == app && m.getAttribute("android:name") == name) {
                        existing = m
                        break
                    }
                }
                val meta = existing ?: doc.createElement("meta-data").also {
                    it.setAttribute("android:name", name)
                    app.appendChild(it)
                }
                meta.removeAttribute("android:resource")
                meta.setAttribute("android:value", value)
            }

            val permissionTags = setOf("uses-permission", "uses-permission-sdk-23")
            val topLevel = doc.documentElement.childNodes
            val toRemove = mutableListOf<Element>()
            for (i in 0 until topLevel.length) {
                val el = topLevel.item(i) as? Element ?: continue
                if (el.tagName in permissionTags && el.getAttribute("android:name") in removedPermissions) {
                    toRemove += el
                }
            }
            toRemove.forEach { it.parentNode.removeChild(it) }
        }
    }
}

@Suppress("unused")
val disableAnalyticsPatch = bytecodePatch(
    name = "Disable analytics",
    description = "Stops Firebase Analytics, Crashlytics and Sessions, Play Billing diagnostics, " +
        "Qonversion crash reports and Facebook attribution, advertising ID and install referrer " +
        "collection, and Play Store update checks. Drops the permission to change network state.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(analyticsManifestPatch)

    execute {
        CrashlyticsCollectionEnabledFingerprint.method.returnEarly(false)
        QonversionCrashReporterFingerprint.method.returnEarly()
        QonversionFacebookAttributionFingerprint.method.returnEarly()
        QonversionKidsModeFingerprint.method.returnEarly(true)
        BillingLoggerSendFingerprint.method.returnEarly()
        InAppUpdateCreateFingerprint.method.returnEarly()
        InAppUpdateDestroyFingerprint.method.returnEarly()

        NetworkStatusStartFingerprint.apply {
            method.removeInstruction(instructionMatches.single().index)
        }
    }
}
