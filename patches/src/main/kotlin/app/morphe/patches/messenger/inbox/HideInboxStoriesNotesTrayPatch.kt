package app.morphe.patches.messenger.inbox

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.morphe.patches.shared.compat.AppCompatibilities

@Suppress("unused")
val hideInboxStoriesNotesTrayPatch = patch(
    name = "Hide inbox stories and notes tray",
    description = "Hides the stories and notes horizontal tray at the top of the inbox.",
) {
    compatibleWith(AppCompatibilities.MESSENGER)

    execute {
        FriendsInboxTrayFingerprint.method.addInstructions(
            0,
            """
                const/4 v0, 0x0
                return v0
            """.trimIndent()
        )
    }
}
