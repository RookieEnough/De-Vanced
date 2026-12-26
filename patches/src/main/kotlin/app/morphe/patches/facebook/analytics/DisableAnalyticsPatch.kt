/*
* Copyright 2026 De-Vanced
* [https://github.com/RookieEnough/De-Vanced](https://github.com/RookieEnough/De-Vanced)
*/

package app.morphe.patches.facebook.analytics

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.findFreeRegister
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.registersUsed
import app.morphe.patches.facebook.shared.Constants
import app.morphe.patches.shared.misc.extension.sharedExtensionPatch

private val extensionPatch = sharedExtensionPatch("facebook", false)

private const val SETTINGS =
    "Lapp/morphe/extension/facebook/settings/DeVancedSettings;"

private fun MutableMethod.findGuardRegister(index: Int = 0): Int {
    return try {
        findFreeRegister(index)
    } catch (_: IllegalStateException) {
        val instructions = implementation!!.instructions.toList()
        val fallbackIndex = (index + 1).coerceAtMost(instructions.lastIndex)
        findFreeRegister(
            fallbackIndex,
            *instructions[index].registersUsed.toIntArray(),
        )
    }
}

private fun MutableMethod.returnVoidIfAnalyticsDisabled(label: String) {
    val register = findGuardRegister()
    addInstructions(
        0,
        """
            invoke-static {}, $SETTINGS->isAnalyticsDisabled()Z
            move-result v$register
            if-eqz v$register, :$label
            return-void
            :$label
            nop
        """.trimIndent(),
    )
}

private fun MutableMethod.returnFalseIfAnalyticsDisabled(label: String) {
    val register = findGuardRegister()
    addInstructions(
        0,
        """
            invoke-static {}, $SETTINGS->isAnalyticsDisabled()Z
            move-result v$register
            if-eqz v$register, :$label
            const/4 v$register, 0x0
            return v$register
            :$label
            nop
        """.trimIndent(),
    )
}

private fun MutableMethod.returnStartNotStickyIfAnalyticsDisabled(label: String) {
    val register = findGuardRegister()
    addInstructions(
        0,
        """
            invoke-static {}, $SETTINGS->isAnalyticsDisabled()Z
            move-result v$register
            if-eqz v$register, :$label
            const/4 v$register, 0x2
            return v$register
            :$label
            nop
        """.trimIndent(),
    )
}

@Suppress("unused")
val disableAnalyticsPatch = patch(
    name = "Disable analytics and telemetry",
    description = "Blocks Facebook Analytics2, Falco, Papaya, QPL, XAnalytics, crash/trace uploads, and attribution trackers.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(extensionPatch)

    execute {
        var componentHooks = 0
        telemetryComponentClassFingerprints.forEachIndexed { classIndex, fingerprint ->
            val hooksBefore = componentHooks
            fingerprint.classDef.methods.forEach { method ->
                if (method.implementation == null) return@forEach
                when {
                    method.name == "onStartJob" && method.returnType == "Z" -> {
                        method.returnFalseIfAnalyticsDisabled(
                            "telemetry_580_start_${classIndex}_$componentHooks",
                        )
                        componentHooks++
                    }

                    method.name == "onStopJob" && method.returnType == "Z" -> {
                        method.returnFalseIfAnalyticsDisabled(
                            "telemetry_580_stop_${classIndex}_$componentHooks",
                        )
                        componentHooks++
                    }

                    method.name == "onReceive" && method.returnType == "V" -> {
                        method.returnVoidIfAnalyticsDisabled(
                            "telemetry_580_receiver_${classIndex}_$componentHooks",
                        )
                        componentHooks++
                    }

                    (method.name == "onHandleIntent" ||
                        method.name == "onHandleWork") &&
                        method.returnType == "V" -> {
                        method.returnVoidIfAnalyticsDisabled(
                            "telemetry_580_work_${classIndex}_$componentHooks",
                        )
                        componentHooks++
                    }

                    method.name == "onStartCommand" && method.returnType == "I" -> {
                        method.returnStartNotStickyIfAnalyticsDisabled(
                            "telemetry_580_command_${classIndex}_$componentHooks",
                        )
                        componentHooks++
                    }
                }
            }
            check(componentHooks > hooksBefore) {
                "Telemetry component ${fingerprint.classDef.type} has no entry point"
            }
        }
        println(
            "[DisableAnalytics] 580 componentEntrypoints=$componentHooks",
        )
    }
}
