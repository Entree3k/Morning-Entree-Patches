package morningentree.morphe.patches.droplert.premium

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall

/**
 * RevenueCatManager's CustomerInfo handler in Droplert 2.7.1 (`Lsl3;->j`, suspend).
 * It reads the `"premium"` entitlement, updates the PremiumStatus flow, and persists
 * isPremium/expiration through UserPreferencesRepository (`Les4;->u`).
 */
internal object RevenueCatStateRefreshFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Lcom/revenuecat/purchases/CustomerInfo;", "L"),
    strings = listOf("premium", "TRIAL"),
    filters = listOf(
        methodCall(
            definingClass = "Lcom/revenuecat/purchases/EntitlementInfos;",
            name = "get",
        ),
        methodCall(
            definingClass = "Lcom/revenuecat/purchases/EntitlementInfo;",
            name = "isActive",
        ),
        methodCall(
            definingClass = "Lcom/revenuecat/purchases/EntitlementInfo;",
            name = "getExpirationDate",
        ),
    ),
)
