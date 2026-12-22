package morningentree.morphe.patches.automate.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.automate.shared.Constants
import morningentree.morphe.util.returnEarly

/**
 * Unlock Automate (1.53.1+)
 *
 * Automate uses Google Play Billing via the premium manager. The result is cached in
 * AutomateService.Z1:I (was Y1:I in v1.51.1), with states:
 *  - 0 = initial / unknown
 *  - 1 = not premium
 *  - 3 = premium verified
 *
 * Patch 1: return true from the flow execution gate (removes the 30-statement limit).
 * Patch 2: force Z1 = 3 at the top of AutomateService.onQueryPremiumCompleted().
 * Patch 3: always call setPremiumPurchase() in MainFragment.onQueryPremiumCompleted().
 */
@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock Premium",
    description = "Removes the 30 running statement limit and unlocks Automate premium features.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        // Patch 1: always allow flow execution.
        AutomatePremiumGateFingerprint.method.returnEarly(true)

        // Patch 2: force premium state field Z1 = 3 (was Y1 in v1.51.1).
        AutomatePremiumQueryFingerprint.method.addInstructions(
            0,
            """
            const/4 v0, 0x3
            iput v0, p0, Lcom/llamalab/automate/AutomateService;->Z1:I
            """.trimIndent(),
        )

        // Patch 3: force settings UI to show "You got Premium".
        AutomateMainFragmentPremiumFingerprint.method.addInstructions(
            0,
            "invoke-direct {p0, p1}, Lcom/llamalab/automate/prefs/MainFragment;->setPremiumPurchase(Lcom/android/billingclient/api/Purchase;)V",
        )
    }
}
