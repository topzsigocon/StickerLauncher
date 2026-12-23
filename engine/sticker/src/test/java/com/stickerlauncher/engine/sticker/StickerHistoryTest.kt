package com.stickerlauncher.engine.sticker

import org.junit.Assert.*
import org.junit.Test

class StickerHistoryTest {
    @Test fun undoRedoAndBranchInvalidation() {
        val history = StickerHistory("A")
        history.commit("B")
        history.commit("C")
        assertEquals("B", history.undo())
        assertEquals("C", history.redo())
        history.undo()
        history.commit("D")
        assertFalse(history.canRedo)
        assertEquals("D", history.current)
    }

    @Test fun historyRespectsCapacity() {
        val history = StickerHistory(0, capacity = 3)
        history.commit(1); history.commit(2); history.commit(3); history.commit(4)
        assertEquals(4, history.undo())
        assertEquals(3, history.undo())
        assertFalse(history.canUndo)
    }
}
