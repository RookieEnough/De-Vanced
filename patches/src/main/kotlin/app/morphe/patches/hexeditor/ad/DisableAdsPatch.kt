/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/hexeditor/ad/DisableAdsPatch.kt
 */
package app.morphe.patches.hexeditor.ad

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities

@Suppress("unused")
val disableAdsPatch = patch("Disable ads") {
    compatibleWith(AppCompatibilities.HEX_EDITOR)

    execute {
        PrimaryAdsMethodFingerprint.methodOrNull?.returnEarly(true)
    }
}

