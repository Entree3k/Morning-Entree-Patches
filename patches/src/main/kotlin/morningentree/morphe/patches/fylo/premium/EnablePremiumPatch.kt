package morningentree.morphe.patches.fylo.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.Reference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import morningentree.morphe.patches.all.detection.pairip.disablePairipPatch
import morningentree.morphe.patches.fylo.shared.Constants
import morningentree.morphe.util.findMutableMethodOf
import morningentree.morphe.util.getReference
import java.util.logging.Logger

private const val VALUE_OF = "Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;"

private data class ProFlowPlan(
    val seed: Method,
    val seedIndex: Int,
    val refresh: Method,
    val refreshIndex: Int,
)

private fun Instruction.ref(): Reference? = (this as? ReferenceInstruction)?.reference
private fun Instruction.reg(): Int = (this as OneRegisterInstruction).registerA
private fun Instruction.isString(value: String): Boolean =
    (ref() as? StringReference)?.string == value

private fun Instruction.isMove(): Boolean =
    opcode == Opcode.MOVE || opcode == Opcode.MOVE_FROM16 || opcode == Opcode.MOVE_16

private fun Instruction.isConst(): Boolean =
    opcode == Opcode.CONST_4 || opcode == Opcode.CONST_16 ||
        opcode == Opcode.CONST || opcode == Opcode.CONST_HIGH16

private fun methodInstructions(method: Method): List<Instruction> =
    method.implementation?.instructions?.toList() ?: emptyList()

private fun methodDescriptor(reference: Reference?): String? {
    val method = reference as? MethodReference ?: return null
    return "${method.definingClass}->${method.name}(${method.parameterTypes.joinToString("")})${method.returnType}"
}

private fun fieldEquals(a: FieldReference?, b: FieldReference?): Boolean =
    a != null && b != null &&
        a.definingClass == b.definingClass && a.name == b.name && a.type == b.type

private fun referenceIsField(reference: Reference?, field: FieldReference): Boolean =
    reference is FieldReference && fieldEquals(reference, field)

private fun matchesOps(body: List<Instruction>, start: Int, vararg expected: Opcode): Boolean {
    if (start < 0 || start + expected.size > body.size) return false
    for (n in expected.indices) if (body[start + n].opcode != expected[n]) return false
    return true
}

private fun targetIndex(body: List<Instruction>, index: Int): Int {
    var address = 0
    for (n in 0 until index) address += body[n].codeUnits
    val instruction = body.getOrNull(index) as? OffsetInstruction ?: return -1
    address += instruction.codeOffset
    var offset = 0
    for (n in body.indices) {
        if (offset == address) return n
        offset += body[n].codeUnits
    }
    return -1
}

private fun constValue(body: List<Instruction>, at: Int, register: Int): Int? {
    for (k in at - 1 downTo 0) {
        val instruction = body.getOrNull(k) ?: continue
        if (instruction !is OneRegisterInstruction || instruction.registerA != register) continue
        return when {
            instruction.isConst() -> (instruction as NarrowLiteralInstruction).narrowLiteral.toInt()
            instruction.isMove() ->
                constValue(body, k, (instruction as TwoRegisterInstruction).registerB)
            else -> null
        }
    }
    return null
}

private fun writtenValue(body: List<Instruction>, index: Int, register: Int): Int? {
    val instruction = body.getOrNull(index) ?: return null
    if (instruction !is OneRegisterInstruction || instruction.registerA != register) return null
    return when {
        instruction.isConst() -> (instruction as NarrowLiteralInstruction).narrowLiteral.toInt()
        instruction.isMove() ->
            constValue(body, index, (instruction as TwoRegisterInstruction).registerB)
        else -> null
    }
}

private fun ifEqTargeting(body: List<Instruction>, targetIndex: Int): Int {
    var found = -1
    for (k in 0 until targetIndex) {
        if (body[k].opcode == Opcode.IF_EQ && targetIndex(body, k) == targetIndex) {
            if (found != -1) return -1
            found = k
        }
    }
    return found
}

