/*
* Copyright 2026 De-Vanced
* [https://github.com/RookieEnough/De-Vanced](https://github.com/RookieEnough/De-Vanced)
*/

package app.morphe.patches.facebook.feed

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getFreeRegisterProvider
import app.morphe.patches.facebook.ads.VideoHomeFeedUnitSectionItemsFingerprint
import app.morphe.patches.facebook.shared.Constants
import app.morphe.patches.shared.misc.extension.sharedExtensionPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private val extensionPatch = sharedExtensionPatch("facebook", false)

private const val HOME_FILTER =
    "Lapp/morphe/extension/facebook/feed/HomeFeedFilter;"

@Suppress("unused")
val cleanHomeFeedPatch = patch(
    name = "Clean Home feed",
    description = "Hides Home Reels panels, the Stories tray, and exact recommendation feed units.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(extensionPatch)

    execute {
        val reelsSection = VideoHomeFeedUnitSectionItemsFingerprint.method
        val sectionReturns = reelsSection.implementation!!.instructions
            .withIndex()
            .filter { (_, instruction) ->
                instruction.opcode == Opcode.RETURN_OBJECT
            }
            .map { (index, instruction) ->
                index to (instruction as OneRegisterInstruction).registerA
            }
        check(sectionReturns.isNotEmpty()) {
            "Home Reels section has no object return"
        }
        sectionReturns.asReversed().forEach { (index, register) ->
            reelsSection.addInstructions(
                index,
                """
                    invoke-static/range {v$register .. v$register}, $HOME_FILTER->filterHomeReelsSection(Ljava/util/ArrayList;)Ljava/util/ArrayList;
                    move-result-object v$register
                """.trimIndent(),
            )
        }
        val storiesEligibility =
            StoriesTrayControllerEligibilityFingerprint.method
        val storyRegister = storiesEligibility
            .getFreeRegisterProvider(0, 1)
            .getFreeRegister4Bit()
        storiesEligibility.addInstructions(
            0,
            """
                invoke-static {}, $HOME_FILTER->shouldHideStoriesTray()Z
                move-result v$storyRegister
                if-eqz v$storyRegister, :morphe_stories_tray_580_continue
                const/4 v$storyRegister, 0x0
                return v$storyRegister
                :morphe_stories_tray_580_continue
                nop
            """.trimIndent(),
        )

        println(
            "[CleanHomeFeed] 580 reelsSection=" +
                VideoHomeFeedUnitSectionItemsFingerprint.classDef.type +
                " stories=" +
                StoriesTrayControllerClassFingerprint.classDef.type,
        )
    }
}

object StoriesTrayControllerClassFingerprint : Fingerprint(
    name = "<init>",
    returnType = "V",
    parameters = listOf(
        "Landroid/content/Context;",
        "Lcom/facebook/api/feedtype/FeedType;",
        "Lcom/facebook/auth/usersession/FbUserSession;",
    ),
    strings = listOf(
        "FbStoriesFeedTrayController.createFbStoriesTrayAdapter",
    ),
)

object StoriesTrayControllerEligibilityFingerprint : Fingerprint(
    classFingerprint = StoriesTrayControllerClassFingerprint,
    returnType = "Z",
    parameters = emptyList(),
    custom = { method, classDef ->
        classDef.methods
            .filter { it.name == "<init>" }
            .any { constructor ->
                constructor.implementation?.instructions?.any { instruction ->
                    val reference =
                        (instruction as? ReferenceInstruction)?.reference
                            as? MethodReference
                    reference?.definingClass == classDef.type &&
                        reference.name == method.name &&
                        reference.returnType == "Z" &&
                        reference.parameterTypes.isEmpty()
                } == true
            }
    },
)
