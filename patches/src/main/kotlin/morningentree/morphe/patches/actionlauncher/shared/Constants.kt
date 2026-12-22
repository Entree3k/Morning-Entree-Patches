package morningentree.morphe.patches.actionlauncher.shared

import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "Action Launcher",
        packageName = "com.actionlauncher.playstore",
        appIconColor = 0x3DDC84,
        targets = listOf(
            AppTarget(null),
        ),
    )
}
