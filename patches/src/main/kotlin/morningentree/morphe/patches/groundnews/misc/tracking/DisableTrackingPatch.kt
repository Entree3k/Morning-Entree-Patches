package morningentree.morphe.patches.groundnews.misc.tracking

import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import morningentree.morphe.patches.groundnews.shared.Constants
import morningentree.morphe.util.returnEarly
import org.w3c.dom.Element

private val trackingManifestPatch = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { doc ->
            val app = doc.getElementsByTagName("application").item(0) as Element
            for ((name, value) in mapOf(
                "firebase_analytics_collection_enabled" to "false",
                "google_analytics_adid_collection_enabled" to "false",
                "google_analytics_ssaid_collection_enabled" to "false",
                "com.facebook.sdk.AutoLogAppEventsEnabled" to "false",
                "com.facebook.sdk.AdvertiserIDCollectionEnabled" to "false",
                "firebase_analytics_collection_deactivated" to "true",
                "firebase_crashlytics_collection_enabled" to "false",
                "firebase_sessions_enabled" to "false",
            )) {
                val metas = app.getElementsByTagName("meta-data")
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
        }
    }
}

@Suppress("unused")
val disableTrackingPatch = bytecodePatch(
    name = "Disable tracking",
    description = "Stops usage analytics and crash reporting.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(trackingManifestPatch)

    execute {
        AnalyticsOptOutFingerprints.forEach { it.method.returnEarly(true) }
        TelemetryFingerprints.forEach { it.method.returnEarly() }
        mutableClassDefBy("Lvc/ucic/logger/AmplitudeHelper;").methods
            .filter { it.name == "logEvent" && it.returnType == "V" }
            .forEach { it.returnEarly() }
    }
}
