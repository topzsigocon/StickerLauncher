package com.stickerlauncher.engine.sticker

import java.util.ArrayDeque

/** Immutable snapshot history. A new edit clears the redo branch. */
class StickerHistory<T>(initial: T, private val capacity: Int = 50) {
    private val undoStack = ArrayDeque<T>().apply { addLast(initial) }
    private val redoStack = ArrayDeque<T>()

    val canUndo: Boolean get() = undoStack.size > 1
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val current: T get() = undoStack.last()

    fun commit(value: T) {
        if (value == current) return
        undoStack.addLast(value)
        while (undoStack.size > capacity.coerceAtLeast(2)) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(): T {
        if (canUndo) redoStack.addLast(undoStack.removeLast())
        return current
    }

    fun redo(): T {
        if (canRedo) undoStack.addLast(redoStack.removeLast())
        return current
    }
}
