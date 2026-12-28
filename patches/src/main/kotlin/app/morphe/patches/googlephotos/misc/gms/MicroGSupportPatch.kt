/**
 * Copyright 2026 De-Vanced
 * https://github.com/RookieEnough/De-Vanced/pull/209
 *
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/googlephotos/misc/gms/GmsCoreSupportPatch.kt
 */
package app.morphe.patches.googlephotos.misc.gms

import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.returnEarly
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import app.morphe.patches.googlephotos.misc.extension.sharedExtensionPatch
import app.morphe.patches.googlephotos.misc.gms.Constants.MORPHE_PHOTOS_PACKAGE_NAME
import app.morphe.patches.googlephotos.misc.gms.Constants.PHOTOS_PACKAGE_NAME
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.gms.microGSupportPatch

@Suppress("unused")
val microGSupportPatch = microGSupportPatch(
    fromPackageName = PHOTOS_PACKAGE_NAME,
    toPackageName = MORPHE_PHOTOS_PACKAGE_NAME,
    mainActivityOnCreateFingerprint = HomeActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    microGSupportResourcePatchFactory = ::microGSupportResourcePatch,
    executeBlock = {
        // Photos' bundled Google Play Services availability check rejects GmsCore's signature.
        // Returning SUCCESS keeps account/profile initialization and Maps-backed views usable.
        IsGooglePlayServicesAvailableFingerprint.methodOrNull?.returnEarly(0)

        bypassPhenotypeFlagSystemCheck()
        bypassFontProviderCertCheck()
        bypassMddOwnerPackageCheck()
    },
) {
    dependsOn(deviceComplianceCheckPatch)
    compatibleWith(AppCompatibilities.GOOGLE_PHOTOS)
}

/**
 * Bypasses PhenotypeFlag's `(flags & 129) != 0` system-app check so Photos queries MicroG-RE natively.
 */
private fun bypassPhenotypeFlagSystemCheck() {
    val method = PhenotypeFlagGetFingerprint.methodOrNull ?: return
    val instructions = method.instructions
    val andIndex = instructions.indexOfFirst { instruction ->
        (instruction.opcode == Opcode.AND_INT_LIT16 || instruction.opcode == Opcode.AND_INT_LIT8) &&
            (instruction as? NarrowLiteralInstruction)?.narrowLiteral == 129
    }
    if (andIndex == -1) return

    val register = (instructions[andIndex] as OneRegisterInstruction).registerA
    method.replaceInstruction(andIndex, "const/4 v$register, 0x1")

    val ifIndex = instructions.subList(andIndex, minOf(instructions.size, andIndex + 5))
        .indexOfFirst { it.opcode == Opcode.IF_EQZ }
    if (ifIndex != -1) {
        method.replaceInstruction(andIndex + ifIndex, "nop")
    }
}

/**
 * Bypasses `androidx.core.provider.FontProvider` GMS certificate verification so Photos can
 * query MicroG-RE's `FontsProvider` (`*.android.gms.fonts`).
 */
private fun bypassFontProviderCertCheck() {
    val method = FontProviderCertCheckFingerprint.methodOrNull ?: return
    val instructions = method.instructions.toList()
    var patched = false
    for (index in 0 until instructions.size - 1) {
        val insn = instructions[index]
        if (insn.opcode != Opcode.INVOKE_STATIC ||
            instructions[index + 1].opcode != Opcode.MOVE_RESULT
        ) {
            continue
        }
        val ref = insn.getReference<MethodReference>() ?: continue
        val isHelperCall = ref.definingClass == method.definingClass &&
            ref.returnType == "Z" &&
            ref.parameterTypes == listOf("Ljava/util/List;", "Ljava/util/List;")
        if (isHelperCall) {
            val register = (instructions[index + 1] as OneRegisterInstruction).registerA
            method.replaceInstruction(index + 1, "const/16 v$register, 0x1")
            patched = true
        }
    }
    if (patched) return

    // Older builds (e.g. 7.92.0) inline equalsByteArrayList into getProvider, leaving Arrays.equals([B, [B).
    for (index in 0 until instructions.size - 1) {
        val insn = instructions[index]
        if (insn.opcode != Opcode.INVOKE_STATIC ||
            instructions[index + 1].opcode != Opcode.MOVE_RESULT
        ) {
            continue
        }
        val ref = insn.getReference<MethodReference>() ?: continue
        if (ref.definingClass == "Ljava/util/Arrays;" &&
            ref.name == "equals" &&
            ref.returnType == "Z" &&
            ref.parameterTypes == listOf("[B", "[B")
        ) {
            val register = (instructions[index + 1] as OneRegisterInstruction).registerA
            method.replaceInstruction(index + 1, "const/16 v$register, 0x1")
        }
    }
}

/**
 * Bypasses MobileDataDownload `DataFileGroup.owner_package != Context.getPackageName()` so cloned
 * Photos packages accept server-synced MDD file groups instead of staying at 0 MB.
 */
private fun bypassMddOwnerPackageCheck() {
    val method = MddAddFileGroupOwnerCheckFingerprint.methodOrNull ?: return
    val instructions = method.instructions.toList()
    val wrongOwnerIndex = instructions.indexOfFirst { insn ->
        insn.getReference<StringReference>()?.string ==
            "%s: Added group = '%s' with wrong owner package: '%s' v.s. '%s' "
    }
    if (wrongOwnerIndex == -1) return

    val start = maxOf(0, wrongOwnerIndex - 20)
    for (i in wrongOwnerIndex - 1 downTo start) {
        if (instructions[i].opcode != Opcode.IF_EQZ || i == 0) continue
        val prev = instructions[i - 1]
        if (prev.opcode == Opcode.AND_INT_2ADDR ||
            prev.opcode == Opcode.AND_INT_LIT8 ||
            prev.opcode == Opcode.AND_INT_LIT16 ||
            prev.opcode == Opcode.AND_INT
        ) {
            val reg = (prev as OneRegisterInstruction).registerA
            method.replaceInstruction(i - 1, "const/4 v$reg, 0x0")
            break
        }
    }
}

private fun microGSupportResourcePatch(appPermissionReplacements: MutableMap<String, String>) =
    app.morphe.patches.shared.misc.gms.microGSupportResourcePatch(
        fromPackageName = PHOTOS_PACKAGE_NAME,
        toPackageName = MORPHE_PHOTOS_PACKAGE_NAME,
        spoofedPackageSignature = "24bb24c05e47e0aefa68a58a766179d9b613a600",
        appPermissionReplacements = appPermissionReplacements,
    )
