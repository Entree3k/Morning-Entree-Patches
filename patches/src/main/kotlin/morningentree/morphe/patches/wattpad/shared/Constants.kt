package morningentree.morphe.patches.wattpad.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "Wattpad",
        packageName = "wp.wattpad",
        apkFileType = ApkFileType.APKS,
        appIconColor = 0xFF500A,
        signatures = setOf("012de45837d20561255a02bbc22334c1f681d01b366fe31bef418baf535903ef"),
        targets = listOf(
            AppTarget("11.45.0"),
        ),
    )
}
