//package mob.alarm.solupp.features.common.alarm_tasks.cardRetype
//
//import android.util.Log
//import mob.alarm.solupp.features.common.noteEditor.WordUndoManager
//
//data class HistoryState(
//    // ✅ Maps preserve insertion order
//    val reviewHistory: Map<Long, WordUndoManager> = emptyMap(),
//    val addHistory: Map<Long, WordUndoManager> = emptyMap()
//) {
//
//    private companion object {
//        private const val TAG = "HistoryState"
//    }
//
//    // ============ ADD - GET/SET ============
//
//    fun getAddUndoManager(sentenceId: Long): WordUndoManager? {
//        val result = addHistory[sentenceId]?.clone()
//        Log.d(TAG, "getAddUndoManager: sentenceId=$sentenceId, found=${result != null}, size=${addHistory.size}")
//        return result
//    }
//
//    fun getAddText(sentenceId: Long): String {
//        val text = addHistory[sentenceId]?.getCurrentText() ?: ""
//        Log.d(TAG, "getAddText: sentenceId=$sentenceId, textLength=${text.length}")
//        return text
//    }
//
//    fun saveAddUndoManager(sentenceId: Long, undoManager: WordUndoManager): HistoryState {
//        val newState = copy(
//            addHistory = addHistory.toMutableMap().apply {
//                put(sentenceId, undoManager.clone())
//            }
//        )
//        Log.d(TAG, "saveAddUndoManager: sentenceId=$sentenceId, states=${undoManager.states.size}, totalEntries=${newState.addHistory.size}")
//        return newState
//    }
//
//    fun saveAddSentence(sentenceId: Long, text: String): HistoryState {
//        Log.d(TAG, "saveAddSentence: sentenceId=$sentenceId, textLength=${text.length}")
//        val undoManager = WordUndoManager().apply {
//            if (text.isNotEmpty()) saveState(text)
//        }
//        return saveAddUndoManager(sentenceId, undoManager)
//    }
//
//    // ============ REVIEW - GET/SET ============
//
//    fun getReviewUndoManager(sentenceId: Long): WordUndoManager? {
//        val result = reviewHistory[sentenceId]?.clone()
//        Log.d(TAG, "getReviewUndoManager: sentenceId=$sentenceId, found=${result != null}, size=${reviewHistory.size}")
//        return result
//    }
//
//    fun getReviewText(sentenceId: Long): String {
//        val text = reviewHistory[sentenceId]?.getCurrentText() ?: ""
//        Log.d(TAG, "getReviewText: sentenceId=$sentenceId, textLength=${text.length}")
//        return text
//    }
//
//    fun saveReviewUndoManager(sentenceId: Long, undoManager: WordUndoManager): HistoryState {
//        val newState = copy(
//            reviewHistory = reviewHistory.toMutableMap().apply {
//                put(sentenceId, undoManager.clone())
//            }
//        )
//        Log.d(TAG, "saveReviewUndoManager: sentenceId=$sentenceId, states=${undoManager.states.size}, totalEntries=${newState.reviewHistory.size}")
//        return newState
//    }
//
//    fun saveReview(sentenceId: Long, text: String): HistoryState {
//        Log.d(TAG, "saveReview: sentenceId=$sentenceId, textLength=${text.length}")
//        val undoManager = WordUndoManager().apply {
//            if (text.isNotEmpty()) saveState(text)
//        }
//        return saveReviewUndoManager(sentenceId, undoManager)
//    }
//
//    // ============ REVIEW - NAVIGATION ============
//
//    fun getPreviousReview(currentId: Long): Pair<Long, WordUndoManager>? {
//        if (currentId == -1L || reviewHistory.isEmpty()) {
//            Log.d(TAG, "getPreviousReview: invalid currentId=$currentId or empty history")
//            return null
//        }
//
//        val entries = reviewHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        Log.d(TAG, "getPreviousReview: currentId=$currentId, index=$index, total=${entries.size}")
//
//        if (index <= 0) {
//            Log.d(TAG, "getPreviousReview: no previous item")
//            return null
//        }
//
//        val previousEntry = entries.elementAt(index - 1)
//        Log.d(TAG, "getPreviousReview: found previousId=${previousEntry.key}")
//        return previousEntry.key to previousEntry.value
//    }
//
//    fun getNextReview(currentId: Long): Pair<Long, WordUndoManager>? {
//        if (currentId == -1L || reviewHistory.isEmpty()) {
//            Log.d(TAG, "getNextReview: invalid currentId=$currentId or empty history")
//            return null
//        }
//
//        val entries = reviewHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        Log.d(TAG, "getNextReview: currentId=$currentId, index=$index, total=${entries.size}")
//
//        if (index == -1 || index >= entries.size - 1) {
//            Log.d(TAG, "getNextReview: no next item")
//            return null
//        }
//
//        val nextEntry = entries.elementAt(index + 1)
//        Log.d(TAG, "getNextReview: found nextId=${nextEntry.key}")
//        return nextEntry.key to nextEntry.value
//    }
//
//    fun canNavigateBackInReview(currentId: Long): Boolean {
//        if (currentId == -1L || reviewHistory.isEmpty()) {
//            Log.d(TAG, "canNavigateBackInReview: invalid currentId=$currentId or empty history")
//            return false
//        }
//        val entries = reviewHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val result = index > 0
//        Log.d(TAG, "canNavigateBackInReview: currentId=$currentId, index=$index, canNavigate=$result")
//        return result
//    }
//
//    fun canNavigateForwardInReview(currentId: Long): Boolean {
//        if (currentId == -1L || reviewHistory.isEmpty()) {
//            Log.d(TAG, "canNavigateForwardInReview: invalid currentId=$currentId or empty history")
//            return false
//        }
//        val entries = reviewHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val result = index != -1 && index < entries.size - 1
//        Log.d(TAG, "canNavigateForwardInReview: currentId=$currentId, index=$index, canNavigate=$result")
//        return result
//    }
//
//    fun getReviewProgress(currentId: Long): String {
//        if (reviewHistory.isEmpty()) {
//            Log.d(TAG, "getReviewProgress: empty history")
//            return "0/0"
//        }
//        val entries = reviewHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val total = entries.size
//        val progress = if (index == -1) "${total + 1}/$total"
//        else "${index + 1}/$total"
//        Log.d(TAG, "getReviewProgress: currentId=$currentId, progress=$progress, total=$total")
//        return progress
//    }
//
//    // ============ ADD - NAVIGATION ============
//
//    fun getPreviousAdd(currentId: Long): Long? {
//        if (currentId == -1L || addHistory.isEmpty()) {
//            Log.d(TAG, "getPreviousAdd: invalid currentId=$currentId or empty history")
//            return null
//        }
//
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        Log.d(TAG, "getPreviousAdd: currentId=$currentId, index=$index, total=${entries.size}")
//
//        if (index <= 0) {
//            Log.d(TAG, "getPreviousAdd: no previous item")
//            return null
//        }
//
//        val previousId = entries.elementAt(index - 1).key
//        Log.d(TAG, "getPreviousAdd: found previousId=$previousId")
//        return previousId
//    }
//
//    fun getNextAdd(currentId: Long): Long? {
//        if (currentId == -1L || addHistory.isEmpty()) {
//            Log.d(TAG, "getNextAdd: invalid currentId=$currentId or empty history")
//            return null
//        }
//
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        Log.d(TAG, "getNextAdd: currentId=$currentId, index=$index, total=${entries.size}")
//
//        if (index == -1 || index >= entries.size - 1) {
//            Log.d(TAG, "getNextAdd: no next item")
//            return null
//        }
//
//        val nextId = entries.elementAt(index + 1).key
//        Log.d(TAG, "getNextAdd: found nextId=$nextId")
//        return nextId
//    }
//
//    fun getPreviousAddWithManager(currentId: Long): Pair<Long, WordUndoManager>? {
//        if (currentId == -1L || addHistory.isEmpty()) {
//            Log.d(TAG, "getPreviousAddWithManager: invalid currentId=$currentId or empty history")
//            return null
//        }
//
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        Log.d(TAG, "getPreviousAddWithManager: currentId=$currentId, index=$index, total=${entries.size}")
//
//        if (index <= 0) {
//            Log.d(TAG, "getPreviousAddWithManager: no previous item")
//            return null
//        }
//
//        val previousEntry = entries.elementAt(index - 1)
//        Log.d(TAG, "getPreviousAddWithManager: found previousId=${previousEntry.key}")
//        return previousEntry.key to previousEntry.value
//    }
//
//    fun getNextAddWithManager(currentId: Long): Pair<Long, WordUndoManager>? {
//        if (currentId == -1L || addHistory.isEmpty()) {
//            Log.d(TAG, "getNextAddWithManager: invalid currentId=$currentId or empty history")
//            return null
//        }
//
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        Log.d(TAG, "getNextAddWithManager: currentId=$currentId, index=$index, total=${entries.size}")
//
//        if (index == -1 || index >= entries.size - 1) {
//            Log.d(TAG, "getNextAddWithManager: no next item")
//            return null
//        }
//
//        val nextEntry = entries.elementAt(index + 1)
//        Log.d(TAG, "getNextAddWithManager: found nextId=${nextEntry.key}")
//        return nextEntry.key to nextEntry.value
//    }
//
//    fun canNavigateBackInAdd(currentId: Long): Boolean {
//        if (currentId == -1L || addHistory.isEmpty()) {
//            Log.d(TAG, "canNavigateBackInAdd: invalid currentId=$currentId or empty history")
//            return false
//        }
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val result = index > 0
//        Log.d(TAG, "canNavigateBackInAdd: currentId=$currentId, index=$index, canNavigate=$result")
//        return result
//    }
//
//    fun canNavigateForwardInAdd(currentId: Long): Boolean {
//        if (currentId == -1L || addHistory.isEmpty()) {
//            Log.d(TAG, "canNavigateForwardInAdd: invalid currentId=$currentId or empty history")
//            return false
//        }
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val result = index != -1 && index < entries.size - 1
//        Log.d(TAG, "canNavigateForwardInAdd: currentId=$currentId, index=$index, canNavigate=$result")
//        return result
//    }
//
//    fun getAddProgress(currentId: Long): String {
//        if (addHistory.isEmpty()) {
//            Log.d(TAG, "getAddProgress: empty history")
//            return "0/0"
//        }
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val total = entries.size
//        val progress = if (index == -1) "${total + 1}/$total"
//        else "${index + 1}/$total"
//        Log.d(TAG, "getAddProgress: currentId=$currentId, progress=$progress, total=$total")
//        return progress
//    }
//
//    // ============ DELETE FUNCTIONS ============
//
//    fun deleteReview(currentId: Long): DeleteReviewResult {
//        Log.d(TAG, "deleteReview: currentId=$currentId")
//
//        if (!reviewHistory.containsKey(currentId)) {
//            Log.d(TAG, "deleteReview: not found")
//            return DeleteReviewResult.NotFound
//        }
//
//        val entries = reviewHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val isLast = index == entries.size - 1
//        Log.d(TAG, "deleteReview: index=$index, isLast=$isLast, total=${entries.size}")
//
//        val newMap = reviewHistory.toMutableMap().apply {
//            remove(currentId)
//        }
//
//        val newState = copy(reviewHistory = newMap)
//
//        return if (isLast) {
//            Log.d(TAG, "deleteReview: last deleted, newSize=${newMap.size}")
//            DeleteReviewResult.LastDeleted(newState)
//        } else {
//            val nextEntry = entries.elementAtOrNull(index + 1)
//            val nextItem = nextEntry?.let {
//                it.key to it.value
//            }
//            Log.d(TAG, "deleteReview: next available, nextId=${nextEntry?.key}")
//            DeleteReviewResult.NextAvailable(newState, nextItem)
//        }
//    }
//
//    fun deleteAddSentence(currentId: Long): DeleteAddResult {
//        Log.d(TAG, "deleteAddSentence: currentId=$currentId")
//
//        if (!addHistory.containsKey(currentId)) {
//            Log.d(TAG, "deleteAddSentence: not found")
//            return DeleteAddResult.NotFound
//        }
//
//        val entries = addHistory.entries
//        val index = entries.indexOfFirst { it.key == currentId }
//        val isLast = index == entries.size - 1
//        Log.d(TAG, "deleteAddSentence: index=$index, isLast=$isLast, total=${entries.size}")
//
//        val newMap = addHistory.toMutableMap().apply {
//            remove(currentId)
//        }
//
//        val newState = copy(addHistory = newMap)
//
//        return (if (isLast) {
//            Log.d(TAG, "deleteAddSentence: last deleted, newSize=${newMap.size}")
//            DeleteAddResult.LastDeleted(newState)
//        } else {
//            val nextKey = entries.elementAtOrNull(index + 1)?.key
//            Log.d(TAG, "deleteAddSentence: next available, nextId=$nextKey")
//            DeleteAddResult.NextAvailable(newState, nextKey)
//        }) as DeleteAddResult
//    }
//
//    // ============ UTILITY ============
//
//    fun isEmpty(): Boolean {
//        val empty = reviewHistory.isEmpty() && addHistory.isEmpty()
//        Log.d(TAG, "isEmpty: $empty (reviewCount=${reviewHistory.size}, addCount=${addHistory.size})")
//        return empty
//    }
//
//    fun getReviewCount(): Int = reviewHistory.size
//    fun getAddCount(): Int = addHistory.size
//
//    // ✅ Debug helper to log current state
//    fun logState() {
//        Log.d(TAG, "=== HistoryState ===")
//        Log.d(TAG, "Review entries: ${reviewHistory.size}")
//        reviewHistory.forEach { (id, manager) ->
//            Log.d(TAG, "  Review $id: ${manager.states.size} states, currentText='${manager.getCurrentText().take(50)}'")
//        }
//        Log.d(TAG, "Add entries: ${addHistory.size}")
//        addHistory.forEach { (id, manager) ->
//            Log.d(TAG, "  Add $id: ${manager.states.size} states, currentText='${manager.getCurrentText().take(50)}'")
//        }
//        Log.d(TAG, "===================")
//    }
//}
//
//// ============ RESULT CLASSES ============
//
//sealed class DeleteReviewResult {
//    object NotFound : DeleteReviewResult()
//    data class LastDeleted(val newState: HistoryState) : DeleteReviewResult()
//    data class NextAvailable(
//        val newState: HistoryState,
//        val nextItem: Pair<Long, WordUndoManager>?
//    ) : DeleteReviewResult()
//}
//
//sealed class DeleteAddResult {
//    object NotFound : DeleteAddResult()
//    data class LastDeleted(val newState: HistoryState) : DeleteAddResult()
//    data class NextAvailable(
//        val newState: HistoryState,
//        val nextId: Long?
//    ) : DeleteReviewResult()
//}

