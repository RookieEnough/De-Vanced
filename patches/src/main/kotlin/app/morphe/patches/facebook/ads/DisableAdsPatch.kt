/*
* Copyright 2026 De-Vanced
* [https://github.com/RookieEnough/De-Vanced](https://github.com/RookieEnough/De-Vanced)
*/

package app.morphe.patches.facebook.ads

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.findFreeRegister
import app.morphe.patcher.util.getFreeRegisterProvider
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.registersUsed
import app.morphe.patcher.util.smali.ExternalLabel
import app.morphe.patches.facebook.shared.Constants
import app.morphe.patches.shared.misc.extension.sharedExtensionPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private val extensionPatch = sharedExtensionPatch("facebook", false)

private const val HOME_FILTER =
    "Lapp/morphe/extension/facebook/feed/HomeFeedFilter;"
private const val AI_FILTER =
    "Lapp/morphe/extension/facebook/AiContentFilter;"
private const val SETTINGS =
    "Lapp/morphe/extension/facebook/settings/DeVancedSettings;"

private fun MutableMethod.findGuardRegister(index: Int = 0): Int {
    return try {
        findFreeRegister(index)
    } catch (_: IllegalStateException) {
        val instructions = implementation!!.instructions.toList()
        val fallbackIndex = (index + 1).coerceAtMost(instructions.lastIndex)
        findFreeRegister(
            fallbackIndex,
            *instructions[index].registersUsed.toIntArray(),
        )
    }
}

private fun MutableMethod.returnNullIfAdsDisabled(label: String) {
    val register = findGuardRegister()
    addInstructions(
        0,
        """
            invoke-static {}, $SETTINGS->isAdsDisabled()Z
            move-result v$register
            if-eqz v$register, :$label
            const/4 v$register, 0x0
            return-object v$register
            :$label
            nop
        """.trimIndent(),
    )
}

private fun MutableMethod.filterAiItemsBeforeReturn(filterMethod: String) {
    val instructions = implementation!!.instructions.toList()
    val returnIndices = instructions.withIndex()
        .filter { (_, instruction) -> instruction.opcode == Opcode.RETURN_OBJECT }
        .map { (index, _) -> index }
    check(returnIndices.isNotEmpty()) {
        "AI list filter target has no object return: $this"
    }

    returnIndices.asReversed().forEach { index ->
        val register = (instructions[index] as OneRegisterInstruction).registerA
        addInstructions(
            index,
            """
                invoke-static/range {v$register .. v$register}, $AI_FILTER->$filterMethod(Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object v$register
                check-cast v$register, $returnType
            """.trimIndent(),
        )
    }
}

private fun MutableMethod.rejectReelsFeedItem(label: String) {
    val register = findGuardRegister()
    check(register <= 15) {
        "580 Reels feed-item guard requires a 4-bit register"
    }
    addInstructions(
        0,
        """
            move-object/from16 v$register, p1
            invoke-static {v$register}, $AI_FILTER->shouldRejectReelsFeedItem(Ljava/lang/Object;)Z
            move-result v$register
            if-eqz v$register, :$label
            return-void
            :$label
            nop
        """.trimIndent(),
    )
}

private fun MutableMethod.filterReelsCollectionParameter(parameter: String) {
    val register = findGuardRegister()
    check(register <= 15) {
        "Reels collection filter requires a 4-bit register"
    }
    addInstructions(
        0,
        """
            move-object/from16 v$register, $parameter
            invoke-static {v$register}, $AI_FILTER->filterReelsSemanticCollection(Ljava/lang/Object;)Ljava/lang/Object;
            move-result-object v$register
            check-cast v$register, Ljava/util/Collection;
            move-object/from16 $parameter, v$register
        """.trimIndent(),
    )
}

private fun MutableMethod.filterReelsFeedCollectionParameter(
    parameter: String,
) {
    val register = findGuardRegister()
    check(register <= 15) {
        "580 Reels feed-collection filter requires a 4-bit register"
    }
    addInstructions(
        0,
        """
            move-object/from16 v$register, $parameter
            invoke-static {v$register}, $AI_FILTER->filterReelsFeedCollection(Ljava/lang/Object;)Ljava/lang/Object;
            move-result-object v$register
            check-cast v$register, Ljava/util/Collection;
            move-object/from16 $parameter, v$register
        """.trimIndent(),
    )
}

