package morningentree.morphe.patches.niagara.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import morningentree.morphe.patches.niagara.shared.Constants

@Suppress("unused")
val enablePremiumPatch = bytecodePatch(
    name = "Enable Premium",
    description = "Unlocks Niagara Pro",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        val flagsTypes = AccountJwtParseFingerprint.method.implementation!!.instructions
            .mapNotNull { (it as? ReferenceInstruction)?.reference as? MethodReference }
            .filter {
                it.name == "<init>" && it.parameterTypes.map(CharSequence::toString) == listOf("Z", "Z", "Z")
            }
            .map { it.definingClass }
            .distinct()
        if (flagsTypes.size != 1) {
            throw PatchException("expected one (Z,Z,Z) constructor call in the JWT parse, found $flagsTypes")
        }
        val flagsType = flagsTypes.single()
        val flags = mutableClassDefBy(flagsType)

        val fields = flags.fields.toList()
        if (fields.size != 3 || fields.any { it.type != "Z" }) {
            throw PatchException(
                "$flagsType is not the three-boolean account state: " +
                    fields.joinToString { "${it.name}:${it.type}" },
            )
        }
        if (flags.methods.none {
                it.name == "equals" && it.returnType == "Z" &&
                    it.parameterTypes.map(CharSequence::toString) == listOf("Ljava/lang/Object;")
            }
        ) {
            throw PatchException("$flagsType has no equals(Object)Z; not a data-class state")
        }
        val constructors = flags.methods.filter {
            it.name == "<init>" &&
                it.parameterTypes.map(CharSequence::toString) == listOf("Z", "Z", "Z") &&
                it.implementation != null
        }
        if (constructors.size != 1) {
            throw PatchException(
                "expected one (Z,Z,Z) constructor in $flagsType, found ${constructors.map { it.name }}",
            )
        }

        constructors.single().addInstructions(
            0,
            """
                const/4 p1, 0x1
                const/4 p2, 0x1
            """.trimIndent(),
        )
    }
}

// Ported from heval99/Heval-Morphe-Patches (GPL-3.0).
// https://github.com/heval99/Heval-Morphe-Patches
// Copyright (C) 2026 heval99 and contributors
// Modified by Entree3k for Morning Entree Patches, December 2026.
