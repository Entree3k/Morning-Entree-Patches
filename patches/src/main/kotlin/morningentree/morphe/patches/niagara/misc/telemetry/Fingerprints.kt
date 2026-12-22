package morningentree.morphe.patches.niagara.misc.telemetry

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference

internal const val CRASHLYTICS_USER_ID_KEY = "bitpit.launcher.key.CRASHLYTICS_USER_ID"
private const val CRASHLYTICS_MISSING = "FirebaseCrashlytics component is not present."

internal object WorkResultSuccessToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    strings = listOf("Success {mOutputData="),
)

internal object KotlinUnitToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    strings = listOf("kotlin.Unit"),
)

internal object SingularRequestFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/String;", "L", "Lkotlinx/serialization/KSerializer;", "L"),
    strings = listOf("attribution"),
)

internal object CrashlyticsEnableFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(definingClass = "Ljava/util/UUID;", name = "randomUUID"),
        string(CRASHLYTICS_USER_ID_KEY),
        methodCall(definingClass = "Landroid/content/SharedPreferences\$Editor;", name = "putString"),
    ),
    custom = { _, classDef ->
        classDef.methods.any { method ->
            method.name == "<init>" && method.implementation?.instructions?.any {
                ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == CRASHLYTICS_MISSING
            } == true
        }
    },
)
