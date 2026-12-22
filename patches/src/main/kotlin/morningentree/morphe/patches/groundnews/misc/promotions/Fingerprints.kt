package morningentree.morphe.patches.groundnews.misc.promotions

import app.morphe.patcher.Fingerprint

internal object SubscriptionBannerVisibilityFingerprint : Fingerprint(
    definingClass = "Lvc/ucic/state/SubscriptionBannerState;",
    name = "isVisible",
    returnType = "Z",
    parameters = emptyList(),
)