private fun sgetField(body: List<Instruction>, at: Int, register: Int): FieldReference? {
    for (k in at - 1 downTo 0) {
        val instruction = body.getOrNull(k) ?: continue
        if (instruction !is OneRegisterInstruction || instruction.registerA != register) continue
        if (instruction.opcode == Opcode.SGET_OBJECT && instruction.ref() is FieldReference) {
            return instruction.ref() as FieldReference
        }
        return null
    }
    return null
}

private fun isNoneEnum(classes: List<ClassDef>, field: FieldReference): Boolean {
    for (classDef in classes) {
        if (classDef.type != field.definingClass || classDef.superclass != "Ljava/lang/Enum;") continue
        for (method in classDef.methods) {
            if (method.name != "<clinit>") continue
            val body = methodInstructions(method)
            for (n in 0 until body.size - 2) {
                if (!body[n].isString("NONE")) continue
                if (!matchesOps(body, n + 1, Opcode.INVOKE_DIRECT, Opcode.SPUT_OBJECT)) continue
                if (!referenceIsField(body[n + 2].ref(), field)) continue
                val constructor = body[n + 1].ref() as? MethodReference ?: continue
                val invoke = body[n + 1] as? FiveRegisterInstruction ?: continue
                if (constructor.definingClass == classDef.type &&
                    constructor.name == "<init>" &&
                    invoke.registerD == body[n].reg() &&
                    invoke.registerC == body[n + 2].reg()
                ) {
                    return true
                }
            }
        }
    }
    return false
}

private fun noneAt(
    classes: List<ClassDef>,
    body: List<Instruction>,
    branch: Int,
): FieldReference? {
    val cmp = body.getOrNull(branch) as? TwoRegisterInstruction ?: return null
    for (register in intArrayOf(cmp.registerA, cmp.registerB)) {
        val field = sgetField(body, branch, register)
        if (field != null && field.type == field.definingClass && isNoneEnum(classes, field)) {
            return field
        }
    }
    return null
}

private fun falsePath(
    classes: List<ClassDef>,
    body: List<Instruction>,
    valueOf: Int,
    none: FieldReference?,
): Int {
    if (valueOf < 2) return -1
    if (methodDescriptor(body.getOrNull(valueOf)?.ref()) != VALUE_OF) return -1
    val result = (body[valueOf] as? FiveRegisterInstruction)?.registerC ?: return -1
    val falseIndex = valueOf - 1
    val falseValue = writtenValue(body, falseIndex, result)
    if (falseValue == null || falseValue != 0) return -1
    if (body[valueOf - 2].opcode != Opcode.GOTO || targetIndex(body, valueOf - 2) != valueOf) {
        return -1
    }
    val branch = ifEqTargeting(body, falseIndex)
    if (branch < 0) return -1

    var proValue = writtenValue(body, branch + 1, result)
    if (proValue == null) {
        proValue = if (branch + 1 == valueOf - 1) null else constValue(body, branch, result)
    }
    if (proValue == null) proValue = constValue(body, branch, result)
    if (proValue == null || proValue != 1) return -1

    val enumField = noneAt(classes, body, branch)
    if (none == null) return if (enumField != null) falseIndex else -1
    return if (fieldEquals(none, enumField)) falseIndex else -1
}

private fun iputWriters(classes: List<ClassDef>, field: FieldReference): Int {
    var writes = 0
    for (owner in classes) {
        for (method in owner.methods) {
            for (instruction in methodInstructions(method)) {
                if (instruction.opcode == Opcode.IPUT_OBJECT &&
                    referenceIsField(instruction.ref(), field)
                ) {
                    writes++
                }
            }
        }
    }
    return writes
}

