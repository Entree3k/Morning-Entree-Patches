package morningentree.morphe.patches.groundnews.misc.premium

import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.groundnews.shared.Constants
import morningentree.morphe.util.returnEarly

private const val UNLIMITED_FEATURE_LIMIT = -1
private const val VANTAGE_SUBSCRIPTION_STATUS = "vantage"

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlocks premium features.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        UserSubscriptionStatusFingerprint.method.returnEarly(VANTAGE_SUBSCRIPTION_STATUS)
        ServerSubscriptionStatusFingerprint.method.returnEarly(VANTAGE_SUBSCRIPTION_STATUS)
        PaidFeatureEnabledFingerprint.method.returnEarly(true)
        PaidFeatureLimitFingerprint.method.returnEarly(UNLIMITED_FEATURE_LIMIT)
        CoverageFilterLockedFingerprint.method.returnEarly(false)
    }
}
