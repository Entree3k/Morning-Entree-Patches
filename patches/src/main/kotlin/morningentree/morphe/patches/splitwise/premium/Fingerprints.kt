package morningentree.morphe.patches.splitwise.premium

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

internal val PersonIsProFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/Person;",
    name = "isPro",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ImportedTransactionSourceOnboardingIsProUserFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/features/importedtransactions/ImportedTransactionSourceOnboardingScreen;",
    name = "isProUser",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PRIVATE, AccessFlags.FINAL),
)

internal val AccessFeatureFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/features/shared/views/FeatureAdViewModel;",
    name = "accessFeature",
    returnType = "V",
    parameters = listOf(
        "Ljava/lang/String;",
        "Ldev/enro/core/NavigationKey\$SupportsPush;",
    ),
    strings = listOf("featureName"),
)

internal val IsSimpleFeatureEnabledFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/features/shared/utils/FeatureAvailability;",
    name = "isSimpleFeatureEnabled",
    returnType = "Z",
    parameters = listOf("Ljava/lang/String;"),
    strings = listOf("name"),
)

internal val ReceiptScanningGetScanFabVisibleFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ReceiptScanningFeatureStatus;",
    name = "getScanFabVisible",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
)

internal val ReceiptScanningGetHasScanTechniquesFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ReceiptScanningFeatureStatus;",
    name = "getHasScanTechniques",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
)

internal val ReceiptScanningIsNativeScanFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ReceiptScanningFeatureStatus;",
    name = "isNativeScan",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
)

internal val ReceiptScanningIsServerScanFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ReceiptScanningFeatureStatus;",
    name = "isServerScan",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
)

internal val ReceiptScanningGetEnabledFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ReceiptScanningFeatureStatus;",
    name = "getEnabled",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ReceiptScanningGetVisibleFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ReceiptScanningFeatureStatus;",
    name = "getVisible",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ItemizationGetEnabledFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ItemizationFeatureStatus;",
    name = "getEnabled",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ItemizationGetVisibleFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ItemizationFeatureStatus;",
    name = "getVisible",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ProAccountCardGetVisibleFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ProAccountCardFeatureStatus;",
    name = "getVisible",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ProDuoSettingsUpsellGetVisibleFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ProDuoSettingsUpsellFeatureStatus;",
    name = "getVisible",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ProDuoCarouselGetVisibleFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ProDuoCarouselFeatureStatus;",
    name = "getVisible",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val ProDuoCarouselGetEnabledFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ProDuoCarouselFeatureStatus;",
    name = "getEnabled",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC),
)

internal val WebViewNavigationKeyIsProFeatureFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/features/shared/WebViewNavigationKey;",
    name = "isProFeature",
    returnType = "Z",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
)

internal val ProAccountCardGetProAdConfigurationFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ProAccountCardFeatureStatus;",
    name = "getProAdConfiguration",
    returnType = "Lcom/Splitwise/SplitwiseMobile/data/ProAccountCardFeatureStatus\$ProAdConfiguration;",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
)

internal val ProAccountCardGetProSubscriptionConfigurationFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/data/ProAccountCardFeatureStatus;",
    name = "getProSubscriptionConfiguration",
    returnType = "Lcom/Splitwise/SplitwiseMobile/data/ProAccountCardFeatureStatus\$ProSubscriptionConfiguration;",
    parameters = emptyList(),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
)

internal val GetAdFeatureFingerprint = Fingerprint(
    definingClass = "Lcom/Splitwise/SplitwiseMobile/features/shared/utils/FeatureAvailability;",
    name = "getAdFeature",
    returnType = "Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;",
    parameters = listOf("Ljava/lang/String;"),
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    strings = listOf("featureName"),
)