private fun publishesTo(
    body: List<Instruction>,
    from: Int,
    fieldReg: Int,
    boxedReg: Int,
    flowType: String,
): Boolean {
    for (r in from + 1 until body.size) {
        val instruction = body[r]
        if (instruction.opcode != Opcode.INVOKE_INTERFACE &&
            instruction.opcode != Opcode.INVOKE_VIRTUAL
        ) {
            continue
        }
        val setter = instruction.ref() as? MethodReference ?: continue
        if (setter.definingClass != flowType) continue
        val invoke = instruction as? FiveRegisterInstruction ?: continue
        if (invoke.registerC != fieldReg) continue
        val args = intArrayOf(
            invoke.registerD,
            invoke.registerE,
            invoke.registerF,
            invoke.registerG,
        )
        for (n in 1 until invoke.registerCount) {
            if (args[n - 1] == boxedReg) return true
        }
    }
    return false
}

private fun findUniquePlan(classes: List<ClassDef>): ProFlowPlan? {
    val matches = mutableListOf<ProFlowPlan>()
    for (classDef in classes) {
        for (seed in classDef.methods) {
            if (seed.name != "<init>") continue
            if (seed.parameterTypes.map { it.toString() } != listOf("Landroid/content/Context;")) {
                continue
            }
            val body = methodInstructions(seed)
            if (body.none { it.isString("fylo_billing") }) continue

            for (p in 2 until body.size) {
                if (methodDescriptor(body[p].ref()) != VALUE_OF) continue
                val seedFalse = falsePath(classes, body, p, null)
                if (seedFalse < 0) continue
                val branch = ifEqTargeting(body, seedFalse)
                if (branch < 0) continue
                val none = noneAt(classes, body, branch) ?: continue

                if (!matchesOps(
                        body, p,
                        Opcode.INVOKE_STATIC,
                        Opcode.MOVE_RESULT_OBJECT,
                        Opcode.INVOKE_STATIC,
                        Opcode.MOVE_RESULT_OBJECT,
                        Opcode.IPUT_OBJECT,
                    )
                ) {
                    continue
                }
                if ((body[p + 2] as? FiveRegisterInstruction)?.registerC != body[p + 1].reg()) {
                    continue
                }
                if (body[p + 3].reg() != body[p + 4].reg()) continue

                val factory = body[p + 2].ref() as? MethodReference ?: continue
                val flowField = body[p + 4].ref() as? FieldReference ?: continue
                if (flowField.definingClass != classDef.type) continue
                if (factory.parameterTypes.map { it.toString() } !=
                    listOf("Ljava/lang/Object;")
                ) {
                    continue
                }
                if (factory.returnType != flowField.type) continue
                if (iputWriters(classes, flowField) != 1) continue

                val noneType = none.type
                for (refresh in classDef.methods) {
                    if (refresh.returnType != "V") continue
                    if (refresh.parameterTypes.map { it.toString() } !=
                        listOf(noneType, "Ljava/lang/String;")
                    ) {
                        continue
                    }
                    if ((refresh.accessFlags and 8) != 0) continue

                    val update = methodInstructions(refresh)
                    var fieldReg = -1
                    for (instruction in update) {
                        if (instruction.opcode == Opcode.IGET_OBJECT &&
                            referenceIsField(instruction.ref(), flowField)
                        ) {
                            fieldReg = instruction.reg()
                            break
                        }
                    }
                    if (fieldReg < 0) continue

                    for (q in 2 until update.size) {
                        val refreshFalse = falsePath(classes, update, q, none)
                        if (refreshFalse < 0) continue
                        if (q + 1 >= update.size ||
                            update[q + 1].opcode != Opcode.MOVE_RESULT_OBJECT
                        ) {
                            continue
                        }
                        if (!publishesTo(
                                update,
                                q + 1,
                                fieldReg,
                                update[q + 1].reg(),
                                flowField.type,
                            )
                        ) {
                            continue
                        }
                        matches.add(ProFlowPlan(seed, seedFalse, refresh, refreshFalse))
                    }
                }
            }
        }
    }
    return matches.singleOrNull()
}

private fun MutableMethod.forceTrueAt(index: Int) {
    val register = instructions.toList()[index].reg()
    val const = if (register < 16) "const/4" else "const/16"
    replaceInstruction(index, "$const v$register, 0x1")
}

