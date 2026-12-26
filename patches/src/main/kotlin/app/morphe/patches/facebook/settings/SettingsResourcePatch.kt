/*
* Copyright 2026 De-Vanced
* [https://github.com/RookieEnough/De-Vanced](https://github.com/RookieEnough/De-Vanced)
*/

package app.morphe.patches.facebook.settings

import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import org.w3c.dom.Element

private const val DEVANCED_SETTINGS_GEAR_DRAWABLE =
    "devanced_settings_gear"

val facebookSettingsResourcePatch = patch(
    description = "Adds the De-Vanced settings activity to Facebook.",
) {
    finalize {
        val settingsGearDrawable =
            resourceFile("res/drawable/$DEVANCED_SETTINGS_GEAR_DRAWABLE.xml", copy = false)
        settingsGearDrawable.parentFile?.mkdirs()
        settingsGearDrawable.writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <vector xmlns:android="http://schemas.android.com/apk/res/android"
                android:width="24dp"
                android:height="24dp"
                android:viewportWidth="24"
                android:viewportHeight="24">
                <!-- De-Vanced native settings gear glyph. -->
                <path
                    android:fillColor="#FFFFFFFF"
                    android:pathData="M19.43,12.98c0.04,-0.32 0.07,-0.65 0.07,-0.98s-0.02,-0.66 -0.07,-0.98l2.11,-1.65c0.19,-0.15 0.24,-0.42 0.12,-0.64l-2,-3.46c-0.12,-0.22 -0.37,-0.31 -0.6,-0.22l-2.49,1c-0.52,-0.4 -1.08,-0.73 -1.69,-0.98L14.5,2.42C14.47,2.18 14.25,2 14,2h-4c-0.25,0 -0.46,0.18 -0.5,0.42L9.12,5.07c-0.61,0.25 -1.18,0.59 -1.69,0.98l-2.49,-1c-0.23,-0.08 -0.48,0 -0.6,0.22l-2,3.46c-0.13,0.22 -0.07,0.49 0.12,0.64l2.11,1.65c-0.04,0.32 -0.08,0.65 -0.08,0.98s0.03,0.66 0.08,0.98l-2.11,1.65c-0.19,0.15 -0.24,0.42 -0.12,0.64l2,3.46c0.12,0.22 0.37,0.31 0.6,0.22l2.49,-1c0.52,0.4 1.08,0.73 1.69,0.98l0.38,2.65c0.04,0.24 0.25,0.42 0.5,0.42h4c0.25,0 0.46,-0.18 0.5,-0.42l0.38,-2.65c0.61,-0.25 1.18,-0.58 1.69,-0.98l2.49,1c0.23,0.08 0.48,0 0.6,-0.22l2,-3.46c0.12,-0.22 0.07,-0.49 -0.12,-0.64l-2.11,-1.65zM12,15.5A3.5,3.5 0,1 1,12,8a3.5,3.5 0,0 1,0,7.5z" />
            </vector>
            """.trimIndent(),
        )

        document("AndroidManifest.xml").use { document ->
            val trackingPermissions = setOf(
                "android.permission.ACCESS_ADSERVICES_AD_ID",
                "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
                "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
                "com.google.android.gms.permission.AD_ID",
            )
            listOf("uses-permission", "uses-permission-sdk-23").forEach { tag ->
                val permissions = document.getElementsByTagName(tag)
                for (index in permissions.length - 1 downTo 0) {
                    val permission = permissions.item(index) as? Element ?: continue
                    if (permission.getAttribute("android:name") in trackingPermissions) {
                        permission.parentNode.removeChild(permission)
                    }
                }
            }

            val application =
                document.getElementsByTagName("application").item(0) as Element
            val activity = document.createElement("activity")
            activity.setAttribute(
                "android:name",
                "app.morphe.extension.facebook.settings.DeVancedSettingsActivity",
            )
            activity.setAttribute("android:label", "De-Vanced Settings")
            activity.setAttribute("android:exported", "true")
            application.appendChild(activity)
        }
    }
}
