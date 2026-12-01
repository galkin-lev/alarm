//package mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor
//
//import android.util.Log
//import androidx.compose.ui.text.TextRange
//import androidx.compose.ui.text.input.TextFieldValue
//

//  maybe will work with guava collection and positional indexes saves
//class PieceTableUndoManager(initialText: String = "") {
//    private val original: String = initialText
//    private val addBuffer = StringBuilder()
//    private var pieces = mutableListOf<Piece>()
//    private val history = mutableListOf<EditOperation>()
//    private var historyIndex = -1
//
//    var cursorPosition: Int = 0
//        set(value) {
//            field = value.coerceIn(0, length)
//        }
//
//    // Session tracking
//    var isInSession: Boolean = false
//        private set
//    var sessionType: String = ""
//        private set
//    var sessionStartText: String = ""
//        private set
//    var sessionStartCursor: Int = 0
//        private set
//
//    fun startSession(type: String, text: String, cursor: Int) {
//        if (!isInSession) {
//            isInSession = true
//            sessionType = type
//            sessionStartText = text
//            sessionStartCursor = cursor
//            // Save the state BEFORE the session starts
//            saveCurrentState()
//            Log.d("PieceTable", "Started $type session, saved state: '$text'")
//        }
//    }
//
//    fun endSession() {
//        if (isInSession) {
//            Log.d("PieceTable", "Ended $sessionType session, accumulated changes: '${sessionStartText}' -> '${getText()}'")
//            isInSession = false
//            sessionType = ""
//            sessionStartText = ""
//            sessionStartCursor = 0
//        }
//    }
//
//    init {
//        if (initialText.isNotEmpty()) {
//            pieces.add(Piece.Source(0, initialText.length))
//        }
//        cursorPosition = initialText.length
//        // Save initial state
//        saveInitialState()
//        Log.d("PieceTable", "Initialized with text: '$initialText', length: ${initialText.length}")
//    }
//
//    private fun saveInitialState() {
//        val operation = EditOperation.Initial(pieces.toList())
//        history.add(operation)
//        historyIndex = 0
//        Log.d("PieceTable", "Saved initial state, history size: ${history.size}")
//    }
//
//    sealed class Piece {
//        abstract val length: Int
//        data class Source(val start: Int, val len: Int) : Piece() {
//            override val length: Int get() = len
//        }
//        data class Add(val start: Int, val len: Int) : Piece() {
//            override val length: Int get() = len
//        }
//    }
//
//    sealed class EditOperation {
//        data class Initial(val pieces: List<Piece>) : EditOperation()
//        data class Insert(
//            val position: Int,
//            val text: String,
//            val beforePieces: List<Piece>,
//            val afterPieces: List<Piece>
//        ) : EditOperation()
//        data class Delete(
//            val start: Int,
//            val end: Int,
//            val deletedText: String,
//            val beforePieces: List<Piece>,
//            val afterPieces: List<Piece>
//        ) : EditOperation()
//        data class Replace(
//            val text: String,
//            val beforePieces: List<Piece>,
//            val afterPieces: List<Piece>
//        ) : EditOperation()
//    }
//
//    // ========== Core Operations ==========
//
//    fun insert(position: Int, text: String) {
//        if (text.isEmpty()) return
//        validatePosition(position)
//        Log.d("PieceTable", "INSERT at $position: '$text'")
//
//        val (before, after) = splitAt(position)
//
//        val addStart = addBuffer.length
//        addBuffer.append(text)
//
//        val oldPieces = pieces.toList()
//        val newPieces = mutableListOf<Piece>()
//        newPieces.addAll(before)
//        newPieces.add(Piece.Add(addStart, text.length))
//        newPieces.addAll(after)
//        pieces = newPieces
//
//        val operation = EditOperation.Insert(
//            position = position,
//            text = text,
//            beforePieces = oldPieces,
//            afterPieces = newPieces.toList()
//        )
//        saveOperation(operation)
//        cursorPosition = position + text.length
//
//        Log.d("PieceTable", "Insert saved, history size: ${history.size}, index: $historyIndex")
//    }
//
//    fun delete(start: Int, end: Int) {
//        if (start >= end) return
//        validatePosition(start)
//        validatePosition(end)
//        Log.d("PieceTable", "DELETE from $start to $end")
//
//        val deletedText = getText(start, end)
//        val (before, after) = splitAt(start, end)
//
//        val oldPieces = pieces.toList()
//        val newPieces = mutableListOf<Piece>()
//        newPieces.addAll(before)
//        newPieces.addAll(after)
//        pieces = newPieces
//
//        val operation = EditOperation.Delete(
//            start = start,
//            end = end,
//            deletedText = deletedText,
//            beforePieces = oldPieces,
//            afterPieces = newPieces.toList()
//        )
//        saveOperation(operation)
//        cursorPosition = start
//
//        Log.d("PieceTable", "Delete saved, history size: ${history.size}, index: $historyIndex")
//    }
//
//    fun replaceAll(text: String) {
//        Log.d("PieceTable", "replaceAll: '$text'")
//        val oldPieces = pieces.toList()
//        val oldText = getText()
//
//        if (oldText == text) {
//            Log.d("PieceTable", "replaceAll: no change")
//            return
//        }
//
//        // Clear all pieces
//        pieces = mutableListOf()
//        addBuffer.clear()
//
//        // Add new text
//        if (text.isNotEmpty()) {
//            val addStart = addBuffer.length
//            addBuffer.append(text)
//            pieces.add(Piece.Add(addStart, text.length))
//        }
//
//        cursorPosition = text.length
//        Log.d("PieceTable", "replaceAll complete, new text: '$text'")
//    }
//
//    // ✅ Save current state for undo
//    fun saveCurrentState() {
//        val currentText = getText()
//        Log.d("PieceTable", "saveCurrentState: currentText='$currentText', historySize=${history.size}")
//
//        if (history.isEmpty()) {
//            // Initial state
//            val operation = EditOperation.Initial(pieces.toList())
//            history.add(operation)
//            historyIndex = 0
//            Log.d("PieceTable", "saveCurrentState: initial state saved")
//            return
//        }
//
//        // Check if we already have this state saved
//        val lastOp = history.lastOrNull()
//        if (lastOp is EditOperation.Replace && lastOp.text == currentText) {
//            Log.d("PieceTable", "saveCurrentState: state already saved")
//            return
//        }
//
//        // Check if the last operation is the same as current state
//        if (lastOp is EditOperation.Initial && lastOp.pieces == pieces) {
//            Log.d("PieceTable", "saveCurrentState: state already saved as initial")
//            return
//        }
//
//        // Truncate future operations if we're in the middle of history
//        if (historyIndex < history.lastIndex) {
//            history.subList(historyIndex + 1, history.size).clear()
//        }
//
//        val operation = EditOperation.Replace(
//            text = currentText,
//            beforePieces = pieces.toList(),
//            afterPieces = pieces.toList()
//        )
//
//        history.add(operation)
//        historyIndex = history.lastIndex
//        Log.d("PieceTable", "saveCurrentState: state saved, history size=${history.size}, index=$historyIndex")
//    }
//
//    fun undo(): Boolean {
//        Log.d("PieceTable", "UNDO called, canUndo: $canUndo, historyIndex: $historyIndex, size: ${history.size}")
//        if (!canUndo) {
//            Log.d("PieceTable", "UNDO: Cannot undo")
//            return false
//        }
//
//        historyIndex--
//        val operation = history[historyIndex]
//        Log.d("PieceTable", "UNDO: Restoring operation at index $historyIndex: $operation")
//
//        when (operation) {
//            is EditOperation.Initial -> {
//                pieces = operation.pieces.toMutableList()
//                cursorPosition = getText().length
//                Log.d("PieceTable", "UNDO: Restored initial state")
//            }
//            is EditOperation.Insert -> {
//                pieces = operation.beforePieces.toMutableList()
//                cursorPosition = operation.position
//                Log.d("PieceTable", "UNDO: Restored insert at ${operation.position}")
//            }
//            is EditOperation.Delete -> {
//                pieces = operation.beforePieces.toMutableList()
//                cursorPosition = operation.start
//                Log.d("PieceTable", "UNDO: Restored delete at ${operation.start}")
//            }
//            is EditOperation.Replace -> {
//                pieces = operation.beforePieces.toMutableList()
//                cursorPosition = getText().length
//                Log.d("PieceTable", "UNDO: Restored replace")
//            }
//        }
//
//        Log.d("PieceTable", "UNDO: New text: '${getText()}', cursor: $cursorPosition")
//        return true
//    }
//
//    fun redo(): Boolean {
//        Log.d("PieceTable", "REDO called, canRedo: $canRedo, historyIndex: $historyIndex, size: ${history.size}")
//        if (!canRedo) {
//            Log.d("PieceTable", "REDO: Cannot redo")
//            return false
//        }
//
//        historyIndex++
//        val operation = history[historyIndex]
//        Log.d("PieceTable", "REDO: Restoring operation at index $historyIndex: $operation")
//
//        when (operation) {
//            is EditOperation.Initial -> {
//                pieces = operation.pieces.toMutableList()
//                cursorPosition = getText().length
//                Log.d("PieceTable", "REDO: Restored initial state")
//            }
//            is EditOperation.Insert -> {
//                pieces = operation.afterPieces.toMutableList()
//                cursorPosition = operation.position + operation.text.length
//                Log.d("PieceTable", "REDO: Restored insert at ${operation.position}")
//            }
//            is EditOperation.Delete -> {
//                pieces = operation.afterPieces.toMutableList()
//                cursorPosition = operation.start
//                Log.d("PieceTable", "REDO: Restored delete at ${operation.start}")
//            }
//            is EditOperation.Replace -> {
//                pieces = operation.afterPieces.toMutableList()
//                cursorPosition = getText().length
//                Log.d("PieceTable", "REDO: Restored replace")
//            }
//        }
//
//        Log.d("PieceTable", "REDO: New text: '${getText()}', cursor: $cursorPosition")
//        return true
//    }
//
//    // ========== Text Operations ==========
//
//    fun getText(): String {
//        return buildString {
//            for (piece in pieces) {
//                when (piece) {
//                    is Piece.Source -> append(original, piece.start, piece.start + piece.len)
//                    is Piece.Add -> append(addBuffer, piece.start, piece.start + piece.len)
//                }
//            }
//        }
//    }
//
//    fun getText(start: Int, end: Int): String {
//        if (start < 0 || end > length || start >= end) return ""
//        val fullText = getText()
//        return fullText.substring(start, end)
//    }
//
//    val length: Int get() = pieces.sumOf { it.length }
//
//    fun getTextFieldValue(): TextFieldValue {
//        return TextFieldValue(getText(), TextRange(cursorPosition))
//    }
//
//    fun getTextFieldValue(cursor: Int): TextFieldValue {
//        return TextFieldValue(getText(), TextRange(cursor))
//    }
//
//    // ========== Debug Helpers ==========
//
//    fun getHistorySize(): Int = history.size
//    fun getHistoryIndex(): Int = historyIndex
//
//    // ========== Private Helpers ==========
//
//    private fun validatePosition(position: Int) {
//        require(position in 0..length) { "Position $position out of bounds (0..$length)" }
//    }
//
//    private fun splitAt(position: Int): Pair<List<Piece>, List<Piece>> {
//        var pos = 0
//        val before = mutableListOf<Piece>()
//        val after = mutableListOf<Piece>()
//
//        for (piece in pieces) {
//            val len = piece.length
//            if (pos + len <= position) {
//                before.add(piece)
//            } else if (pos >= position) {
//                after.add(piece)
//            } else {
//                val splitPos = position - pos
//                when (piece) {
//                    is Piece.Source -> {
//                        before.add(Piece.Source(piece.start, splitPos))
//                        after.add(Piece.Source(piece.start + splitPos, len - splitPos))
//                    }
//                    is Piece.Add -> {
//                        before.add(Piece.Add(piece.start, splitPos))
//                        after.add(Piece.Add(piece.start + splitPos, len - splitPos))
//                    }
//                }
//            }
//            pos += len
//        }
//        return Pair(before, after)
//    }
//
//    private fun splitAt(start: Int, end: Int): Pair<List<Piece>, List<Piece>> {
//        val (before, rest) = splitAt(start)
//        var pos = 0
//        val middle = mutableListOf<Piece>()
//        val after = mutableListOf<Piece>()
//
//        for (piece in rest) {
//            val len = piece.length
//            val splitPos = end - start
//            if (pos + len <= splitPos) {
//                middle.add(piece)
//            } else if (pos >= splitPos) {
//                after.add(piece)
//            } else {
//                val localSplit = splitPos - pos
//                when (piece) {
//                    is Piece.Source -> {
//                        middle.add(Piece.Source(piece.start, localSplit))
//                        after.add(Piece.Source(piece.start + localSplit, len - localSplit))
//                    }
//                    is Piece.Add -> {
//                        middle.add(Piece.Add(piece.start, localSplit))
//                        after.add(Piece.Add(piece.start + localSplit, len - localSplit))
//                    }
//                }
//            }
//            pos += len
//        }
//        return Pair(before + middle, after)
//    }
//
//    private fun saveOperation(operation: EditOperation) {
//        // Truncate future operations
//        if (historyIndex < history.lastIndex) {
//            history.subList(historyIndex + 1, history.size).clear()
//        }
//        history.add(operation)
//        historyIndex = history.lastIndex
//        Log.d("PieceTable", "Operation saved: ${operation::class.simpleName}, history size: ${history.size}")
//    }
//
//    val canUndo: Boolean get() = historyIndex > 0
//    val canRedo: Boolean get() = historyIndex < history.lastIndex && historyIndex >= 0
//}