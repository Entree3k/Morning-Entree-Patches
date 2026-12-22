package morningentree.morphe.patches.groundnews.misc.ads

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import morningentree.morphe.patches.groundnews.shared.Constants
import morningentree.morphe.util.ensureRegisterCount

private var adHosts: String? = null

private val articleAdHostsPatch = rawResourcePatch {
    execute {
        adHosts = get("assets/hosts").readLines()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .onEach { require(it.all { character -> character.isLetterOrDigit() || character in ".-" }) }
            .distinct()
            .joinToString("\\n")
        require(!adHosts.isNullOrEmpty()) { "Article ad host list is empty" }
    }
}

@Suppress("unused")
val removeArticleAdsPatch = bytecodePatch(
    name = "Remove article ads",
    description = "Blocks advertising hosts in the in-app article browser.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(articleAdHostsPatch)

    execute {
        val hosts = adHosts ?: throw PatchException("Article ad host list was not loaded")

        val initializerClass = AdBlockerInitializerFingerprint.originalClassDef
        val hostsField = initializerClass.fields.single { it.type == "Ljava/util/Set;" }
        val hostsRef = "${hostsField.definingClass}->${hostsField.name}:${hostsField.type}"

        AdBlockerInitializerFingerprint.method.apply {
            val originalRegisters = implementation!!.registerCount
            ensureRegisterCount(originalRegisters + 2)
            val r0 = "v$originalRegisters"
            val r1 = "v${originalRegisters + 1}"
            val insertionIndex = implementation!!.instructions.count() - 1

            addInstructions(
                insertionIndex,
                """
                    const-string $r0, "$hosts"
                    const-string $r1, "\n"
                    invoke-virtual { $r0, $r1 }, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;
                    move-result-object $r0
                    invoke-static { $r0 }, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;
                    move-result-object $r0
                    sget-object $r1, $hostsRef
                    invoke-interface { $r1, $r0 }, Ljava/util/Set;->addAll(Ljava/util/Collection;)Z
                """.trimIndent(),
            )
        }
    }
}
