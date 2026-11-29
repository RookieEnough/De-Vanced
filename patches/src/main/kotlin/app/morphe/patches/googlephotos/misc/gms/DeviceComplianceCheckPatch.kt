/*
 * Copyright 2026 De-Vanced
 * https://github.com/RookieEnough/De-Vanced
 */

package app.morphe.patches.googlephotos.misc.gms

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch

internal val deviceComplianceCheckPatch = bytecodePatch {
    execute {
        // GmsCore answering "not compliant" closes the app and opens UncertifiedDeviceActivity.
        // A disabled or failed check already returns a future of false, so do the same.
        IpProtectionCheckFingerprint.let {
            val immediateFutureReference = it.instructionMatches.last().getMethodCalled()
            it.method.addInstructions(
                0,
                """
                    sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;
                    invoke-static { v0 }, $immediateFutureReference
                    move-result-object v0
                    return-object v0
                """
            )
        }
    }
}
