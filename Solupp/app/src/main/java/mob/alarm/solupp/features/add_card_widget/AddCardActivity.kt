package mob.alarm.solupp.features.add_card_widget

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mob.alarm.solupp.core.ui.theme.SoluppTheme
import mob.alarm.solupp.core.ui.theme.model.BuiltInThemePresets
import mob.alarm.solupp.features.card_vault.data.Tag
import mob.alarm.solupp.features.card_vault.presentation.components.TagSelectionDialog
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.AddSentenceTextEditor
import mob.alarm.solupp.features.common.alarm_tasks.cardRetype.reviewTextEditor.NavigationDirection
import mob.alarm.solupp.features.common.noteEditor.WordUndoManager
import mob.alarm.solupp.features.settings.appearance.AppearanceViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class AddCardActivity : ComponentActivity() {

    private val addCardViewModel: AddCardViewModel by viewModel()
    private val appearanceViewModel: AppearanceViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(0.6f)

//        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)

        setContent {

            val context = LocalContext.current
            val prefs = context.getSharedPreferences("tags_prefs", Context.MODE_PRIVATE)

            // ============================================================
            // SHARED PREFS HELPERS
            // ============================================================
            fun loadDefaultTagIds(): Set<Long> {
                return prefs.getStringSet("tags", emptySet())
                    ?.mapNotNull { it.toLongOrNull() }
                    ?.toSet()
                    ?: emptySet()
            }

            fun saveDefaultTagIds(ids: Set<Long>) {
                prefs.edit()
                    .putStringSet("tags", ids.map { it.toString() }.toSet())
                    .apply()
            }

            fun removeTagFromDefaults(tagId: Long) {
                val current = prefs.getStringSet("tags", emptySet()) ?: emptySet()
                val updated = current.filterNot { it == tagId.toString() }.toSet()
                prefs.edit()
                    .putStringSet("tags", updated)
                    .apply()
            }

            // ============================================================
            // STATE
            // ============================================================
            var selectedTagIds by rememberSaveable {
                mutableStateOf(loadDefaultTagIds())
            }

            val appearancePrefs by appearanceViewModel.uiState.collectAsStateWithLifecycle()
            val tags by addCardViewModel.tags.collectAsStateWithLifecycle()

            val addUndoManager = remember { WordUndoManager() }

            var showTagManagementDialog by rememberSaveable { mutableStateOf(false) }

            // ============================================================
            // SYNC — filter selected ids against available tags
            // (handles externally deleted tags)
            // ============================================================
            LaunchedEffect(tags) {
                if (tags.isNotEmpty()) {
                    val availableIds = tags.map { it.id }.toSet()
                    val validIds = selectedTagIds.filter { it in availableIds }.toSet()
                    if (validIds != selectedTagIds) {
                        selectedTagIds = validIds
                    }
                }
            }

            // ============================================================
            // HELPERS
            // ============================================================
            fun getSelectedTags(): List<Tag> {
                return tags.filter { it.id in selectedTagIds }
            }

            fun handleAddNavigation(direction: NavigationDirection, content: String) {
                addCardViewModel.saveCard(content, selectedTagIds) {
                    when (direction) {
                        NavigationDirection.BACK -> {
                            finishAndRemoveTask()
                        }
                        else -> {
                            // FORWARD — reset editor, keep default tags
                            addUndoManager.clear()
                            // selectedTagIds stays as-is (they're the defaults from prefs)
                        }
                    }
                }
            }

            // ============================================================
            // UI
            // ============================================================
            SoluppTheme(
                themeMode = appearancePrefs.themeMode,
                colorPreset = BuiltInThemePresets.getById(appearancePrefs.selectedPresetId),
                surfaceOpacity = appearancePrefs.surfaceOpacity,
                gradient = appearancePrefs.gradient,
                alarmBgImg = appearancePrefs.alarmImg,
                addNewToDefaults = appearancePrefs.addNewToDefault,
                appModificationsMode = appearancePrefs.appModificationsMode,
                skipReroll = appearancePrefs.skipReroll,
            ) {

                Box(modifier = Modifier.fillMaxSize()){

                    AddSentenceTextEditor(
                        undoManager = addUndoManager,
                        selectedTags = getSelectedTags(),
                        onDismiss = { finishAndRemoveTask() },
                        onOpenTagManagementDialog = { showTagManagementDialog = true },
                        onNavigate = ::handleAddNavigation,
                        isWidget = true
                    )


                    // ✅ Tag management dialog
                    if (showTagManagementDialog) {
                        TagSelectionDialog(
                            title = "tags",
                            availableTags = tags,
                            selectedTagIds = selectedTagIds,
                            onDismiss = { showTagManagementDialog = false },
                            onConfirm = { newTagIds ->
                                selectedTagIds = newTagIds
                                showTagManagementDialog = false
                                saveDefaultTagIds(newTagIds)
                            },
                            onCreateTag = { name, color, onSuccess ->
                                addCardViewModel.createTag(name, color, onSuccess)
                            },
                            onEditTag = { tag ->
                                addCardViewModel.updateTag(tag)
                            },
                            onDeleteTag = { tagId ->
                                addCardViewModel.deleteTag(tagId)
                                removeTagFromDefaults(tagId)
                                if (tagId in selectedTagIds) {
                                    selectedTagIds = selectedTagIds - tagId
                                }
                            }
                        )
                    }

                }


            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}