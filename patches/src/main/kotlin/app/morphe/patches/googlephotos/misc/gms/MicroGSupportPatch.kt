/**
 * Copyright 2026 De-Vanced
 * https://github.com/RookieEnough/De-Vanced/pull/209
 *
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/googlephotos/misc/gms/GmsCoreSupportPatch.kt
 */
package app.morphe.patches.googlephotos.misc.gms

import app.morphe.patcher.anyInstruction
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.findInstructionIndicesReversedOrThrow
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.googlephotos.misc.extension.sharedExtensionPatch
import app.morphe.patches.googlephotos.misc.gms.Constants.MORPHE_PHOTOS_PACKAGE_NAME
import app.morphe.patches.googlephotos.misc.gms.Constants.PHOTOS_PACKAGE_NAME
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.gms.microGSupportPatch
import app.morphe.util.indexOfFirstInstructionOrThrow
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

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
 * Photos reads flags from the Phenotype provider only if GmsCore is a system app:
 * `(applicationInfo.flags & (FLAG_SYSTEM | FLAG_UPDATED_SYSTEM_APP)) != 0`.
 *
 * MicroG is installed as a user app, so replace the result of the AND with a non-zero value.
 */
private fun bypassPhenotypeFlagSystemCheck() {
    PhenotypeFlagGetFingerprint.methodOrNull?.apply {
        val andIndex = indexOfFirstInstructionOrThrow {
            opcode == Opcode.AND_INT_LIT16 && (this as NarrowLiteralInstruction).narrowLiteral == 129
        }
        val register = getInstruction<OneRegisterInstruction>(andIndex).registerA

        replaceInstruction(andIndex, "const/16 v$register, 0x1")
    }
}

/**
 * FontProvider only accepts a provider signed with a certificate the font request declares, and Photos
 * declares the Google Play Services certificates. Accept any certificate so Photos can use the MicroG
 * fonts provider. The package name of the provider is still checked.
 */
private fun bypassFontProviderCertCheck() {
    FontProviderCertCheckFingerprint.methodOrNull?.apply {
        findInstructionIndicesReversedOrThrow(
            anyInstruction(
                // FontProvider.equalsByteArrayList()
                methodCall(
                    definingClass = "this",
                    parameters = listOf("Ljava/util/List;", "Ljava/util/List;"),
                    returnType = "Z",
                    opcode = Opcode.INVOKE_STATIC,
                ),
                // 7.92.0 has equalsByteArrayList() inlined. The number of certificates is still compared,
                // which passes for a MicroG with a single signer as each declared set has one certificate.
                methodCall(
                    smali = "Ljava/util/Arrays;->equals([B[B)Z",
                    opcode = Opcode.INVOKE_STATIC,
                ),
            )
        ).forEach { index ->
            val register = getInstruction<OneRegisterInstruction>(index + 1).registerA

            replaceInstruction(index + 1, "const/16 v$register, 0x1")
        }
    }
}

private val andIntOpcodes = setOf(
    Opcode.AND_INT,
    Opcode.AND_INT_2ADDR,
    Opcode.AND_INT_LIT8,
    Opcode.AND_INT_LIT16,
)

/**
 * MobileDataDownload rejects a file group if it declares an owner package that is not the package name
 * of the app. File groups from the server declare the original package name, which a renamed app rejects.
 *
 * Replace the result of `hasOwnerPackage()` with false. MobileDataDownload then sets the owner to the
 * package name of the app, which is also what it uses to look up the file group later.
 */
private fun bypassMddOwnerPackageCheck() {
    MddAddFileGroupOwnerCheckFingerprint.matchOrNull()?.let { match ->
        match.method.apply {
            val wrongOwnerIndex = match.instructionMatches.first().index

            // R8 merges unrelated code into this method, so only search close to the log message.
            val hasOwnerIndex = (wrongOwnerIndex downTo maxOf(0, wrongOwnerIndex - 25)).firstOrNull { index ->
                getInstruction(index).opcode in andIntOpcodes &&
                    getInstruction(index + 1).opcode == Opcode.IF_EQZ
            } ?: throw PatchException("Could not find the owner package check in: $this")
            val register = getInstruction<OneRegisterInstruction>(hasOwnerIndex).registerA

            replaceInstruction(hasOwnerIndex, "const/16 v$register, 0x0")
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
