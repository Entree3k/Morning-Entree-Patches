package morningentree.morphe.patches.symfonium.misc.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import morningentree.morphe.patches.symfonium.shared.Constants
import morningentree.morphe.util.getReference
import morningentree.morphe.util.returnEarly
import java.util.logging.Logger

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlocks premium",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        val logger = Logger.getLogger(this::class.java.name)

        val isLicensedMethod = IsLicensedFingerprint.method
        val isLicensedType = isLicensedMethod.definingClass

        val licensedState = IsLicensedFingerprint.instructionMatches.first()
            .getInstruction<WideLiteralInstruction>()
            .wideLiteral

        LicenseStateWriterFingerprint.method
            .addInstructions(0, "const-wide p1, ${licensedState}L")

        LicenseKeyCheckFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
                return-object v0
            """.trimIndent(),
        )

        TrialExpiryTextFingerprint.method.returnEarly(null)

        NativeVerdictHandlerFingerprint.method.returnEarly()

        var managerType: String? = null
        classDefForEach { classDef ->
            if (classDef.type == isLicensedType || managerType != null) return@classDefForEach
            val callsIsLicensed = classDef.methods.any { method ->
                method.implementation?.instructions?.any { instruction ->
                    val reference = instruction.getReference<MethodReference>()
                    reference != null &&
                        reference.definingClass == isLicensedType &&
                        reference.name == "o" &&
                        reference.parameterTypes.isEmpty() &&
                        reference.returnType == "Z"
                } == true
            }
            if (callsIsLicensed) managerType = classDef.type
        }
        val managerClassType = managerType
            ?: throw PatchException("Symfonium: license manager class not found")

        isLicensedMethod.returnEarly(true)

        var betaFlagPatched = false
        classDefForEach { classDef ->
            if (classDef.type != managerClassType || betaFlagPatched) return@classDefForEach
            val constructor = mutableClassDefBy(classDef).methods.firstOrNull { it.name == "<init>" }
                ?: return@classDefForEach
            val instructions = constructor.instructionsOrNull?.toList() ?: return@classDefForEach
            val booleanStores = instructions.withIndex()
                .filter { it.value.opcode == Opcode.IPUT_BOOLEAN }
            if (booleanStores.size == 1) {
                val index = booleanStores.single().index
                val register = (instructions[index] as TwoRegisterInstruction).registerA
                val constOpcode = if (register < 16) "const/4" else "const/16"
                constructor.addInstruction(index, "$constOpcode v$register, 0x0")
                betaFlagPatched = true
            }
        }
        if (!betaFlagPatched) {
            throw PatchException("Symfonium: beta flag in license manager constructor not found")
        }

        TrialAvailabilityFingerprint.method.returnEarly(true)

        val welcomeAction = WelcomeTrialActionFingerprint.method
        val welcomeInstructions = welcomeAction.instructionsOrNull?.toList()
            ?: throw PatchException("Symfonium: welcome trial action has no instructions")
        val licenseTypeGuardIndex = welcomeInstructions.indices.firstOrNull { index ->
            val instruction = welcomeInstructions[index]
            instruction.opcode == Opcode.CONST_16 &&
                (instruction as? NarrowLiteralInstruction)?.narrowLiteral == 0x2e &&
                welcomeInstructions.getOrNull(index + 1)?.opcode == Opcode.IF_NE
        } ?: throw PatchException("Symfonium: welcome trial license type guard not found")
        val comparedRegister =
            (welcomeInstructions[licenseTypeGuardIndex + 1] as TwoRegisterInstruction).registerA
        welcomeAction.addInstruction(
            licenseTypeGuardIndex + 1,
            "const/16 v$comparedRegister, 0x2e",
        )

        logger.info("Symfonium: premium unlocked; trial and beta expiration checks neutralized.")
    }
}
