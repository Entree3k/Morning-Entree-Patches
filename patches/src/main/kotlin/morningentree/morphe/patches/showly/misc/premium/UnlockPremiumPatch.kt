package morningentree.morphe.patches.showly.misc.premium

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import morningentree.morphe.patches.all.detection.signature.pms.spoofSignatureVerificationPatch
import morningentree.morphe.patches.shared.misc.resource.ResourceType
import morningentree.morphe.patches.shared.misc.resource.getResourceId
import morningentree.morphe.patches.shared.misc.resource.resourceMappingPatch
import morningentree.morphe.patches.showly.shared.Constants
import morningentree.morphe.util.returnEarly

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlock premium",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(spoofSignatureVerificationPatch, resourceMappingPatch)

    execute {
        PremiumRepoConstructorFingerprint.originalClassDef.let { classDef ->
            mutableClassDefBy(classDef.type).methods
                .single { it.returnType == "Z" && it.parameterTypes.isEmpty() }
                .returnEarly(true)
        }

        QonversionCheckEntitlementsFingerprint.method.returnEarly()

        TraktUserVipFingerprint.method.returnEarly(true)

        TraktLoginPaywallNavigationFingerprint.apply {
            val actionIdLiteral = instructionMatches.first()
            val actionIdConstIndex = actionIdLiteral.index
            val actionIdRegister = method.getInstruction<OneRegisterInstruction>(actionIdConstIndex).registerA
            val actionId = getResourceId(ResourceType.ID, "actionNavigateProgressFragment")

            method.replaceInstruction(
                actionIdConstIndex,
                "const v$actionIdRegister, 0x${actionId.toString(16)}",
            )
        }
    }
}
