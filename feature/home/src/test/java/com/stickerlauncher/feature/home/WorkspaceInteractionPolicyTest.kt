package com.stickerlauncher.feature.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceInteractionPolicyTest {
    @Test
    fun editModeAllowsWorkspaceMutation() {
        assertTrue(WorkspaceInteractionPolicy.canModifyWorkspace(WorkspaceMode.EDIT))
    }

    @Test
    fun lockModeBlocksWorkspaceMutation() {
        assertFalse(WorkspaceInteractionPolicy.canModifyWorkspace(WorkspaceMode.LOCK))
    }
}