/**
 *                 TaskId.CARD_RETYPE -> {
 *
 *                     // ✅ Clean names
 *                     var showAdd by rememberSaveable { mutableStateOf(false) }
 *                     var showReview by rememberSaveable { mutableStateOf(false) }
 *                     var showTagManagementDialog by rememberSaveable { mutableStateOf(false) }
 *
 *                     // ✅ Retain HistoryState
 *                     var historyState = retain("history_state") {
 *                         HistoryState().also {
 *                             Log.d("CARD_RETYPE", "🏗️ INIT: HistoryState created fresh")
 *                         }
 *                     }
 *
 *                     // ✅ Retain SINGLE undo manager - SOURCE OF TRUTH
 *                     val undoManager = retain("current_undo_manager") {
 *                         WordUndoManager().also {
 *                             Log.d("CARD_RETYPE", "🏗️ INIT: WordUndoManager created fresh")
 *                         }
 *                     }
 *
 *                     // ============ HELPER FUNCTIONS ============
 *
 *                     fun getCurrentId(isAdd: Boolean): Long {
 *                         return if (isAdd) {
 *                             cardRetypeState?.currentSentenceWithTagIds?.addSentenceId ?: -1L
 *                         } else {
 *                             cardRetypeState?.currentSentenceWithTagIds?.id ?: -1L
 *                         }
 *                     }
 *
 *                     fun getCurrentContent(isAdd: Boolean): String {
 *                         return if (isAdd) {
 *                             cardRetypeState?.currentSentenceWithTagIds?.content ?: ""
 *                         } else {
 *                             cardRetypeState?.currentSentenceWithTagIds?.review ?: ""
 *                         }
 *                     }
 *
 *                     fun getCurrentTags(): Set<Long> {
 *                         return cardRetypeState?.currentSentenceWithTagIds?.tagIds?.toSet() ?: emptySet()
 *                     }
 *
 *                     // ============ HISTORY FUNCTIONS ============
 *
 *                     fun saveCurrentToHistory(sentenceId: Long, isAdd: Boolean = true) {
 *                         Log.d("CARD_RETYPE", "💾 saveCurrentToHistory: sentenceId=$sentenceId, isAdd=$isAdd")
 *                         Log.d("CARD_RETYPE", "   ├─ undoManager states: ${undoManager.states.size}, currentIndex: ${undoManager.currentIndex}")
 *                         Log.d("CARD_RETYPE", "   ├─ currentText: '${undoManager.getCurrentText().take(50)}'")
 *
 *                         if (sentenceId != -1L) {
 *                             val oldSize = if (isAdd) historyState.addHistory.size else historyState.reviewHistory.size
 *                             historyState = if (isAdd) {
 *                                 historyState.saveAddUndoManager(sentenceId, undoManager)
 *                             } else {
 *                                 historyState.saveReviewUndoManager(sentenceId, undoManager)
 *                             }
 *                             val newSize = if (isAdd) historyState.addHistory.size else historyState.reviewHistory.size
 *                             Log.d("CARD_RETYPE", "   └─ ✅ Saved! History size: $oldSize → $newSize")
 *                         } else {
 *                             Log.d("CARD_RETYPE", "   └─ ⚠️ Skipped: sentenceId is -1L")
 *                         }
 *                     }
 *
 *                     fun loadUndoManager(sentenceId: Long, isAdd: Boolean = true) {
 *                         Log.d("CARD_RETYPE", "📂 loadUndoManager: sentenceId=$sentenceId, isAdd=$isAdd")
 *
 *                         // ✅ Save current state before switching
 *                         val currentId = getCurrentId(isAdd)
 *                         if (currentId != -1L) {
 *                             Log.d("CARD_RETYPE", "   ├─ Saving current state before switching...")
 *                             saveCurrentToHistory(currentId, isAdd)
 *                         }
 *
 *                         val loadedManager = if (isAdd) {
 *                             historyState.getAddUndoManager(sentenceId)
 *                         } else {
 *                             historyState.getReviewUndoManager(sentenceId)
 *                         }
 *
 *                         Log.d("CARD_RETYPE", "   ├─ loadedManager found: ${loadedManager != null}")
 *                         if (loadedManager != null) {
 *                             Log.d("CARD_RETYPE", "   ├─ loadedManager states: ${loadedManager.states.size}, currentIndex: ${loadedManager.currentIndex}")
 *                             Log.d("CARD_RETYPE", "   ├─ loadedManager text: '${loadedManager.getCurrentText().take(50)}'")
 *                         }
 *
 *                         if (loadedManager != null) {
 *                             // ✅ Restore the undo manager state
 *                             undoManager.states.clear()
 *                             undoManager.states.addAll(loadedManager.states)
 *                             undoManager.currentIndex = loadedManager.currentIndex
 *                             Log.d("CARD_RETYPE", "   ├─ ✅ Restored UndoManager with ${undoManager.states.size} states")
 *                         } else {
 *                             // ✅ Fresh start
 *                             undoManager.states.clear()
 *                             undoManager.states.add(TextState("", 0))
 *                             undoManager.currentIndex = 0
 *                             Log.d("CARD_RETYPE", "   ├─ 🆕 Fresh UndoManager created (empty)")
 *                         }
 *
 *                         Log.d("CARD_RETYPE", "   └─ ✅ Loaded: text='${undoManager.getCurrentText().take(50)}', cursor=${undoManager.getCurrentCursor()}")
 *                     }
 *
 *                     // ============ NAVIGATION HANDLER ============
 *                     fun handleNavigation(direction: NavigationDirection, action: OverlayAction, isAdd: Boolean = true) {
 *                         Log.d("CARD_RETYPE", "🧭 handleNavigation: direction=$direction, action=$action, isAdd=$isAdd")
 *
 *                         val currentId = getCurrentId(isAdd)
 *                         Log.d("CARD_RETYPE", "   ├─ currentId=$currentId")
 *
 *                         when (action) {
 *                             OverlayAction.NO_ACTION -> {
 *                                 Log.d("CARD_RETYPE", "   ├─ Action: NO_ACTION (just navigate, no save)")
 *                                 when (direction) {
 *                                     NavigationDirection.BACK -> {
 *                                         val prev = if (isAdd) {
 *                                             historyState.getPreviousAdd(currentId)
 *                                         } else {
 *                                             historyState.getPreviousReview(currentId)?.first
 *                                         }
 *                                         Log.d("CARD_RETYPE", "   ├─ Previous ID: $prev")
 *                                         prev?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No previous - staying in editor")
 *                                         }
 *                                     }
 *                                     NavigationDirection.FORWARD -> {
 *                                         val next = if (isAdd) {
 *                                             historyState.getNextAdd(currentId)
 *                                         } else {
 *                                             historyState.getNextReview(currentId)?.first
 *                                         }
 *                                         Log.d("CARD_RETYPE", "   ├─ Next ID: $next")
 *                                         next?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No next - staying in editor")
 *                                         }
 *                                     }
 *                                 }
 *                             }
 *
 *                             OverlayAction.DRAFT -> {
 *                                 Log.d("CARD_RETYPE", "   ├─ Action: DRAFT (save draft then navigate)")
 *
 *                                 if (currentId != -1L) {
 *                                     saveCurrentToHistory(currentId, isAdd)
 *                                 } else {
 *                                     // ✅ New sentence - save to history with temp ID
 *                                     val content = undoManager.getCurrentText()
 *                                     if (content.isNotEmpty()) {
 *                                         val tempId = System.currentTimeMillis().takeIf { it > 0 }?.unaryMinus() ?: -1L
 *                                         historyState = historyState.saveAddUndoManager(tempId, undoManager)
 *                                         Log.d("CARD_RETYPE", "   ├─ ✅ Saved draft with temp ID: $tempId")
 *                                     }
 *                                 }
 *
 *                                 when (direction) {
 *                                     NavigationDirection.BACK -> {
 *                                         val prev = if (isAdd) {
 *                                             historyState.getPreviousAdd(currentId)
 *                                         } else {
 *                                             historyState.getPreviousReview(currentId)?.first
 *                                         }
 *                                         Log.d("CARD_RETYPE", "   ├─ Previous ID: $prev")
 *                                         prev?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No previous - staying in editor")
 *                                         }
 *                                     }
 *                                     NavigationDirection.FORWARD -> {
 *                                         val next = if (isAdd) {
 *                                             historyState.getNextAdd(currentId)
 *                                         } else {
 *                                             historyState.getNextReview(currentId)?.first
 *                                         }
 *                                         Log.d("CARD_RETYPE", "   ├─ Next ID: $next")
 *                                         next?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No next - staying in editor")
 *                                         }
 *                                     }
 *                                 }
 *                             }
 *
 *                             OverlayAction.CLEAR -> {
 *                                 Log.d("CARD_RETYPE", "   ├─ Action: CLEAR (clear content)")
 *
 *                                 val tagIds = getCurrentTags()
 *
 *                                 if (currentId != -1L) {
 *                                     onEvent(
 *                                         TaskManagementEvent.SaveAddSentence(
 *                                             "",
 *                                             tagIds
 *                                         ) { newSentenceId ->
 *                                             if (newSentenceId != null) {
 *                                                 val emptyManager = WordUndoManager().apply { saveState("") }
 *                                                 historyState = historyState.saveAddUndoManager(newSentenceId, emptyManager)
 *                                             }
 *                                         }
 *                                     )
 *                                 }
 *
 *                                 // ✅ Reset undo manager
 *                                 undoManager.states.clear()
 *                                 undoManager.states.add(TextState("", 0))
 *                                 undoManager.currentIndex = 0
 *
 *                                 when (direction) {
 *                                     NavigationDirection.BACK -> {
 *                                         val prev = if (isAdd) {
 *                                             historyState.getPreviousAdd(currentId)
 *                                         } else {
 *                                             historyState.getPreviousReview(currentId)?.first
 *                                         }
 *                                         prev?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No previous - staying in editor")
 *                                         }
 *                                     }
 *                                     NavigationDirection.FORWARD -> {
 *                                         val next = if (isAdd) {
 *                                             historyState.getNextAdd(currentId)
 *                                         } else {
 *                                             historyState.getNextReview(currentId)?.first
 *                                         }
 *                                         next?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No next - staying in editor")
 *                                         }
 *                                     }
 *                                 }
 *                             }
 *
 *                             OverlayAction.SAVE -> {
 *                                 Log.d("CARD_RETYPE", "   ├─ Action: SAVE (save to database and history)")
 *
 *                                 val content = undoManager.getCurrentText()
 *                                 val tagIds = getCurrentTags()
 *                                 Log.d("CARD_RETYPE", "   ├─ Content: '${content.take(50)}'")
 *
 *                                 if (isAdd) {
 *                                     onEvent(
 *                                         TaskManagementEvent.SaveAddSentence(
 *                                             content,
 *                                             tagIds
 *                                         ) { newSentenceId ->
 *                                             if (newSentenceId != null) {
 *                                                 historyState = historyState.saveAddUndoManager(newSentenceId, undoManager)
 *                                                 Log.d("CARD_RETYPE", "   ├─ ✅ Saved to DB and history: $newSentenceId")
 *                                             }
 *                                         }
 *                                     )
 *                                 } else {
 *                                     if (currentId != -1L) {
 *                                         saveCurrentToHistory(currentId, isAdd)
 *                                     }
 *                                     onEvent(TaskManagementEvent.OnCardReviewed(content))
 *                                 }
 *
 *                                 when (direction) {
 *                                     NavigationDirection.FORWARD -> {
 *                                         val next = if (isAdd) {
 *                                             historyState.getNextAdd(currentId)
 *                                         } else {
 *                                             historyState.getNextReview(currentId)?.first
 *                                         }
 *                                         next?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No next - staying in editor")
 *                                         }
 *                                     }
 *                                     NavigationDirection.BACK -> {
 *                                         val prev = if (isAdd) {
 *                                             historyState.getPreviousAdd(currentId)
 *                                         } else {
 *                                             historyState.getPreviousReview(currentId)?.first
 *                                         }
 *                                         prev?.let { id ->
 *                                             loadUndoManager(id, isAdd)
 *                                             onEvent(TaskManagementEvent.LoadCardRetypeSentence(id, isAdd))
 *                                         } ?: run {
 *                                             Log.d("CARD_RETYPE", "   ├─ No previous - staying in editor")
 *                                         }
 *                                     }
 *                                 }
 *                             }
 *                         }
 *                     }
 *
 *                     // ============ EDITOR OPEN HANDLERS ============
 *                     fun openAddEditor() {
 *                         Log.d("CARD_RETYPE", "🚪 openAddEditor called")
 *                         val sentenceId = getCurrentId(true)
 *                         loadUndoManager(sentenceId, true)
 *                         showAdd = true
 *                     }
 *
 *                     fun openReviewEditor() {
 *                         Log.d("CARD_RETYPE", "🚪 openReviewEditor called")
 *                         onEvent(TaskManagementEvent.StartCardRetype)
 *                         val sentenceId = getCurrentId(false)
 *                         loadUndoManager(sentenceId, false)
 *                         showReview = true
 *                     }
 *
 *                     // ============ UI ============
 *                     CardRetypeTaskCard(
 *                         isCompleted = isCompleted,
 *                         state = cardRetypeState!!,
 *                         onEvent = onEvent,
 *                         config = configState.cardRetypeConfig,
 *                         enabled = lightLock,
 *                         onOpenTagFilterDialog = {
 *                             if(lightLock) showTagManagementDialog = true
 *                         },
 *                         onAddSentence = {
 *                             if(lightLock) openAddEditor()
 *                         },
 *                         onReviewSentence = {
 *                             if(lightLock) openReviewEditor()
 *                         }
 *                     )
 *
 *                     // ✅ Add Sentence Editor
 * // ✅ Add Sentence Editor
 *                     if (showAdd) {
 *                         AddSentenceTextEditor(
 *                             undoManager = undoManager,
 *                             onDismiss = {
 *                                     historyState = historyState.saveAddUndoManager(getCurrentId(true), undoManager)
 *
 *                                 // ✅ Close the dialog
 *                                 showAdd = false
 *                             },
 *                             onDelete = {
 *                                 Log.d("CARD_RETYPE", "🗑️ onDelete called")
 *                                 val currentId = getCurrentId(true)
 *                                 if (currentId != -1L) {
 *                                     onEvent(TaskManagementEvent.DeleteSentence(currentId, true))
 *                                     historyState = historyState.copy(
 *                                         addHistory = historyState.addHistory.toMutableMap().apply {
 *                                             remove(currentId)
 *                                         }
 *                                     )
 *                                     undoManager.states.clear()
 *                                     undoManager.states.add(TextState("", 0))
 *                                     undoManager.currentIndex = 0
 *                                 }
 *                                 showAdd = false
 *                             },
 *                             onSuspend = {
 *                                 Log.d("CARD_RETYPE", "⏸️ onSuspend called")
 *                                 val currentId = getCurrentId(true)
 *                                 if (currentId != -1L) {
 *                                     saveCurrentToHistory(currentId, true)
 *                                 }
 *                                 onEvent(TaskManagementEvent.ToggleSuspended(currentId))
 *                             },
 *                             onOpenTagManagementDialog = { showTagManagementDialog = true },
 *                             onNavigate = { direction, action ->
 *                                 Log.d("CARD_RETYPE", "🧭 onNavigate: direction=$direction, action=$action")
 *                                 handleNavigation(direction, action, isAdd = true)
 *                             },
 *                             sentence = cardRetypeState?.currentSentenceWithTagIds ?: SentenceWithTagIds(),
 *                             selectedTags = cardRetypeState?.currentSentenceWithTagIds?.tagIds?.let { tagIds ->
 *                                 cardRetypeState.allTags.filter { it.id in tagIds }
 *                             } ?: emptyList(),
 *                             isNew = cardRetypeState?.currentSentenceWithTagIds?.addSentenceId == -1L
 *                         )
 *                     }
 *
 *
 *                     // ✅ Tag Dialogs
 *                     if (showTagManagementDialog) {
 *                         Log.d("CARD_RETYPE", "🏷️ showTagManagementDialog: $showAdd , $showReview")
 *                         if (showReview || showAdd) {
 *
 *                             TagSelectionDialog(
 *                                 title = "tags",
 *                                 availableTags = cardRetypeState.allTags,
 *                                 selectedTagIds = cardRetypeState.currentSentenceWithTagIds.tagIds,
 *                                 onDismiss = {
 *                                     Log.d("CARD_RETYPE", "🏷️ TagSelectionDialog dismissed")
 *                                     showTagManagementDialog = false
 *                                 },
 *                                 onConfirm = { tagIds ->
 *                                     Log.d("CARD_RETYPE", "🏷️ TagSelectionDialog confirmed: tagIds=$tagIds")
 *                                     onEvent(TaskManagementEvent.SaveSentenceTags(
 *                                         sentenceId = if (showReview)
 *                                             cardRetypeState.currentSentenceWithTagIds.id
 *                                         else
 *                                             cardRetypeState.currentSentenceWithTagIds.addSentenceId,
 *                                         tagIds = tagIds
 *                                     ))
 *                                 },
 *                                 onCreateTag = { name, color, onSuccess ->
 *                                     Log.d("CARD_RETYPE", "🏷️ Creating tag: name=$name, color=$color")
 *                                     onEvent(TaskManagementEvent.CreateTag(name, color, onSuccess))
 *                                 },
 *                                 onEditTag = { tag ->
 *                                     Log.d("CARD_RETYPE", "🏷️ Editing tag: ${tag.id}")
 *                                     onEvent(TaskManagementEvent.UpdateTag(tag))
 *                                 },
 *                                 onDeleteTag = { tagId ->
 *                                     Log.d("CARD_RETYPE", "🏷️ Deleting tag: $tagId")
 *                                     onEvent(TaskManagementEvent.DeleteTag(tagId))
 *                                 }
 *                             )
 *                         } else {
 *                             TagFilterDialog(
 *                                 title = "select tags",
 *                                 availableTags = cardRetypeState.allTags,
 *                                 selectedTags = configState.cardRetypeConfig?.tags?.include ?: emptySet(),
 *                                 deselectedTags = configState.cardRetypeConfig?.tags?.exclude ?: emptySet(),
 *                                 onDismiss = {
 *                                     Log.d("CARD_RETYPE", "🏷️ TagFilterDialog dismissed")
 *                                     showTagManagementDialog = false
 *                                 },
 *                                 onConfirm = { includeTagIds, excludeTagIds ->
 *                                     Log.d("CARD_RETYPE", "🏷️ TagFilterDialog confirmed: include=$includeTagIds, exclude=$excludeTagIds")
 *                                     onEvent(TaskManagementEvent.SaveTagFilters(
 *                                         includeTagIds = includeTagIds,
 *                                         excludeTagIds = excludeTagIds
 *                                     ))
 *                                 },
 *                                 onCreateTag = { name, color, onSuccess ->
 *                                     Log.d("CARD_RETYPE", "🏷️ Creating tag: name=$name, color=$color")
 *                                     onEvent(TaskManagementEvent.CreateTag(name, color, onSuccess))
 *                                 },
 *                                 onEditTag = {
 *                                     Log.d("CARD_RETYPE", "🏷️ Editing tag: ${it.id}")
 *                                     onEvent(TaskManagementEvent.UpdateTag(it))
 *                                 },
 *                                 onDeleteTag = {
 *                                     Log.d("CARD_RETYPE", "🏷️ Deleting tag: $it")
 *                                     onEvent(TaskManagementEvent.DeleteTag(it))
 *                                 },
 *                                 radioButtonAlwaysEnabled = false
 *                             )
 *                         }
 *                     }
 *                 }
 * **/


