/*
* Copyright 2026 De-Vanced
* [https://github.com/RookieEnough/De-Vanced](https://github.com/RookieEnough/De-Vanced)
*/

package app.morphe.patches.facebook.settings

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getFreeRegisterProvider
import app.morphe.patches.facebook.ads.disableAdsPatch
import app.morphe.patches.facebook.analytics.disableAnalyticsPatch
import app.morphe.patches.facebook.feed.cleanHomeFeedPatch
import app.morphe.patches.facebook.feed.refresh.blockReturnRefreshPatch
import app.morphe.patches.facebook.misc.optimizeFacebookPatch
import app.morphe.patches.facebook.misc.signatureCompatibilityPatch
import app.morphe.patches.facebook.navigation.marketplace.openMarketplaceOnLaunchPatch
import app.morphe.patches.facebook.pip.pictureInPicturePatch
import app.morphe.patches.facebook.quality.mediaQualityPatch
import app.morphe.patches.facebook.shared.Constants
import app.morphe.patches.facebook.theme.amoledThemePatch
import app.morphe.patches.facebook.theme.materialYouThemePatch
import app.morphe.patches.shared.misc.extension.sharedExtensionPatch
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private val extensionPatch = sharedExtensionPatch("facebook", false)

private fun invokeRegisters(instruction: Any): List<Int> = when (instruction) {
    is FiveRegisterInstruction -> listOf(
        instruction.registerC,
        instruction.registerD,
        instruction.registerE,
        instruction.registerF,
        instruction.registerG,
    ).take(instruction.registerCount)

    is RegisterRangeInstruction ->
        (instruction.startRegister until
            instruction.startRegister + instruction.registerCount).toList()

    else -> error("Unsupported invoke register shape")
}

