package morningentree.morphe.patches.photok.pro

import app.morphe.patcher.Fingerprint

internal object ProFeaturesPurchasedFingerprint : Fingerprint(
    returnType = "Z",
    parameters = emptyList(),
    strings = listOf("purchases^isPro"),
)

internal object PurchaseServiceGetFingerprint : Fingerprint(
    custom = { method, classDef ->
        classDef.type == "Ldev/leonlatsch/photok/pro/purchases/PlayBillingPurchaseService;" &&
            method.name == "get" &&
            method.returnType == "Z" &&
            method.parameterTypes.isEmpty()
    },
)

internal object ObserveProFlowFingerprint : Fingerprint(
    custom = { method, classDef ->
        classDef.type == "Ldev/leonlatsch/photok/pro/purchases/PlayBillingPurchaseService\$observe\$2;" &&
            method.name == "invokeSuspend" &&
            method.returnType == "Ljava/lang/Object;"
    },
)

internal object RefreshProStatusFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
    strings = listOf("purchases^isPro"),
)

internal object DevSettingsOverrideHasProFingerprint : Fingerprint(
    returnType = "Z",
    parameters = emptyList(),
    strings = listOf("overrideHasPro"),
)
