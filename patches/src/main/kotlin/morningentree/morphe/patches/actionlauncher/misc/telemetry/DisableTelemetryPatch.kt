package morningentree.morphe.patches.actionlauncher.misc.telemetry

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import morningentree.morphe.patches.actionlauncher.shared.Constants
import morningentree.morphe.util.returnEarly
import org.w3c.dom.Element

private const val CRASHLYTICS = "Lcom/google/firebase/crashlytics/FirebaseCrashlytics;"

/** Crashlytics, Sessions and the advertising ID through the manifest switches. */
private val disableTelemetryManifestPatch = resourcePatch {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        document("AndroidManifest.xml").use { doc ->
            val applications = doc.getElementsByTagName("application")
            if (applications.length == 0) throw PatchException("AndroidManifest.xml has no <application>")
            val application = applications.item(0) as Element

            val existing = buildMap {
                val metas = application.getElementsByTagName("meta-data")
                for (i in 0 until metas.length) {
                    val meta = metas.item(i) as? Element ?: continue
                    if (meta.parentNode != application) continue
                    put(meta.getAttribute("android:name"), meta)
                }
            }

            for ((name, value) in mapOf(
                "firebase_crashlytics_collection_enabled" to "false",
                "firebase_analytics_collection_enabled" to "false",
                "firebase_analytics_collection_deactivated" to "true",
                "firebase_sessions_enabled" to "false",
                "google_analytics_adid_collection_enabled" to "false",
            )) {
                val meta = existing[name] ?: doc.createElement("meta-data").also {
                    it.setAttribute("android:name", name)
                    application.appendChild(it)
                }
                meta.setAttribute("android:value", value)
            }
        }
    }
}

// Ported from heval99/Heval-Morphe-Patches (GPL-3.0).
// https://github.com/heval99/Heval-Morphe-Patches
// Copyright (C) 2026 heval99 and contributors
// Modified by Entree3k for Morning Entree Patches, December 2026.

@Suppress("unused")
val disableTelemetryPatch = bytecodePatch(
    name = "Disable telemetry",
    description = "Disables crash reporting.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(disableTelemetryManifestPatch)

    execute {
        val crashlytics = mutableClassDefBy(CRASHLYTICS)
        val calls = listOf(
            "log" to listOf("Ljava/lang/String;"),
            "recordException" to listOf("Ljava/lang/Throwable;"),
        )
        calls.forEach { (name, parameters) ->
            val method = crashlytics.methods.singleOrNull {
                it.name == name && it.returnType == "V" && it.implementation != null &&
                    it.parameterTypes.map(CharSequence::toString) == parameters
            } ?: throw PatchException("$CRASHLYTICS->$name$parameters not found")
            method.returnEarly()
        }
    }
}
