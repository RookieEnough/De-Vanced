/*
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/strava/password/EnablePasswordLoginPatch.kt
 */
package app.morphe.patches.strava.password

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities

@Suppress("unused")
val enablePasswordLoginPatch = patch(
    name = "Enable password login",
    description = "Re-enables password login after having used an OTP code.",
) {
    compatibleWith(AppCompatibilities.STRAVA)

    execute {
        fun Fingerprint.returnTrue() = method.returnEarly(true)

        LogInGetUsePasswordFingerprint.returnTrue()
        EmailChangeGetUsePasswordFingerprint.returnTrue()
    }
}