@Suppress("unused")
val facebookSettingsPatch = patch(
    name = "De-Vanced Settings",
    description = "Adds De-Vanced controls to Facebook Profile Settings.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(
        extensionPatch,
        facebookSettingsResourcePatch,
        amoledThemePatch,
        materialYouThemePatch,
        disableAnalyticsPatch,
        disableAdsPatch,
        optimizeFacebookPatch,
        signatureCompatibilityPatch,
        mediaQualityPatch,
        pictureInPicturePatch,
        cleanHomeFeedPatch,
        blockReturnRefreshPatch,
        openMarketplaceOnLaunchPatch,
    )

    execute {
        val onCreate = FacebookSettingsApplicationOnCreateFingerprint.method
        val returnIndex = onCreate.implementation!!.instructions
            .indexOfLast { instruction -> instruction.opcode == Opcode.RETURN_VOID }
        check(returnIndex >= 0) {
            "FacebookApplication.onCreate return was not resolved"
        }
        onCreate.addInstructions(
            returnIndex,
            """
                invoke-static {p0}, Lapp/morphe/extension/facebook/settings/DeVancedSettings;->initialize(Landroid/app/Application;)V
            """.trimIndent(),
        )

        val dataDiffRender = FacebookDataDiffRenderFingerprint.method
        val dataDiffCast = dataDiffRender.implementation!!.instructions
            .withIndex()
            .filter { (_, instruction) ->
                instruction.opcode == Opcode.CHECK_CAST &&
                    (instruction as? ReferenceInstruction)
                        ?.reference
                        ?.toString() == dataDiffRender.definingClass
            }
            .getOrNull(1)
            ?: error("Facebook ${packageMetadata.versionName} data diff section was not resolved")
        val dataDiffRegister =
            (dataDiffCast.value as OneRegisterInstruction).registerA
        dataDiffRender.addInstructions(
            dataDiffCast.index + 1,
            """
                invoke-static/range {v$dataDiffRegister .. v$dataDiffRegister}, Lapp/morphe/extension/facebook/settings/DeVancedSettings;->appendNativeDataDiffAction(Ljava/lang/Object;)V
            """.trimIndent(),
        )

        val nativeActionDispatch =
            FacebookNativeProfileActionDispatchFingerprint.method
        val actionRegister = nativeActionDispatch
            .getFreeRegisterProvider(0, 1)
            .getFreeRegister()
        val modelParameter = if (
            AccessFlags.STATIC.isSet(nativeActionDispatch.accessFlags)
        ) {
            "p8"
        } else {
            "p9"
        }
        nativeActionDispatch.addInstructions(
            0,
            """
                move-object/from16 v$actionRegister, $modelParameter
                invoke-static/range {v$actionRegister .. v$actionRegister}, Lapp/morphe/extension/facebook/settings/DeVancedSettings;->dispatchNativeProfileClickForRvr(Ljava/lang/Object;)Z
                move-result v$actionRegister
                if-eqz v$actionRegister, :morphe_devanced_native_action_continue
                return-void
                :morphe_devanced_native_action_continue
                nop
            """.trimIndent(),
        )

        val nativeRowRender =
            FacebookNativeProfileRowRenderFingerprint.method
        val rowInstructions =
            nativeRowRender.implementation!!.instructions.toList()
        val modelType =
            nativeRowRender.parameterTypes[3].toString()
        val labelIndex = rowInstructions.withIndex()
            .firstOrNull { (_, instruction) ->
                if (instruction.opcode != Opcode.INVOKE_VIRTUAL) {
                    return@firstOrNull false
                }
                val reference =
                    (instruction as? ReferenceInstruction)
                        ?.reference as? MethodReference
                        ?: return@firstOrNull false
                reference.name == "A04" &&
                    reference.returnType == "Ljava/lang/String;" &&
                    reference.parameterTypes.size == 2 &&
                    reference.parameterTypes[1].toString() == modelType
            }?.index
            ?: error("Facebook ${packageMetadata.versionName} profile row label was not resolved")
        val labelRegisters =
            invokeRegisters(rowInstructions[labelIndex])
        val modelRegister = labelRegisters.last()
        val labelResult =
            (rowInstructions[labelIndex + 1] as OneRegisterInstruction)
                .registerA

        val drawableIndex = rowInstructions.withIndex()
            .firstOrNull { (_, instruction) ->
                if (instruction.opcode != Opcode.INVOKE_INTERFACE) {
                    return@firstOrNull false
                }
                val reference =
                    (instruction as? ReferenceInstruction)
                        ?.reference as? MethodReference
                        ?: return@firstOrNull false
                reference.returnType ==
                    "Landroid/graphics/drawable/Drawable;" &&
                    reference.parameterTypes.size == 4 &&
                    reference.parameterTypes[0].toString() ==
                    "Landroid/content/Context;"
            }?.index
            ?: error("Facebook ${packageMetadata.versionName} profile row drawable was not resolved")
        check(drawableIndex > labelIndex) {
            "Facebook ${packageMetadata.versionName} profile row order changed"
        }
        val drawableRegisters =
            invokeRegisters(rowInstructions[drawableIndex])
        val contextRegister = drawableRegisters[1]
        val drawableResult =
            (rowInstructions[drawableIndex + 1] as OneRegisterInstruction)
                .registerA

        check(
            drawableResult == modelRegister + 1 &&
                contextRegister == drawableResult + 1
        ) {
            "Facebook ${packageMetadata.versionName} native row register order changed"
        }
        nativeRowRender.addInstructions(
            drawableIndex + 2,
            """
                invoke-static/range {v$modelRegister .. v$contextRegister}, Lapp/morphe/extension/facebook/settings/DeVancedSettings;->overrideNativeProfileDrawableRange(Ljava/lang/Object;Landroid/graphics/drawable/Drawable;Landroid/content/Context;)Landroid/graphics/drawable/Drawable;
                move-result-object v$drawableResult
            """.trimIndent(),
        )

        check(labelResult < 16 && modelRegister < 16) {
            "Facebook ${packageMetadata.versionName} label registers exceed 4-bit encoding"
        }
        nativeRowRender.addInstructions(
            labelIndex + 2,
            """
                invoke-static {v$labelResult, v$modelRegister}, Lapp/morphe/extension/facebook/settings/DeVancedSettings;->overrideProfileActionLabel(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;
                move-result-object v$labelResult
            """.trimIndent(),
        )

        println(
            "[Settings${packageMetadata.versionName}] dataDiff=${dataDiffRender.definingClass} " +
                "row=${nativeRowRender.definingClass} " +
                "dispatch=${nativeActionDispatch.definingClass}",
        )
    }
}

object FacebookSettingsApplicationOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/katana/app/FacebookApplication;",
    name = "onCreate",
    returnType = "V",
    parameters = emptyList(),
)

object FacebookNativeProfileActionDispatchFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(
        "Landroid/view/View;",
        "Lcom/facebook/auth/usersession/FbUserSession;",
        "L",
        "L",
        "L",
        "L",
        "L",
        "L",
        "L",
        "Lcom/facebook/xapp/messaging/feature/profiledirectory/model/ProfileDirectorySummary;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Z",
    ),
    strings = listOf(
        "ProfileDynamicActionBarHandler:NullActionType",
    ),
)

object FacebookNativeProfileRowRenderFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf(
        "L",
        "L",
        "L",
        "L",
        "I",
        "Z",
    ),
    strings = listOf(
        "null cannot be cast to non-null type @[GraphQLProfileActionType] kotlin.String",
    ),
)

object FacebookDataDiffRenderFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(
        "L",
        "L",
        "L",
        "L",
    ),
    strings = listOf(
        "sections.calculateDiff",
    ),
)
