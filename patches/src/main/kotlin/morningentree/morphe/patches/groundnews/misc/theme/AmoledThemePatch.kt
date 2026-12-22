package morningentree.morphe.patches.groundnews.misc.theme

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import morningentree.morphe.patches.groundnews.shared.Constants
import org.w3c.dom.Element
import org.w3c.dom.NodeList

private const val NIGHT_COLORS = "res/values-night/colors.xml"
private const val COMPOSE_COLOR_FACTORY = "Landroidx/compose/ui/graphics/ColorKt;->Color(J)J"

private val COMPOSE_SURFACE_COLORS = mapOf(
    "getBackgrounds_cards_card_normal_bg-0d7_KjU" to "0xff000000L",
    "getBackgrounds_page_consecutive_bg_primary-0d7_KjU" to "0xff000000L",
    "getBackgrounds_page_consecutive_bg_secondary-0d7_KjU" to "0xff000000L",
    "getBackgrounds_page_consecutive_bg_tertiary-0d7_KjU" to "0xff000000L",
    "getBackgrounds_page_consecutive_bg_primary_translucent-0d7_KjU" to "0xe5000000L",
    "getBackgrounds_page_consecutive_bg_secondary_translucent-0d7_KjU" to "0xe5000000L",
    "getBackgrounds_page_consecutive_bg_tertiary_translucent-0d7_KjU" to "0xe5000000L",
)

private val NIGHT_SURFACE_COLORS = mapOf(
    "actionBackgroundColor" to "#ff000000",
    "actionBackgroundColorLessTransparent" to "#99000000",
    "almostWhite" to "#ff000000",
    "avatarBorderColor" to "#ff000000",
    "background" to "#ff000000",
    "backgroundDisabled" to "#88000000",
    "backgroundPopUp" to "#ff000000",
    "biasBackgroundColor" to "#ff000000",
    "cardBackgroundColor" to "#ff000000",
    "carouselBackgroundColor" to "#ff000000",
    "compactDividerColor" to "#ff000000",
    "extendedMenuBackground" to "#ff000000",
    "lineDividerColor" to "#ff000000",
    "mapPillColor" to "#ff000000",
    "moduleBackgroundColor" to "#ff000000",
    "sortButtonColor" to "#ff000000",
    "topSearchBackground" to "#ff000000",
    "unselectedFeedButtonColor" to "#ff000000",
)

private fun NodeList.findByName(name: String): Element {
    for (i in 0 until length) {
        val element = item(i) as? Element ?: continue
        if (element.getAttribute("name") == name) return element
    }
    throw PatchException("Could not find color resource: $name")
}

private val amoledThemeResourcesPatch = resourcePatch {
    execute {
        document(NIGHT_COLORS).use { document ->
            val colors = document.getElementsByTagName("color")
            NIGHT_SURFACE_COLORS.forEach { (name, value) ->
                colors.findByName(name).textContent = value
            }
        }
    }
}

@Suppress("unused")
val amoledThemePatch = bytecodePatch(
    name = "AMOLED dark theme",
    description = "Replaces the dark theme background with pure black.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(amoledThemeResourcesPatch)

    execute {
        // Collect all store locations first, then inject in descending index order so earlier
        // injections do not shift the remaining indices.
        val stores = mutableListOf<Pair<Int, String>>()
        val seenFields = mutableSetOf<String>()
        var clinitMethod: MutableMethod? = null

        COMPOSE_SURFACE_COLORS.forEach { (getter, argb) ->
            val getterFp = darkColorGetterFingerprint(getter)
            val getterIndex = getterFp.instructionMatches.first().index
            val color = getterFp.method.getInstruction<ReferenceInstruction>(getterIndex)
                .reference as FieldReference
            val key = "${color.definingClass}->${color.name}:${color.type}"
            if (!seenFields.add(key)) return@forEach

            val initializer = darkColorInitializerFingerprint(color)
            if (clinitMethod == null) clinitMethod = initializer.method
            val storeIndex = initializer.instructionMatches.first().index
            stores += storeIndex to argb
        }

        val method = clinitMethod ?: return@execute
        stores.sortedByDescending { it.first }.forEach { (index, argb) ->
            val register = method.getInstruction<OneRegisterInstruction>(index).registerA
            method.addInstructions(
                index,
                """
                    const-wide v$register, $argb
                    invoke-static/range { v$register .. v${register + 1} }, $COMPOSE_COLOR_FACTORY
                    move-result-wide v$register
                """.trimIndent(),
            )
        }
    }
}
