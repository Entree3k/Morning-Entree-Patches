package morningentree.morphe.patches.jefit.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "JEFIT",
        packageName = "je.fit",
        apkFileType = ApkFileType.XAPK,
        appIconColor = 0x0B6FB8,
        targets = listOf(
            AppTarget("17.6.0"),
        ),
    )
}
