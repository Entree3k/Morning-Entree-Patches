package morningentree.morphe.patches.groundnews.misc.promotions

import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.groundnews.shared.Constants
import morningentree.morphe.util.returnEarly

@Suppress("unused")
val removePromotionsPatch = bytecodePatch(
    name = "Remove promotions",
    description = "Removes subscription promotions from the main screen.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        SubscriptionBannerVisibilityFingerprint.method.returnEarly(false)
    }
}
