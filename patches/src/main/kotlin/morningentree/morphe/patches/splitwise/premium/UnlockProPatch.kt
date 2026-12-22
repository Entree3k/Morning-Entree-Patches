package morningentree.morphe.patches.splitwise.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.splitwise.shared.Constants
import morningentree.morphe.util.clearBody
import morningentree.morphe.util.returnEarly

@Suppress("unused")
val splitwiseUnlockProPatch = bytecodePatch(
    name = "Unlock Pro",
    description = "Unlocks Splitwise Pro",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        PersonIsProFingerprint.method.returnEarly(true)
        ImportedTransactionSourceOnboardingIsProUserFingerprint.method.returnEarly(true)

        AccessFeatureFingerprint.method.addInstructions(
            4,
            """
                invoke-direct {p0}, Lcom/Splitwise/SplitwiseMobile/features/shared/views/FeatureAdViewModel;->grantFeatureAccess()V
                return-void
            """.trimIndent(),
        )

        IsSimpleFeatureEnabledFingerprint.method.apply {
            clearBody()
            addInstructions(
                0,
                """
                    const-string v0, "admin"
                    invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                    move-result v0
                    if-nez v0, :block
                    const-string v0, "testing_tools"
                    invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                    move-result v0
                    if-nez v0, :block
                    const/4 v0, 0x1
                    return v0
                    :block
                    const/4 v0, 0x0
                    return v0
                """.trimIndent(),
            )
        }

        ProAccountCardGetProAdConfigurationFingerprint.method.returnEarly(null)
        ProAccountCardGetProSubscriptionConfigurationFingerprint.method.returnEarly(null)

        ReceiptScanningGetEnabledFingerprint.method.returnEarly(true)
        ReceiptScanningGetVisibleFingerprint.method.returnEarly(true)
        ReceiptScanningGetScanFabVisibleFingerprint.method.returnEarly(true)
        ReceiptScanningGetHasScanTechniquesFingerprint.method.returnEarly(true)
        ReceiptScanningIsNativeScanFingerprint.method.returnEarly(true)
        ReceiptScanningIsServerScanFingerprint.method.returnEarly(true)

        ItemizationGetEnabledFingerprint.method.returnEarly(true)
        ItemizationGetVisibleFingerprint.method.returnEarly(true)

        GetAdFeatureFingerprint.method.addInstructions(
            0,
            """
                const-string v0, "pro_root_screen_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_0
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_0
                const-string v0, "recent_activity_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_1
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_1
                const-string v0, "post_add_bill_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_2
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_2
                const-string v0, "pro_settings_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_3
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_3
            """.trimIndent(),
        )

        ProAccountCardGetVisibleFingerprint.method.returnEarly(false)

        ProDuoSettingsUpsellGetVisibleFingerprint.method.returnEarly(false)

        ProDuoCarouselGetVisibleFingerprint.method.returnEarly(false)
        ProDuoCarouselGetEnabledFingerprint.method.returnEarly(false)

        WebViewNavigationKeyIsProFeatureFingerprint.method.returnEarly(false)
    }
}
