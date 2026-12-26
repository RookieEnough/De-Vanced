/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/googlephotos/misc/gms/GmsCoreSupportPatch.kt
 */
package app.morphe.patches.googlephotos.misc.gms

import app.morphe.patcher.util.returnEarly
import app.morphe.patches.googlephotos.misc.extension.sharedExtensionPatch
import app.morphe.patches.googlephotos.misc.gms.Constants.MORPHE_PHOTOS_PACKAGE_NAME
import app.morphe.patches.googlephotos.misc.gms.Constants.PHOTOS_PACKAGE_NAME
import app.morphe.patches.googlephotos.misc.login.selectedAccountPatch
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
    },
) {
    dependsOn(selectedAccountPatch, deviceComplianceCheckPatch)
    compatibleWith(AppCompatibilities.GOOGLE_PHOTOS)
}

private fun microGSupportResourcePatch(appPermissionReplacements: MutableMap<String, String>) =
    app.morphe.patches.shared.misc.gms.microGSupportResourcePatch(
        fromPackageName = PHOTOS_PACKAGE_NAME,
        toPackageName = MORPHE_PHOTOS_PACKAGE_NAME,
        spoofedPackageSignature = "24bb24c05e47e0aefa68a58a766179d9b613a600",
        appPermissionReplacements = appPermissionReplacements,
    )
