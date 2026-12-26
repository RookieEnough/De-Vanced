/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/photoshopmix/BypassLoginPatch.kt
 */
package app.morphe.patches.photoshopmix

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities

@Suppress("unused")
val bypassLoginPatch = patch(
    name = "Bypass login",
    description = "Allows the use of the app after its discontinuation.",
) {
    compatibleWith(AppCompatibilities.PHOTOSHOP_MIX)

    execute {
        IsLoggedInMethodFingerprint.method.returnEarly(true)

        // Disables these buttons that cause the app to crash while not logged in.
        CcLibButtonClickHandlerMethodFingerprint.method.returnEarly()
        LightroomButtonClickHandlerMethodFingerprint.method.returnEarly()
        CcButtonClickHandlerMethodFingerprint.method.returnEarly()
    }
}

