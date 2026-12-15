package morningentree.morphe.patches.smartlauncher.pro

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.opcode
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

// The PurchasableItems holder's static initializer: "unlockpro" first, then the "lifetime"
// item built and stored. The SPUT_OBJECT at instructionMatches[2] names the lifetime item field.
internal object PurchaseItemsCtor : Fingerprint(
    accessFlags = listOf(AccessFlags.STATIC, AccessFlags.CONSTRUCTOR),
    strings = listOf("unlockpro"),
    filters = listOf(
        string("lifetime"),
        opcode(Opcode.INVOKE_DIRECT_RANGE),
        opcode(Opcode.SPUT_OBJECT),
        opcode(Opcode.NEW_INSTANCE),
    ),
)

internal object HasChangedIntentFingerprint : Fingerprint(
    classFingerprint = PurchaseItemsCtor,
    strings = listOf("ginlemon.action.hasPremiumAccessChanged"),
)

internal object PurchasableItemSetFingerprint : Fingerprint(
    parameters = listOf("Landroid/content/Context;", "Z"),
    returnType = "V",
)

internal object PurchasableItemGetFingerprint : Fingerprint(
    parameters = listOf(),
    returnType = "Z",
)

// Play Billing returns no purchases for a sideloaded app; this refresh treats the empty list
// as authoritative and revokes the local licence. Its last boolean is the revoke flag.
// 2026-11-30 (6.6 build 029): the first parameter is an R8-renamed class (Lk19; in 026, La79; in
// 029), so it is matched as any object; the method reads the "billing_legacy_grants" preferences,
// which pins it to the refresh (the only (L, ArrayList, Z, App)V in 029).
internal object LicenseRefreshFingerprint : Fingerprint(
    parameters = listOf(
        "L",
        "Ljava/util/ArrayList;",
        "Z",
        "Lginlemon/flower/App;",
    ),
    returnType = "V",
    strings = listOf("billing_legacy_grants"),
)

internal object GetAppFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf(),
    returnType = "Lginlemon/flower/App;",
)
