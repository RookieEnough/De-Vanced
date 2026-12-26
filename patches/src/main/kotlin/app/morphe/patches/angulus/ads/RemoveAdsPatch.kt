/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/angulus/ads/RemoveAdsPatch.kt
 */
package app.morphe.patches.angulus.ads

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities

@Suppress("unused")
val hideAdsPatch = patch("Hide ads") {
    compatibleWith(AppCompatibilities.ANGULUS)

    execute {
        GetDailyMeasurementCountFingerprint.method.returnEarly(0)
    }
}

