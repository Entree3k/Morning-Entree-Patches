package morningentree.morphe.patches.flud.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "Flud",
        packageName = "com.delphicoder.flud",
        apkFileType = ApkFileType.XAPK,
        appIconColor = 0xF16522,
        targets = listOf(
            AppTarget("2.2.2"),
        ),
    )
}
