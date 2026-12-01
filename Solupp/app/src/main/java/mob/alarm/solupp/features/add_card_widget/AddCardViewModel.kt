package mob.alarm.solupp.features.add_card_widget

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mob.alarm.solupp.features.card_vault.data.CardVaultRepository
import mob.alarm.solupp.features.card_vault.data.Tag

class AddCardViewModel(
    private val repository: CardVaultRepository,
) : ViewModel() {

    private val _tags = MutableStateFlow<List<Tag>>(emptyList())
    val tags: StateFlow<List<Tag>> = _tags.asStateFlow()

    init {
        observeTags()
    }

    private fun observeTags() {
        viewModelScope.launch {
            repository.loadAllTagsFlow()
                .catch { e -> Log.e("AddCardVM", "Tags flow error", e) }
                .collect { loaded ->
                    _tags.value = loaded
                }
        }
    }

    fun saveCard(content: String, tags: Set<Long>, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                val savedId = repository.createSentence(content)
                if (tags.isNotEmpty()) {
                    repository.setTagsForSentence(savedId, tags)
                }
                Log.d("AddCardVM", "Saved card id=$savedId with ${tags.size} tags")
                onComplete()
            } catch (e: Exception) {
                Log.e("AddCardVM", "Failed to save card", e)
            }
        }
    }

    fun createTag(name: String, color: Int, onSuccess: (Tag) -> Unit) {
        viewModelScope.launch {
            try {
                val id = repository.createTag(name, color)
                val tag = Tag(id = id, name = name, color = color)
                // No manual _tags update — Flow pushes it.
                onSuccess(tag)
            } catch (e: Exception) {
                Log.e("AddCardVM", "Failed to create tag", e)
            }
        }
    }

    fun updateTag(tag: Tag) {
        viewModelScope.launch {
            try {
                repository.updateTag(tag)
                // No manual _tags update — Flow pushes it.
            } catch (e: Exception) {
                Log.e("AddCardVM", "Failed to update tag", e)
            }
        }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch {
            try {
                repository.deleteTag(tagId)
                // No manual _tags update — Flow pushes it.
            } catch (e: Exception) {
                Log.e("AddCardVM", "Failed to delete tag", e)
            }
        }
    }
}