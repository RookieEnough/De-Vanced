/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/letterboxd/unlock/unlockAppIcons/UnlockAppIconsPatch.kt
 */
package app.morphe.patches.letterboxd.unlock.unlockAppIcons

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities

@Suppress("unused")
val unlockAppIconsPatch = patch(
    name = "Unlock app icons",
) {
    compatibleWith(AppCompatibilities.LETTERBOXD)

    execute {
        GetCanChangeAppIconFingerprint.method.returnEarly(true)
    }
}

