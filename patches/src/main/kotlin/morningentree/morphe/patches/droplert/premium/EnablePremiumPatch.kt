package morningentree.morphe.patches.droplert.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import morningentree.morphe.patches.all.detection.pairip.disablePairipPatch
import morningentree.morphe.patches.droplert.shared.Constants
import morningentree.morphe.util.getReference
import morningentree.morphe.util.returnEarly
import java.util.logging.Logger

@Suppress("unused")
val enablePremiumPatch = bytecodePatch(
    name = "Enable Premium",
    description = "Unlocks Droplert Premium",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(disablePairipPatch)

    execute {
        val logger = Logger.getLogger(this::class.java.name)

        // 1. RevenueCatManager.handleCustomerInfo / j(...): force the "premium" entitlement
        //    check to take its active branch so the state flow and prefs are updated.
        val refresh = RevenueCatStateRefreshFingerprint.method
        val managerType = refresh.definingClass
        val insns = refresh.instructionsOrNull?.toList()
            ?: throw PatchException("Droplert: state-refresh method has no instructions.")

        val isActiveIndex = insns.indexOfFirst { insn ->
            val ref = insn.getReference<MethodReference>()
            ref?.definingClass == "Lcom/revenuecat/purchases/EntitlementInfo;" &&
                ref.name == "isActive"
        }
        if (isActiveIndex < 0) {
            throw PatchException("Droplert: EntitlementInfo.isActive call not found in state refresh.")
        }

        val resultIndex = (isActiveIndex + 1 until insns.size).firstOrNull {
            insns[it].opcode == Opcode.MOVE_RESULT
        } ?: throw PatchException("Droplert: isActive result not found in state refresh.")

        val activeRegister = (insns[resultIndex] as OneRegisterInstruction).registerA
        val guardIndex = (resultIndex + 1 until insns.size).firstOrNull { index ->
            insns[index].opcode == Opcode.IF_NEZ &&
                (insns[index] as OneRegisterInstruction).registerA == activeRegister
        } ?: throw PatchException("Droplert: premium guard branch not found in state refresh.")

        refresh.addInstruction(guardIndex, "const/16 v$activeRegister, 0x1")
        logger.info("Droplert: forced RevenueCat state refresh to take the premium path.")

        // 2. RevenueCatManager.b()Z — central synchronous premium getter used by ad/limits gates.
        var premiumGetterPatched = false
        classDefForEach { classDef ->
            if (premiumGetterPatched || classDef.type != managerType) return@classDefForEach
            val getter = mutableClassDefBy(classDef).methods.firstOrNull {
                it.returnType == "Z" && it.parameterTypes.isEmpty()
            } ?: return@classDefForEach
            getter.returnEarly(true)
            premiumGetterPatched = true
        }
        if (!premiumGetterPatched) {
            throw PatchException("Droplert: RevenueCat premium getter not found.")
        }

        // 3. PremiumStatus.Active: force the tier enum to PREMIUM in the immutable state class.
        var activeStateType: String? = null
        classDefForEach { classDef ->
            if (activeStateType != null) return@classDefForEach
            val isActiveState = classDef.methods.any { method ->
                method.name == "toString" &&
                    method.instructionsOrNull?.any {
                        it.getReference<StringReference>()?.string == "Active(tier="
                    } == true
            }
            if (isActiveState) activeStateType = classDef.type
        }
        val stateType = activeStateType
            ?: throw PatchException("Droplert: PremiumStatus.Active class not found.")

        var tierEnumType: String? = null
        classDefForEach { classDef ->
            if (classDef.type != stateType) return@classDefForEach
            val ctor = classDef.methods.firstOrNull {
                it.name == "<init>" && it.parameterTypes.size == 5
            } ?: return@classDefForEach
            tierEnumType = ctor.parameterTypes.first().toString()
        }
        val tierEnum = tierEnumType
            ?: throw PatchException("Droplert: PremiumTier enum type not found.")

        var premiumField: FieldReference? = null
        classDefForEach { classDef ->
            if (premiumField != null || classDef.type != tierEnum) return@classDefForEach
            val clinit = classDef.methods.firstOrNull { it.name == "<clinit>" } ?: return@classDefForEach
            val clinitInsns = clinit.instructionsOrNull?.toList() ?: return@classDefForEach
            val nameIndex = clinitInsns.indexOfFirst {
                it.getReference<StringReference>()?.string == "PREMIUM"
            }
            if (nameIndex < 0) return@classDefForEach
            premiumField = ((nameIndex + 1) until clinitInsns.size).firstNotNullOfOrNull { index ->
                val insn = clinitInsns[index]
                if (insn.opcode == Opcode.SPUT_OBJECT &&
                    insn.getReference<FieldReference>()?.type == tierEnum
                ) {
                    insn.getReference<FieldReference>()
                } else {
                    null
                }
            }
        }
        val premium = premiumField
            ?: throw PatchException("Droplert: PremiumTier.PREMIUM constant not found.")
        val premiumRef = "${premium.definingClass}->${premium.name}:${premium.type}"

        var statusPatched = false
        classDefForEach { classDef ->
            if (statusPatched || classDef.type != stateType) return@classDefForEach
            val ctor = mutableClassDefBy(classDef).methods.firstOrNull {
                it.name == "<init>" && it.parameterTypes.size == 5
            } ?: return@classDefForEach
            val impl = ctor.implementation!!
            val tierRegister = impl.registerCount - ctor.parameterTypes.size
            ctor.addInstructions(0, "sget-object v$tierRegister, $premiumRef")
            statusPatched = true
        }
        if (!statusPatched) {
            throw PatchException("Droplert: PremiumStatus.Active constructor not found.")
        }
        logger.info("Droplert: PremiumStatus.Active forced to PREMIUM.")

        // 4. UserPreferences (er4): force the persisted isPremium flag true and clear its
        //    expiration timestamp so every preferences flow/UI copy reports lifetime Premium.
        var prefsPatched = false
        classDefForEach { classDef ->
            if (prefsPatched) return@classDefForEach
            val isUserPreferences = classDef.methods.any { method ->
                method.name == "toString" &&
                    method.instructionsOrNull?.any {
                        it.getReference<StringReference>()?.string ==
                            "UserPreferences(checkIntervalMinutes="
                    } == true
            }
            if (!isUserPreferences) return@classDefForEach

            for (method in mutableClassDefBy(classDef).methods) {
                if (method.name != "<init>" || method.parameterTypes.size < 20) continue
                val body = method.instructionsOrNull?.toList() ?: continue
                val isPremiumIndex = body.indexOfFirst { insn ->
                    insn.opcode == Opcode.IPUT_BOOLEAN &&
                        insn.getReference<FieldReference>()?.let {
                            it.definingClass == classDef.type &&
                                it.name == "p" &&
                                it.type == "Z"
                        } == true
                }
                val expirationIndex = body.indexOfFirst { insn ->
                    insn.opcode == Opcode.IPUT_OBJECT &&
                        insn.getReference<FieldReference>()?.let {
                            it.definingClass == classDef.type &&
                                it.name == "q" &&
                                it.type == "Ljava/lang/Long;"
                        } == true
                }
                if (isPremiumIndex < 0 || expirationIndex < 0) continue

                val edits = listOf(
                    isPremiumIndex to 1,
                    expirationIndex to 0,
                ).sortedByDescending { it.first }
                for ((index, value) in edits) {
                    val register = (body[index] as TwoRegisterInstruction).registerA
                    val const = if (register < 16) "const/4" else "const/16"
                    method.addInstruction(index, "$const v$register, 0x${value.toString(16)}")
                }
                prefsPatched = true
                logger.info("Droplert: UserPreferences.isPremium forced true with no expiry.")
            }
        }
        if (!prefsPatched) {
            throw PatchException("Droplert: UserPreferences constructor not found.")
        }

        // 5. Neutralize the app's own install-age/signature gate (Loe3;b(Context)Z).
        //    On a re-signed / modified install the signing-certificate probe (Loe3;a)
        //    returns firstInstallTime instead of 0. Once that install is older than 3 days
        //    and the Firebase kill-switch is off, Loe3;b flips true and every `!oe3.b(...)`
        //    premium check fails: r63.g() (PremiumLimits / add-product gates), r63.h() and
        //    p4.a() (ad-free state). Force it false so updates keep working.
        var installGateType: String? = null
        classDefForEach { classDef ->
            if (installGateType != null) return@classDefForEach
            val signatureProbe = classDef.methods.any { method ->
                method.name == "a" &&
                    method.parameterTypes.size == 1 &&
                    method.parameterTypes.first().toString() == "Landroid/content/Context;" &&
                    method.returnType == "J" &&
                    method.instructionsOrNull?.any { insn ->
                        insn.getReference<StringReference>()?.string == "SHA-256"
                    } == true
            }
            val boolGate = classDef.methods.any { method ->
                method.name == "b" &&
                    method.parameterTypes.size == 1 &&
                    method.parameterTypes.first().toString() == "Landroid/content/Context;" &&
                    method.returnType == "Z"
            }
            if (signatureProbe && boolGate) installGateType = classDef.type
        }
        val installGate = installGateType
            ?: throw PatchException("Droplert: install-age signature gate not found.")
        var installGatePatched = false
        classDefForEach { classDef ->
            if (classDef.type != installGate) return@classDefForEach
            for (method in mutableClassDefBy(classDef).methods) {
                if (method.name == "b" &&
                    method.parameterTypes.size == 1 &&
                    method.parameterTypes.first().toString() == "Landroid/content/Context;" &&
                    method.returnType == "Z"
                ) {
                    method.returnEarly(false)
                    installGatePatched = true
                }
            }
        }
        if (!installGatePatched) {
            throw PatchException("Droplert: install-age signature gate method not found.")
        }
        logger.info("Droplert: signature/install-age gate forced false.")

        // 6. Force the premium-limits gate r63.g()Z true. It feeds r63.e() (PremiumLimits)
        //    and the add-product / upgrade-prompt checks in the main ViewModel.
        val limitsTypes = mutableSetOf<String>()
        classDefForEach { classDef ->
            val isPremiumLimits = classDef.methods.any { method ->
                method.name == "toString" &&
                    method.instructionsOrNull?.any {
                        it.getReference<StringReference>()?.string == "PremiumLimits(tier="
                    } == true
            }
            if (isPremiumLimits) limitsTypes.add(classDef.type)
        }
        if (limitsTypes.isEmpty()) {
            throw PatchException("Droplert: PremiumLimits class not found.")
        }
        var limitsGateType: String? = null
        classDefForEach { classDef ->
            if (limitsGateType != null) return@classDefForEach
            val returnsLimits = classDef.methods.any { method ->
                method.name == "e" &&
                    method.parameterTypes.isEmpty() &&
                    method.returnType in limitsTypes
            }
            val hasGate = classDef.methods.any { method ->
                method.name == "g" &&
                    method.parameterTypes.isEmpty() &&
                    method.returnType == "Z"
            }
            if (returnsLimits && hasGate) limitsGateType = classDef.type
        }
        val limitsGate = limitsGateType
            ?: throw PatchException("Droplert: PremiumLimits gate class not found.")
        var limitsGatePatched = false
        classDefForEach { classDef ->
            if (classDef.type != limitsGate) return@classDefForEach
            for (method in mutableClassDefBy(classDef).methods) {
                if (method.name == "g" &&
                    method.parameterTypes.isEmpty() &&
                    method.returnType == "Z"
                ) {
                    method.returnEarly(true)
                    limitsGatePatched = true
                }
            }
        }
        if (!limitsGatePatched) {
            throw PatchException("Droplert: PremiumLimits gate method not found.")
        }
        logger.info("Droplert: premium-limits gate forced true.")
    }
}
