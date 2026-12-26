/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/photomath/detection/deviceid/SpoofDeviceIdPatch.kt
 */
package app.morphe.patches.photomath.detection.deviceid

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.photomath.detection.signature.signatureDetectionPatch
import app.morphe.patches.shared.compat.AppCompatibilities
import kotlin.random.Random

@Suppress("unused")
val getDeviceIdPatch = patch(
    name = "Spoof device ID",
    description = "Spoofs device ID to mitigate manual bans by developers.",
) {
    dependsOn(signatureDetectionPatch)

    compatibleWith(AppCompatibilities.PHOTOMATH)

    execute {
        GetDeviceIdFingerprint.method.returnEarly(Random.nextLong().toString(16))
    }
}

