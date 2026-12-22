package morningentree.morphe.patches.wattpad.misc.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.wattpad.shared.Constants

private const val PREMIUM_PLUS_TIER = 60

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlocks Premium+. Paid stories still cost coins",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        val subscriptionStatusType =
            SubscriptionStatusToStringFingerprint.originalClassDef.type
        constructorFingerprint(
            subscriptionStatusType,
            "Z", "I", "Ljava/lang/String;", "Ljava/lang/String;", "Ljava/lang/String;", "Z",
        ).method.addInstructions(
            0,
            """
                const/16 p2, $PREMIUM_PLUS_TIER
                const-string p3, "normal"
                const/4 p6, 0x0
            """.trimIndent(),
        )

        val headerSectionType = HeaderSectionToStringFingerprint.originalClassDef.type
        constructorFingerprint(
            headerSectionType,
            "Ljava/lang/String;", "Z", "Ljava/lang/String;", "Ljava/lang/String;",
        ).method.addInstructions(0, "const/4 p3, 0x0")
    }
}
