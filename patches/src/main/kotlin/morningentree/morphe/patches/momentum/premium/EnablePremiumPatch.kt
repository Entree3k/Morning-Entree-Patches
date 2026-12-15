package morningentree.morphe.patches.momentum.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import morningentree.morphe.patches.all.detection.pairip.disablePairipPatch
import morningentree.morphe.util.getReference

@Suppress("unused")
val enablePremiumPatch = bytecodePatch(
    name = "Enable Premium",
    description = "Unlocks Momentum Plus by forcing the RevenueCat \"plus\" entitlement check and app-wide Plus state true.",
) {
    compatibleWith(
        Compatibility(
            name = "Momentum",
            packageName = "shub39.momentum.play",
            appIconColor = 0xE0553F,
            targets = listOf(AppTarget("1.9.2-play")),
        ),
    )

    dependsOn(disablePairipPatch)

    execute {
        val entitlementMethod = IsPlusEntitlementFingerprint.method
        val classType = entitlementMethod.definingClass
        val entitlementMethodName = entitlementMethod.name

        var patched = false
        classDefForEach { classDef ->
            if (classDef.type != classType) return@classDefForEach

            mutableClassDefBy(classDef).methods
                .filter { method ->
                    method.name != entitlementMethodName &&
                        method.returnType == "Ljava/lang/Object;" &&
                        method.parameterTypes.size == 1 &&
                        method.instructionsOrNull?.any { instruction ->
                            val reference = (instruction as? ReferenceInstruction)?.reference
                            reference is MethodReference &&
                                reference.definingClass == classType &&
                                reference.name == entitlementMethodName
                        } == true
                }
                .forEach { gateMethod ->
                    gateMethod.addInstructions(
                        0,
                        """
                            sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
                            return-object v0
                        """,
                    )
                    patched = true
                }
        }

        if (!patched) {
            throw PatchException("Momentum premium gate (sibling of ${classType}->$entitlementMethodName) not found.")
        }

        var statePatched = false
        classDefForEach { classDef ->
            if (statePatched) return@classDefForEach

            val isMainAppState = classDef.methods.any { method ->
                method.name == "toString" &&
                    method.instructionsOrNull?.any {
                        it.getReference<StringReference>()?.string == "MainAppState(isOnboardingDone="
                    } == true
            }
            if (!isMainAppState) return@classDefForEach

            for (method in mutableClassDefBy(classDef).methods) {
                if (method.name != "<init>" || method.parameterTypes.size != 4) continue
                val params = method.parameterTypes.map { it.toString() }
                if (params[0] != "Z" || params[2] != "Z" || params[3] != "Z") continue

                val implementation = method.implementation!!
                val plusRegister = implementation.registerCount - method.parameterTypes.size + 2
                val const = if (plusRegister < 16) "const/4" else "const/16"
                method.addInstructions(0, "$const v$plusRegister, 0x1")
                statePatched = true
                break
            }
        }

        if (!statePatched) {
            throw PatchException("Momentum: MainAppState constructor (isPlusUser flag) not found.")
        }
    }
}

