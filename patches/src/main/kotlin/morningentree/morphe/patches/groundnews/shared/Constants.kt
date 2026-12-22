package morningentree.morphe.patches.groundnews.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "Ground News",
        packageName = "com.checkitt",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x111111,
        signatures = setOf("2d064f962bf658ca5a445219e9fb3e1afbc4fcf9592148d011f8b638ec9e6507"),
        targets = listOf(
            AppTarget("5.3.0"),
        ),
    )
}
