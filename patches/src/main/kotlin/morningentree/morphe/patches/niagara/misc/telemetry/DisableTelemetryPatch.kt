package morningentree.morphe.patches.niagara.misc.telemetry

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import morningentree.morphe.patches.niagara.shared.Constants
import morningentree.morphe.util.returnEarly
import org.w3c.dom.Element

private val TELEMETRY_WORKERS = listOf(
    "Lbitpit/launcher/analytics/consent/GdprConsentSyncWorker;",
    "Lbitpit/launcher/analytics/RetentionEventsWorker;",
    "Lbitpit/launcher/analytics/singular/SingularFirstSessionReportWorker;",
    "Lbitpit/launcher/analytics/singular/SingularSessionReportWorker;",
    "Lbitpit/launcher/analytics/singular/SingularEventReportWorker;",
    "Lbitpit/launcher/usage/report/UsageReportUploadWorker;",
)

private val telemetryManifestPatch = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { doc ->
            val app = doc.getElementsByTagName("application").item(0) as Element
            for ((name, value) in mapOf(
                "firebase_analytics_collection_enabled" to "false",
                "firebase_analytics_collection_deactivated" to "true",
                "firebase_crashlytics_collection_enabled" to "false",
                "firebase_sessions_enabled" to "false",
                "google_analytics_adid_collection_enabled" to "false",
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
val disableTelemetryPatch = bytecodePatch(
    name = "Disable telemetry",
    description = "Disables analytics, tracking and crash reporting.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(telemetryManifestPatch)

    execute {
        val success = WorkResultSuccessToStringFingerprint.originalClassDef
        val result = mutableClassDefBy(
            success.superclass ?: throw PatchException("${success.type} has no superclass"),
        )
        val successFactory = result.methods.filter {
            AccessFlags.STATIC.isSet(it.accessFlags) && it.parameterTypes.isEmpty() && it.returnType == success.type
        }.singleOrNull() ?: throw PatchException("${result.type} has no single static success() factory")

        for (worker in TELEMETRY_WORKERS) {
            val doWorks = mutableClassDefBy(worker).methods.filter {
                !AccessFlags.STATIC.isSet(it.accessFlags) && it.name != "<init>" &&
                    it.parameterTypes.size == 1 && it.returnType == "Ljava/lang/Object;" &&
                    it.implementation != null
            }
            val doWork = doWorks.singleOrNull()
                ?: throw PatchException("Expected one doWork in $worker, found ${doWorks.map { it.name }}")
            doWork.addInstructions(
                0,
                """
                    invoke-static {}, ${result.type}->${successFactory.name}()${success.type}
                    move-result-object v0
                    return-object v0
                """.trimIndent(),
            )
        }

        val unit = KotlinUnitToStringFingerprint.originalClassDef.type
        SingularRequestFingerprint.method.apply {
            val unitFields = implementation!!.instructions
                .filter { it.opcode == Opcode.SGET_OBJECT }
                .mapNotNull { (it as ReferenceInstruction).reference as? FieldReference }
                .filter { it.definingClass == unit && it.type == unit }
                .map { "${it.definingClass}->${it.name}:${it.type}" }
                .distinct()
            val unitField = unitFields.singleOrNull()
                ?: throw PatchException("Expected one Unit field read in $definingClass->$name, found $unitFields")
            addInstructions(
                0,
                """
                    sget-object v0, $unitField
                    return-object v0
                """.trimIndent(),
            )
        }

        CrashlyticsEnableFingerprint.method.returnEarly()
    }
}