@Suppress("unused")
val enablePremiumPatch = bytecodePatch(
    name = "Enable Pro",
    description = "Unlocks Fylo File Manager Pro",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(disablePairipPatch)

    execute {
        val logger = Logger.getLogger(this::class.java.name)

        DebugFeatureUnlockIsActiveFingerprint.methodOrNull?.let { method ->
            method.addInstructions(0, "const/4 v0, 0x1\nreturn v0")
            logger.info("Fylo: legacy DebugFeatureUnlock.isActive() forced true.")
            return@execute
        }

        val planNames = setOf("NONE", "MONTHLY", "YEARLY", "LIFETIME")
        var planEnumType: String? = null
        var lifetimeField: FieldReference? = null

        classDefForEach { classDef ->
            if (planEnumType != null) return@classDefForEach
            val clinit = classDef.methods.firstOrNull { it.name == "<clinit>" } ?: return@classDefForEach
            val insns = clinit.instructionsOrNull?.toList() ?: return@classDefForEach
            val strings = insns.mapNotNull { it.getReference<StringReference>()?.string }.toSet()
            if (!strings.containsAll(planNames)) return@classDefForEach

            val nameIndex = insns.indexOfFirst {
                it.getReference<StringReference>()?.string == "LIFETIME"
            }
            val field = ((nameIndex + 1) until insns.size).firstNotNullOfOrNull { i ->
                val insn = insns[i]
                if (insn.opcode == Opcode.SPUT_OBJECT &&
                    insn.getReference<FieldReference>()?.type == classDef.type
                ) {
                    insn.getReference<FieldReference>()
                } else {
                    null
                }
            } ?: return@classDefForEach

            planEnumType = classDef.type
            lifetimeField = field
        }

        val planEnum = planEnumType
        val lifetime = lifetimeField
        if (planEnum != null && lifetime != null) {
            val lifetimeRef = "${lifetime.definingClass}->${lifetime.name}:${lifetime.type}"
            var seeded = false
            var pinned = false

            classDefForEach { classDef ->
                if (seeded && pinned) return@classDefForEach
                val mutableClass = mutableClassDefBy(classDef)
                for (method in mutableClass.methods) {
                    if (!seeded &&
                        method.returnType == planEnum &&
                        method.parameterTypes.isEmpty()
                    ) {
                        val hasMigrated = method.instructionsOrNull.orEmpty().any {
                            it.getReference<StringReference>()?.string == "migrated"
                        }
                        if (hasMigrated) {
                            method.addInstructions(
                                0,
                                """
                                    sget-object v0, $lifetimeRef
                                    return-object v0
                                """.trimIndent(),
                            )
                            seeded = true
                            continue
                        }
                    }

                    if (!pinned &&
                        method.returnType == "V" &&
                        method.parameterTypes.map { it.toString() } ==
                        listOf(planEnum, "Ljava/lang/String;")
                    ) {
                        method.addInstructions(0, "sget-object p1, $lifetimeRef")
                        pinned = true
                    }
                }
            }

            if (seeded || pinned) {
                if (seeded) logger.info("Fylo: active-plan resolver pinned to LIFETIME.")
                if (pinned) logger.info("Fylo: state publisher pinned to LIFETIME.")
                return@execute
            }
        }

        val classes = mutableListOf<ClassDef>()
        classDefForEach { classes.add(it) }
        val plan = findUniquePlan(classes)
            ?: throw PatchException(
                "Fylo: no supported Pro billing layout found (legacy hook, plan enum, or boolean diamond).",
            )

        mutableClassDefBy(plan.seed.definingClass).findMutableMethodOf(plan.seed)
            .forceTrueAt(plan.seedIndex)
        mutableClassDefBy(plan.refresh.definingClass).findMutableMethodOf(plan.refresh)
            .forceTrueAt(plan.refreshIndex)
        logger.info("Fylo: billing seed and refresh Pro diamonds forced true.")
    }
}
