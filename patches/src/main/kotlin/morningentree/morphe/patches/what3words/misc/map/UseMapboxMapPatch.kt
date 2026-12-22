package morningentree.morphe.patches.what3words.misc.map

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.what3words.shared.Constants

private const val MAP_TYPE = "Lcom/what3words/preferences/AppPrefsManager\$MapType;"
private const val MAPBOX = "MAPBOX"

@Suppress("unused")
val useMapboxMapPatch = bytecodePatch(
    name = "Use Mapbox map",
    description = "Use Mapbox instead of Google Maps",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        if (mutableClassDefBy(MAP_TYPE).staticFields.none { it.name == MAPBOX }) {
            throw PatchException("Map type enum has no $MAPBOX")
        }

        GetMapTypeFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, $MAP_TYPE->$MAPBOX:$MAP_TYPE
                invoke-virtual { v0 }, $MAP_TYPE->ordinal()I
                move-result v0
                return v0
            """.trimIndent(),
        )
    }
}
