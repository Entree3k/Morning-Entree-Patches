package morningentree.morphe.patches.what3words.misc.map

import app.morphe.patcher.Fingerprint

internal object GetMapTypeFingerprint : Fingerprint(
    definingClass = "Lcom/what3words/preferences/AppPrefsManager;",
    name = "getMapType",
    returnType = "I",
    parameters = emptyList(),
)
