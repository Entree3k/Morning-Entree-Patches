package morningentree.morphe.patches.showly.misc.premium

import app.morphe.patcher.Fingerprint
import morningentree.morphe.patches.shared.misc.resource.ResourceType
import morningentree.morphe.patches.shared.misc.resource.resourceLiteral

private const val QONVERSION_INTERNAL = "Lcom/qonversion/android/sdk/internal/QonversionInternal;"

internal object PremiumRepoConstructorFingerprint : Fingerprint(
    strings = listOf("KEY_PREMIUM"),
)

internal object QonversionCheckEntitlementsFingerprint : Fingerprint(
    definingClass = QONVERSION_INTERNAL,
    name = "checkEntitlements",
)

internal object TraktLoginPaywallNavigationFingerprint : Fingerprint(
    filters = listOf(
        resourceLiteral(ResourceType.ID, "actionTraktLoginToPaywall"),
    ),
)

internal object TraktUserVipFingerprint : Fingerprint(
    definingClass = "Lcom/michaldrabik/data_remote/trakt/model/User;",
    name = "getVip",
)
