package mob.alarm.solupp.features.common.noteEditor

import android.util.Log

class WordUndoManager {
    val states = mutableListOf<TextState>()
    var currentIndex = -1

    init {
        states.add(TextState("", 0))
        currentIndex = 0
        Log.d("WordUndoManager", "init: states size=${states.size}, currentIndex=$currentIndex")
    }

    fun getCurrentText(): String {
        val text = if (currentIndex >= 0 && currentIndex < states.size) {
            states[currentIndex].text
        } else {
            ""
        }
        Log.d("WordUndoManager", "getCurrentText: index=$currentIndex, text='${text.take(50)}...' (${text.length} chars)")
        return text
    }

    fun getCurrentCursor(): Int {
        val cursor = if (currentIndex >= 0 && currentIndex < states.size) {
            states[currentIndex].cursorPos
        } else {
            0
        }
        Log.d("WordUndoManager", "getCurrentCursor: index=$currentIndex, cursor=$cursor")
        return cursor
    }

    fun clone(): WordUndoManager {
        Log.d("WordUndoManager", "clone: states size=${states.size}, currentIndex=$currentIndex")
        return WordUndoManager().apply {
            states.clear()
            states.addAll(this@WordUndoManager.states)
            currentIndex = this@WordUndoManager.currentIndex
            Log.d("WordUndoManager", "clone: new states size=${states.size}, new currentIndex=$currentIndex")
        }
    }

    fun saveState(text: String, cursorPos: Int = text.length) {
        Log.d("WordUndoManager", "saveState: currentIndex=$currentIndex, states.size=${states.size}, text='${text.take(50)}...' (${text.length} chars), cursor=$cursorPos")

        if (currentIndex < states.lastIndex) {
            val removed = states.size - (currentIndex + 1)
            states.subList(currentIndex + 1, states.size).clear()
            Log.d("WordUndoManager", "saveState: truncated ${removed} states, new size=${states.size}")
        }

        val newState = TextState(text, cursorPos)
        if (states.lastOrNull() != newState) {
            states.add(newState)
            currentIndex = states.lastIndex
            Log.d("WordUndoManager", "saveState: added new state at index=$currentIndex, states.size=${states.size}")
        } else {
            Log.d("WordUndoManager", "saveState: state already exists, skipping duplicate")
        }
    }

    fun saveCurrentStateWithoutTruncating(text: String, cursorPos: Int = text.length) {
        Log.d("WordUndoManager", "saveCurrentStateWithoutTruncating: currentIndex=$currentIndex, states.size=${states.size}, text='${text.take(50)}...' (${text.length} chars), cursor=$cursorPos")

        val newState = TextState(text, cursorPos)
        if (currentIndex >= 0 && currentIndex < states.size && states[currentIndex] != newState) {
            states.add(currentIndex + 1, newState)
            currentIndex++
            Log.d("WordUndoManager", "saveCurrentStateWithoutTruncating: inserted at index=$currentIndex, states.size=${states.size}")
        } else {
            Log.d("WordUndoManager", "saveCurrentStateWithoutTruncating: state unchanged or invalid index, skipping")
        }
    }

    fun undo(): TextState? {
        Log.d("WordUndoManager", "undo: currentIndex=$currentIndex, canUndo=$canUndo")
        if (currentIndex <= 0) {
            Log.d("WordUndoManager", "undo: cannot undo - at beginning")
            return null
        }
        currentIndex--
        val state = states[currentIndex]
        Log.d("WordUndoManager", "undo: new index=$currentIndex, text='${state.text.take(50)}...' (${state.text.length} chars)")
        return state
    }

    fun redo(): TextState? {
        Log.d("WordUndoManager", "redo: currentIndex=$currentIndex, canRedo=$canRedo")
        if (currentIndex >= states.lastIndex) {
            Log.d("WordUndoManager", "redo: cannot redo - at end")
            return null
        }
        currentIndex++
        val state = states[currentIndex]
        Log.d("WordUndoManager", "redo: new index=$currentIndex, text='${state.text.take(50)}...' (${state.text.length} chars)")
        return state
    }

    val canUndo get() = currentIndex > 0
    val canRedo get() = currentIndex < states.lastIndex

    fun undoToLastNewline(): TextState? {
        Log.d("WordUndoManager", "undoToLastNewline: currentIndex=$currentIndex")
        for (i in currentIndex downTo 0) {
            val state = states[i]
            if (state.text.endsWith('\n')) {
                currentIndex = i
                Log.d("WordUndoManager", "undoToLastNewline: found newline at index=$i, text='${state.text.take(50)}...'")
                return state
            }
        }
        Log.d("WordUndoManager", "undoToLastNewline: no newline found")
        return null
    }

    fun clear() {
        Log.d("WordUndoManager", "clear: BEFORE - states.size=${states.size}, currentIndex=$currentIndex")
        states.clear()
        states.add(TextState("", 0))
        currentIndex = 0
        Log.d("WordUndoManager", "clear: AFTER - states.size=${states.size}, currentIndex=$currentIndex")
    }

    // ✅ Debug helper to dump full state
    fun dumpState(tag: String = "WordUndoManager") {
        Log.d(tag, "=== DUMP STATE ===")
        Log.d(tag, "currentIndex: $currentIndex")
        Log.d(tag, "states.size: ${states.size}")
        states.forEachIndexed { index, state ->
            val preview = state.text.take(30).replace("\n", "\\n")
            val suffix = if (state.text.length > 30) "..." else ""
            Log.d(tag, "  [$index] text='$preview$suffix' (${state.text.length} chars), cursor=${state.cursorPos}")
        }
        Log.d(tag, "==================")
    }
}

data class TextState(val text: String, val cursorPos: Int)