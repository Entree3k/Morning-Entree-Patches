package morningentree.morphe.patches.what3words.misc.premium

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags

private const val MUTABLE_STATE_FLOW = "Lkotlinx/coroutines/flow/MutableStateFlow;"

internal object SubscriptionRepositoryFingerprint : Fingerprint(
    filters = listOf(string("Fetch subscription error")),
)

internal object UpdatePlanInfoFingerprint : Fingerprint(
    classFingerprint = SubscriptionRepositoryFingerprint,
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        string("planInfo"),
        methodCall(definingClass = MUTABLE_STATE_FLOW, name = "compareAndSet"),
    ),
    custom = { method, _ -> !AccessFlags.STATIC.isSet(method.accessFlags) },
)
