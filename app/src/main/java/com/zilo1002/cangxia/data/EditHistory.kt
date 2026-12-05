package com.zilo1002.cangxia.data

/**
 * 1.8.9 上一步 / 下一步: a bounded undo / redo history of editor states.
 *
 * The editor records its state a moment after each change settles ([record]); states that [same] says are equal
 * (e.g. only the cursor moved) replace the current entry instead of adding one. [undo] and [redo] are given the
 * live state first, so a change typed just before pressing 上一步 is not lost: it becomes an entry of its own.
 */
class EditHistory<T : Any>(
    private val limit: Int = 100,
    private val same: (T, T) -> Boolean,
) {
    private val undoStack = ArrayDeque<T>()
    private val redoStack = ArrayDeque<T>()

    var current: T? = null
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** True when [live] differs from the last recorded state (a change that is not recorded yet). */
    fun isPending(live: T): Boolean = current?.let { !same(it, live) } ?: false

    /** Starts over from [state] (a freshly loaded letter has nothing to undo). */
    fun reset(state: T) {
        undoStack.clear()
        redoStack.clear()
        current = state
    }

    fun record(state: T) {
        val now = current
        if (now == null || same(now, state)) {
            current = state
            return
        }
        undoStack.addLast(now)
        while (undoStack.size > limit) undoStack.removeFirst()
        redoStack.clear()
        current = state
    }

    /** The state to go back to, or null when there is none. */
    fun undo(live: T): T? {
        record(live)
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current!!)
        current = undoStack.removeLast()
        return current
    }

    /** The state to go forward to, or null when there is none (a new change since the last undo clears it). */
    fun redo(live: T): T? {
        record(live)
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current!!)
        current = redoStack.removeLast()
        return current
    }
}
