package morningentree.morphe.patches.smartlauncher.pro

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21c
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import morningentree.morphe.patches.smartlauncher.misc.signature.disableSignatureCheckPatch
import morningentree.morphe.patches.smartlauncher.shared.Constants
import morningentree.morphe.util.getReference

private fun FieldReference.descriptor() = "$definingClass->$name:$type"
private fun Method.descriptor() =
    "$definingClass->$name(${parameterTypes.joinToString("")})$returnType"

/**
 * Smart Launcher keeps its Pro state in the PurchasableItems holder: one local boolean per
 * product ("unlockpro", "lifetime", ...). At the end of the holder's static initializer the
 * lifetime item is set to true through its own setter and the
 * "ginlemon.action.hasPremiumAccessChanged" broadcast is fired, so every consumer (feature
 * gates, the licence provider used by other apps, the widgets) sees a consistent Pro state.
 *
 * Play Billing then refreshes the licence: for a sideloaded build it returns no purchases and
 * the refresh revokes the local licence, clearing Pro again. The refresh's revoke flag is
 * forced to false, so the state set above survives. The purchase flow itself is untouched.
 */
@Suppress("unused")
val enableProPatch = bytecodePatch(
    name = "Enable Pro",
    description = "Enables Pro features.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    // The app exits at start when its signature is not the original one.
    dependsOn(disableSignatureCheckPatch)

    execute {
        PurchaseItemsCtor.apply {
            val sputInstr = method.getInstruction<Instruction21c>(instructionMatches[2].index)
            val lifetimeField = sputInstr.getReference<FieldReference>()
                ?: throw PatchException("Could not resolve the lifetime purchase item field.")
            val purchasableItemType = lifetimeField.type

            var itemGetMethod: Method? = null
            var itemSetMethod: Method? = null
            classDefForEach { classDef ->
                if (classDef.type == purchasableItemType) {
                    itemGetMethod = classDef.methods.firstOrNull {
                        it.parameterTypes.isEmpty() && it.returnType == "Z"
                    }
                    itemSetMethod = classDef.methods.firstOrNull {
                        it.returnType == "V" &&
                            it.parameterTypes.map { p -> p.toString() } ==
                            listOf("Landroid/content/Context;", "Z")
                    }
                }
            }

            val getMethod = itemGetMethod
                ?: throw PatchException("Could not find PurchasableItem get()Z")
            val setMethod = itemSetMethod
                ?: throw PatchException("Could not find PurchasableItem set(Context, Z)V")

            // The PurchaseItems singleton (static field of the class' own type).
            val singletonField = originalClassDef.staticFields.first {
                it.type == originalClassDef.type
            }

            // Set the "lifetime" item to true and broadcast the access-changed intent, but only if
            // it isn't already owned.
            method.addInstructionsWithLabels(
                method.instructions.size - 1,
                """
                    sget-object v0, ${lifetimeField.descriptor()}
                    invoke-virtual {v0}, ${getMethod.descriptor()}
                    move-result v1
                    if-nez v1, :end
                    invoke-static {}, ${GetAppFingerprint.method.descriptor()}
                    move-result-object v1
                    const/4 v2, 0x1
                    invoke-virtual {v0, v1, v2}, ${setMethod.descriptor()}
                    sget-object v0, ${singletonField.descriptor()}
                    invoke-static {v0, v1, v2}, ${HasChangedIntentFingerprint.method.descriptor()}
                """.trimIndent(),
                ExternalLabel("end", method.instructions.last()),
            )
        }

        LicenseRefreshFingerprint.apply {
            val revokeParam = method.implementation!!.registerCount -
                method.parameterTypes.size + method.parameterTypes.map { it.toString() }.indexOf("Z")
            // 6.6 build 029 put the flag in v18, which const/4 cannot address (rule 11), so const/16.
            val const = if (revokeParam < 16) "const/4" else "const/16"
            method.addInstruction(0, "$const v$revokeParam, 0x0")
        }
    }
}
