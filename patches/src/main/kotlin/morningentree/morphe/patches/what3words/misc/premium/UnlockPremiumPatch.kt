package morningentree.morphe.patches.what3words.misc.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.smali.ExternalLabel
import morningentree.morphe.patches.what3words.shared.Constants

private const val FREE_PLAN = "FREE"
private const val PRO_PLAN = "PRO_ANNUAL"

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlocks premium. Server Side Features not Included",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        UpdatePlanInfoFingerprint.method.apply {
            val planType = parameterTypes.single().toString()
            val planFields = mutableClassDefBy(planType).staticFields.map { it.name }
            if (FREE_PLAN !in planFields || PRO_PLAN !in planFields) {
                throw PatchException("Plan enum has no $FREE_PLAN and $PRO_PLAN")
            }

            if (implementation!!.registerCount <= parameterTypes.size + 1) {
                throw PatchException(
                    "UpdatePlanInfo has no local register to use for the plan comparison",
                )
            }

            addInstructionsWithLabels(
                0,
                """
                    sget-object v0, $planType->$FREE_PLAN:$planType
                    if-ne p1, v0, :keep
                    sget-object p1, $planType->$PRO_PLAN:$planType
                """,
                ExternalLabel("keep", getInstruction(0)),
            )
        }
    }
}
