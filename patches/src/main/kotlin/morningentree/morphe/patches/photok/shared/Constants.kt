package morningentree.morphe.patches.photok.shared

import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "Photok",
        packageName = "dev.leonlatsch.photok",
        appIconColor = 0x3F51B5,
        targets = listOf(AppTarget("3.11.0")),
    )
}
