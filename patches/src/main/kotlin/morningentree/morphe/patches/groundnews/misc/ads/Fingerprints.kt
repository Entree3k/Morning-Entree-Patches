package morningentree.morphe.patches.groundnews.misc.ads

import app.morphe.patcher.Fingerprint

internal object AdBlockerInitializerFingerprint : Fingerprint(
    definingClass = "Lcom/ground/source/web/AdBlocker;",
    name = "<clinit>",
    returnType = "V",
    parameters = emptyList(),
)
