package com.stickerlauncher.feature.home

enum class WorkspaceMode {
    EDIT,
    LOCK
}

/** Central policy guard; UI state alone must never authorize workspace mutations. */
object WorkspaceInteractionPolicy {
    fun canModifyWorkspace(mode: WorkspaceMode): Boolean =
        mode == WorkspaceMode.EDIT
}