private fun MutableMethod.rejectReelsReplacement(label: String) {
    val register = findGuardRegister()
    check(register <= 15) {
        "Reels replacement AI guard requires a 4-bit register"
    }
    addInstructions(
        0,
        """
            move-object/from16 v$register, p1
            invoke-static {v$register}, $AI_FILTER->shouldRejectReelsItem(Ljava/lang/Object;)Z
            move-result v$register
            if-eqz v$register, :$label
            const/4 v$register, 0x0
            return v$register
            :$label
            nop
        """.trimIndent(),
    )
}

private fun MutableMethod.finishActivityIfAdsDisabled(
    index: Int,
    label: String,
) {
    val register = findGuardRegister(index)
    check(register <= 15) {
        "Activity ad guard requires a 4-bit register"
    }
    addInstructions(
        index,
        """
            invoke-static {}, $SETTINGS->isAdsDisabled()Z
            move-result v$register
            if-eqz v$register, :$label
            move-object/from16 v$register, p0
            invoke-virtual {v$register}, Landroid/app/Activity;->finish()V
            return-void
            :$label
            nop
        """.trimIndent(),
    )
}

/**
 * Comprehensive Facebook ad removal.
 *
 * Every hook is anchored to an internal model/component/query identifier or a
 * narrow method shape. Localized UI labels and generic strings such as "ad",
 * "promoted", "suggested", and "midcard" are intentionally not used.
 */
@Suppress("unused")
val disableAdsPatch = patch(
    name = "Disable all ads",
    description = "Blocks Facebook sponsored feed units, Stories ads, Reels ads, Marketplace ads, and Instant Games/Audience Network ads.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(extensionPatch)

    execute {
        val feedInsert = FeedUnitCollectionInsertFingerprint.method
        val originalInstruction = feedInsert.getInstruction(0)
        val free = feedInsert.getFreeRegisterProvider(0, 2)
        val managerRegister = free.getFreeRegister4Bit()
        val edgeRegister = free.getFreeRegister4Bit()
        check(managerRegister <= 15 && edgeRegister <= 15) {
            "580 feed guard requires two 4-bit registers"
        }
        feedInsert.addInstructionsWithLabels(
            0,
            """
                move-object/from16 v$managerRegister, p0
                move-object/from16 v$edgeRegister, p2
                invoke-static {v$managerRegister, v$edgeRegister}, $HOME_FILTER->shouldDropEdge(Ljava/lang/Object;Ljava/lang/Object;)Z
                move-result v$managerRegister
                if-eqz v$managerRegister, :keep
                const/4 v$managerRegister, 0x1
                return v$managerRegister
            """.trimIndent(),
            ExternalLabel("keep", originalInstruction),
        )

        ReelsItemCollectionAdd580Fingerprint.method
            .rejectReelsFeedItem("reels_feed_single_580")

        ReelsItemCollectionAddAll580Fingerprint.method
            .filterReelsFeedCollectionParameter("p1")

        ReelsItemCollectionAddAllAtIndex580Fingerprint.method
            .filterReelsFeedCollectionParameter("p2")

        Reels580AdsRootRenderFingerprint.method
            .returnNullIfAdsDisabled("reels_ads_root_580")

        Reels580BannerAdsRenderFingerprint.method
            .returnNullIfAdsDisabled("reels_ads_banner_580")

        Reels580RealTimeIntentRenderFingerprint.method
            .returnNullIfAdsDisabled("reels_ads_realtime_580")

        Reels580SponsoredInfoRowFingerprint.method
            .returnNullIfAdsDisabled("reels_ads_info_row_580")

        ReelsCollectionBulkInsertFingerprint.method
            .filterReelsCollectionParameter("p1")

        ReelsCollectionReplaceFingerprint.method
            .rejectReelsReplacement("ai_reels_replace_580")

        VideoHomeFeedUnitSectionItemsFingerprint.method
            .filterAiItemsBeforeReturn("filterReelsList")

        StoryBucketCardsFingerprint.method
            .filterAiItemsBeforeReturn("filterList")

        AudienceNetworkRemoteActivityCreateFingerprint.method
            .finishActivityIfAdsDisabled(0, "audience_580_continue")
    }
}
