package morningentree.morphe.patches.wattpad.misc.gms

import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.all.misc.gms.gmsCorePatch
import morningentree.morphe.patches.wattpad.shared.Constants

@Suppress("unused")
val gmsCoreSupportPatch = bytecodePatch(
    name = "GmsCore support",
    description = "Signs in through GmsCore instead of Google Play Services. " +
        "Requires GmsCore to be installed.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(gmsCorePatch)
}
