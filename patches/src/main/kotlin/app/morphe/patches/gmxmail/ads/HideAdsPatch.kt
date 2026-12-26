/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/gmxmail/ads/HideAdsPatch.kt
 */
package app.morphe.patches.gmxmail.ads

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities

@Suppress("unused")
val hideAdsPatch = patch(
    name = "Hide ads",
    description = "Hides sponsored ads.",
) {
    compatibleWith(AppCompatibilities.GMX_MAIL)

    execute {
        GetAdvertisementStatusFingerprint.method.returnEarly(2)
    }
}

