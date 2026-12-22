package morningentree.morphe.util

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.builder.BuilderTryBlock
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import java.lang.reflect.Field
import java.lang.reflect.ParameterizedType


/**
 * Convert a string representing a pattern of hexadecimal bytes to a byte array.
 *
 * @return The byte array representing the pattern.
 * @throws PatchException If the pattern is invalid.
 */
fun byteArrayOf(pattern: String): ByteArray {
    val stripped = pattern.replace(Regex("\\s"), "")
    check(stripped.length % 2 == 0) { "Must have an even length" }

    try {
    return stripped
        .chunked(2)
        .map { it.toInt(16).toByte() }
        .toByteArray()
    } catch (e: NumberFormatException) {
        throw PatchException(
            "Could not parse pattern: $pattern. A pattern is a sequence of case insensitive strings " +
                    "representing hexadecimal bytes separated by spaces",
            e,
        )
    }
}

fun ByteArray.toInt(littleEndian: Boolean = false): Int {
    if (size != 4)
        throw IllegalArgumentException("ByteArray must be exactly 4 bytes long")

    val bytes = if (littleEndian) reversedArray() else this

    return (bytes[0].toInt() and 0xFF) shl 24 or
            (bytes[1].toInt() and 0xFF) shl 16 or
            (bytes[2].toInt() and 0xFF) shl 8 or
            (bytes[3].toInt() and 0xFF)
}

fun asCString(str: String, padTo: Int? = null): ByteArray {
    return str.toByteArray(Charsets.US_ASCII) + byteArrayOf(0)
}

/** Overwrite the method body to immediately return void. */
fun MutableMethod.returnEarly() {
    check(returnType == "V") { "returnEarly() requires a V return type, was $returnType" }

    addInstructions(0, "return-void")
}

/**
 * Overwrite the method body to immediately return a boolean value.
 * Only valid for methods with a boolean (`Z`) return type.
 */
fun MutableMethod.returnEarly(value: Boolean) {
    check(returnType == "Z") { "returnEarly(Boolean) requires a Z return type, was $returnType" }

    addInstructions(
        0,
        """
            const/4 v0, ${if (value) "0x1" else "0x0"}
            return v0
        """.trimIndent()
    )
}

/** Overwrite the method body to immediately return an int value. */
fun MutableMethod.returnEarly(value: Int) {
    check(returnType == "I") { "returnEarly(Int) requires an I return type, was $returnType" }

    addInstructions(
        0,
        """
            const v0, $value
            return v0
        """.trimIndent()
    )
}

/** Overwrite the method body to immediately return a string value. */
fun MutableMethod.returnEarly(value: String) {
    check(returnType == "Ljava/lang/String;" || returnType == "Ljava/lang/CharSequence;") {
        "returnEarly(String) requires a String/CharSequence return type, was $returnType"
    }

    addInstructions(
        0,
        """
            const-string v0, "$value"
            return-object v0
        """.trimIndent()
    )
}

/** Overwrite the method body to immediately return null. */
fun MutableMethod.returnEarly(value: Void?) {
    val returnType = returnType.first()
    check(returnType == 'L' || returnType == '[') {
        "returnEarly(null) requires an object/array return type, was ${this.returnType}"
    }

    addInstructions(
        0,
        """
            const/4 v0, 0x0
            return-object v0
        """.trimIndent()
    )
}

/**
 * Wipe the method body in place: drops every instruction AND every try/catch range.
 * Required before replacing a method body when the original method has try-blocks.
 */
fun MutableMethod.clearBody() {
    val impl = implementation ?: return
    val field = tryBlocksField
        ?: throw PatchException(
            "MutableMethodImplementation has no List<BuilderTryBlock> field. dexlib2 layout changed?",
        )
    @Suppress("UNCHECKED_CAST")
    (field.get(impl) as MutableList<BuilderTryBlock>).clear()
    val n = impl.instructions.toList().size
    repeat(n) { impl.removeInstruction(0) }
}

private val tryBlocksField: Field? = run {
    MutableMethodImplementation::class.java.declaredFields
        .firstOrNull { f ->
            if (!MutableList::class.java.isAssignableFrom(f.type) &&
                !List::class.java.isAssignableFrom(f.type)
            ) return@firstOrNull false
            val generic = f.genericType as? ParameterizedType ?: return@firstOrNull false
            val arg = generic.actualTypeArguments.firstOrNull() ?: return@firstOrNull false
            arg.typeName == BuilderTryBlock::class.java.name ||
                arg.typeName.startsWith("${BuilderTryBlock::class.java.name}<")
        }
        ?.apply { isAccessible = true }
}

/**
 * Grows the method's register count to [minimum] if it is currently smaller.
 * New temporary registers can then be addressed as v[registerCount] etc.
 */
fun MutableMethod.ensureRegisterCount(minimum: Int) {
    val impl = implementation ?: return
    if (impl.registerCount >= minimum) return

    val fields = MutableMethodImplementation::class.java.declaredFields
    val field = fields.firstOrNull {
        it.name == "registerCount" && it.type == Int::class.javaPrimitiveType
    } ?: fields.firstOrNull { it.type == Int::class.javaPrimitiveType }
        ?: throw PatchException(
            "MutableMethodImplementation has no int field (registerCount). dexlib2 layout changed?",
        )
    field.isAccessible = true
    field.setInt(impl, minimum)
}
