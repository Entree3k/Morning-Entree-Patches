package morningentree.morphe.patches.what3words.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "what3words",
        packageName = "com.what3words.android",
        apkFileType = ApkFileType.XAPK,
        appIconColor = 0x0A3049,
        signatures = setOf(
            "5a18dc1e9dc2d3f3c752555fe5ec840ee11d7ac236cfe2b4c8b24669caa63412",
        ),
        targets = listOf(
            AppTarget("5.11"),
        ),
    )
}
