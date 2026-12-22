package morningentree.morphe.patches.symfonium.misc.premium

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.anyInstruction
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction

internal object LicenseKeyCheckFingerprint : Fingerprint(
    strings = listOf("S2V5Q2hlY2s="),
)

internal object IsLicensedFingerprint : Fingerprint(
    classFingerprint = LicenseKeyCheckFingerprint,
    returnType = "Z",
    parameters = emptyList(),
    filters = listOf(
        anyInstruction(
            opcode(Opcode.CONST_WIDE_16),
            opcode(Opcode.CONST_WIDE_32),
            opcode(Opcode.CONST_WIDE),
        ),
        opcode(Opcode.CMP_LONG, MatchAfterImmediately()),
    ),
)

internal object LicenseStateWriterFingerprint : Fingerprint(
    classFingerprint = LicenseKeyCheckFingerprint,
    returnType = "V",
    parameters = listOf("J"),
)

internal object TrialExpiryTextFingerprint : Fingerprint(
    classFingerprint = LicenseKeyCheckFingerprint,
    strings = listOf("Probably soon"),
)

internal object NativeVerdictHandlerFingerprint : Fingerprint(
    definingClass = "Lapp/symfonik/init/HandlerInitializable\$handler\$1;",
    name = "init",
)

internal object TrialAvailabilityFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("I", "Z", "Z"),
    custom = { method, _ ->
        val instructions = method.implementation?.instructions?.toList().orEmpty()
        val literals = instructions
            .mapNotNull { (it as? NarrowLiteralInstruction)?.narrowLiteral }
            .toSet()
        instructions.size <= 20 && 0x2e in literals && 0x3e in literals
    },
)

internal object WelcomeTrialActionFingerprint : Fingerprint(
    strings = listOf("trial.ok"),
)
