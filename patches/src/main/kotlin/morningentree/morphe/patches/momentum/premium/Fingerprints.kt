package morningentree.morphe.patches.momentum.premium

import app.morphe.patcher.Fingerprint

internal object IsPlusEntitlementFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("L"),
    strings = listOf("plus"),
)
