package morningentree.morphe.patches.wattpad.ads

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import morningentree.morphe.patches.wattpad.shared.Constants

@Suppress("unused")
val hideAdsPatch = bytecodePatch(
    name = "Hide ads",
    description = "Hides ads",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        val matches = AdsFreeHourOverrideFingerprint.instructionMatches
        val adsFreeHourActive = matches[2]
        val register = adsFreeHourActive.getInstruction<OneRegisterInstruction>().registerA
        AdsFreeHourOverrideFingerprint.method.addInstruction(
            adsFreeHourActive.index + 1,
            "const/4 v$register, 0x1",
        )
    }
}