//viewmodel
// ============================================================
// ❌ REMOVED FUNCTIONS - No longer needed
// ============================================================

/*
// ❌ REMOVED - We only load review cards via resolver
fun loadCardRetypeSentence(sentenceId: Long, isAddSentence: Boolean = false) {
    // Removed - not needed
}

// ❌ REMOVED - We call loadNextCard() directly
private fun startCardRetype() {
    // Removed - not needed
}

// ❌ REMOVED - Add sentence is now managed entirely in UI
fun saveAddSentence(content: String, tagIds: Set<Long>): Long? {
    // This is actually KEPT - see above
}

// ❌ REMOVED - Not needed, UI manages this
fun createNewAddSentence(onResult: (Long?) -> Unit) {
    // Removed - not needed
}

// ❌ REMOVED - We save directly when needed
fun updateSentenceContent(sentenceId: Long, content: String, isAdd: Boolean = true) {
    // Removed - not needed
}

// ❌ REMOVED - Always save and load next, or just close
fun saveReview(reviewText: String) {
    // Removed - not needed
}

// ❌ REMOVED - Use deleteCurrentCard() for review
fun deleteSentence(sentenceId: Long, isAddSentence: Boolean = false) {
    // Removed - not needed
}

// ❌ REMOVED - Suspended state is managed by resolver
private fun toggleSuspended(sentenceId: Long) {
    // Removed - not needed
}

// ❌ REMOVED - Add sentence tags are managed in UI
fun updateSentenceTags(tagIds: Set<Long>) {
    // Removed - not needed
}

// ❌ REMOVED - UI handles its own tags
fun getCurrentSentenceTags(): Set<Tag> {
    // This is KEPT - see above
}

// ❌ REMOVED - Use deleteCurrentCard() instead
fun deleteSentences(sentenceIds: List<Long>) {
    // Removed - not needed
}
*/