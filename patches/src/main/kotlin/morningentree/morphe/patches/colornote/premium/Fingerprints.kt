package morningentree.morphe.patches.colornote.premium

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import com.android.tools.smali.dexlib2.AccessFlags

// All obfuscated class/package paths are avoided. Anchors are:
//   - Named app classes with stable methods (ColorNote.c)
//   - Named billing datatype classes (@Keep, never renamed)
//   - Java/Android SDK methods (never obfuscated)
//   - Stable string literals from billing/account init code

// Locates the LicensePurchased class via its constructor's stable parameter.
// InAppPurchaseData is in a named @Keep package, so R8 cannot rename it.
private val LicensePurchasedClassFingerprint = Fingerprint(
    parameters = listOf(
        "L",  // obfuscated
        "Ljava/lang/String;",
        "J",
        "J",
        "J",
        "Lcom/socialnmobile/commons/inapppurchase/billing/datatypes/InAppPurchaseData;",
        "Ljava/lang/Integer;",
        "Ljava/lang/Integer;",
        "L",  // obfuscated
        "L",  // obfuscated
    ),
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
)

// LicensePurchased.i()Z - license validity check (root of the isPremium chain).
internal val IsPremiumFingerprint = Fingerprint(
    returnType = "Z",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = emptyList(),
    classFingerprint = LicensePurchasedClassFingerprint,
    filters = listOf(
        methodCall(
            definingClass = "Ljava/lang/System;",
            name = "currentTimeMillis",
        ),
    ),
)

// Locates the SubscriptionStatus class via stable log string + ColorNote.c(String) call.
private val SubscriptionStatusClassFingerprint = Fingerprint(
    filters = listOf(
        methodCall(
            definingClass = "Lcom/socialnmobile/colornote/ColorNote;",
            name = "c",
        ),
    ),
    strings = listOf("ActiveAccountTracker: lazy initialized with AccountDataLoader"),
)

// SubscriptionStatus.i()Z - isSubscribed().
// Covers the null-check short-circuit that bypasses the license check above.
internal val IsSubscribedFingerprint = Fingerprint(
    returnType = "Z",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = emptyList(),
    classFingerprint = SubscriptionStatusClassFingerprint,
)
