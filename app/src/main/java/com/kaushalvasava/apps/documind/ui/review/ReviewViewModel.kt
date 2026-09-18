package com.kaushalvasava.apps.documind.ui.review

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaushalvasava.apps.documind.domain.repository.DocuMindRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val scanDraftHolder: ScanDraftHolder,
    private val repository: DocuMindRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<ReviewEffect>()
    val uiEffect: SharedFlow<ReviewEffect> = _uiEffect.asSharedFlow()

    init {
        loadDraft()
    }

    fun loadDraft() {
        val draft = scanDraftHolder.getDraft()
        if (draft != null && draft.pages.isNotEmpty()) {
            val estimatedMb = (draft.pages.size * 0.25f).coerceAtLeast(0.2f)
            _uiState.update {
                it.copy(
                    pages = draft.pages,
                    pdfUri = draft.pdfUri,
                    documentTitle = draft.initialTitle.ifEmpty { "Invoice - ABC Electronics" },
                    category = draft.category,
                    tags = draft.tags,
                    estimatedSizeMb = estimatedMb
                )
            }
        }
    }

    fun handleEvent(event: ReviewEvent) {
        when (event) {
            is ReviewEvent.AddNewPages -> addNewPages(event.newPageUris)
            is ReviewEvent.SelectPage -> _uiState.update { it.copy(selectedPageIndex = event.index) }
            is ReviewEvent.MovePageLeft -> movePageLeft(event.index)
            is ReviewEvent.MovePageRight -> movePageRight(event.index)
            is ReviewEvent.ReorderPages -> reorderPages(event.fromIndex, event.toIndex)
            is ReviewEvent.ApplyReorderedPages -> applyReorderedPages(event.pages)
            is ReviewEvent.DeletePage -> deletePage(event.index)
            is ReviewEvent.UpdateDetails -> updateDetails(event)
            is ReviewEvent.AddTag -> addTag(event.tag)
            is ReviewEvent.RemoveTag -> removeTag(event.tag)
            is ReviewEvent.SaveDocument -> saveDocument(event.context)
        }
    }

    private fun addNewPages(newPageUris: List<Uri>) {
        if (newPageUris.isEmpty()) return
        val currentPages = _uiState.value.pages
        val startNumber = currentPages.size
        val newPages = newPageUris.mapIndexed { index, uri ->
            ScannedPage(
                imageUri = uri,
                pageNumber = startNumber + index + 1
            )
        }
        val combinedPages = currentPages + newPages
        val reindexedPages = combinedPages.mapIndexed { index, page ->
            page.copy(pageNumber = index + 1)
        }

        val updatedEstimatedMb = (reindexedPages.size * 0.25f).coerceAtLeast(0.2f)

        _uiState.update {
            it.copy(
                pages = reindexedPages,
                estimatedSizeMb = updatedEstimatedMb,
                selectedPageIndex = currentPages.size
            )
        }
        scanDraftHolder.updateDraftPages(reindexedPages)
    }

    private fun movePageLeft(index: Int) {
        val currentList = _uiState.value.pages
        if (index <= 0 || index >= currentList.size) return
        val list = currentList.toMutableList()
        val item = list.removeAt(index)
        list.add(index - 1, item)

        val reindexed = list.mapIndexed { idx, page -> page.copy(pageNumber = idx + 1) }
        _uiState.update {
            it.copy(
                pages = reindexed,
                selectedPageIndex = index - 1
            )
        }
    }

    private fun movePageRight(index: Int) {
        val currentList = _uiState.value.pages
        if (index < 0 || index >= currentList.size - 1) return
        val list = currentList.toMutableList()
        val item = list.removeAt(index)
        list.add(index + 1, item)

        val reindexed = list.mapIndexed { idx, page -> page.copy(pageNumber = idx + 1) }
        _uiState.update {
            it.copy(
                pages = reindexed,
                selectedPageIndex = index + 1
            )
        }
    }

    private fun reorderPages(fromIndex: Int, toIndex: Int) {
        val currentList = _uiState.value.pages
        if (fromIndex == toIndex || fromIndex !in currentList.indices || toIndex !in currentList.indices) return

        val list = currentList.toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)

        val reindexed = list.mapIndexed { idx, page -> page.copy(pageNumber = idx + 1) }
        _uiState.update {
            it.copy(
                pages = reindexed,
                selectedPageIndex = toIndex
            )
        }
    }

    private fun applyReorderedPages(reorderedPages: List<ScannedPage>) {
        val reindexed = reorderedPages.mapIndexed { idx, page -> page.copy(pageNumber = idx + 1) }
        val updatedEstimatedMb = (reindexed.size * 0.25f).coerceAtLeast(0.2f)
        val newSelectedIndex = if (reindexed.isNotEmpty()) {
            _uiState.value.selectedPageIndex.coerceAtMost(reindexed.size - 1).coerceAtLeast(0)
        } else 0

        _uiState.update {
            it.copy(
                pages = reindexed,
                selectedPageIndex = newSelectedIndex,
                estimatedSizeMb = updatedEstimatedMb
            )
        }
        scanDraftHolder.updateDraftPages(reindexed)
    }

    private fun deletePage(index: Int) {
        val currentList = _uiState.value.pages
        if (index < 0 || index >= currentList.size) return
        val list = currentList.toMutableList()
        list.removeAt(index)

        val reindexed = list.mapIndexed { idx, page -> page.copy(pageNumber = idx + 1) }
        val newSelectedIndex = if (reindexed.isNotEmpty()) {
            index.coerceAtMost(reindexed.size - 1).coerceAtLeast(0)
        } else 0
        val updatedEstimatedMb = (reindexed.size * 0.25f).coerceAtLeast(0.2f)

        _uiState.update {
            it.copy(
                pages = reindexed,
                selectedPageIndex = newSelectedIndex,
                estimatedSizeMb = updatedEstimatedMb
            )
        }
        scanDraftHolder.updateDraftPages(reindexed)
    }

    private fun updateDetails(event: ReviewEvent.UpdateDetails) {
        _uiState.update {
            it.copy(
                documentTitle = event.title,
                documentType = event.documentType,
                category = event.category,
                tags = event.tags
            )
        }
    }

    private fun addTag(tag: String) {
        val cleanTag = tag.trim().lowercase().removePrefix("#")
        if (cleanTag.isNotBlank() && !_uiState.value.tags.contains(cleanTag)) {
            _uiState.update {
                it.copy(tags = it.tags + cleanTag)
            }
        }
    }

    private fun removeTag(tag: String) {
        _uiState.update {
            it.copy(tags = it.tags.filter { t -> t != tag })
        }
    }

    private fun saveDocument(context: Context) {
        val currentState = _uiState.value
        if (currentState.isSaving) return
        if (currentState.pages.isEmpty()) {
            viewModelScope.launch {
                _uiEffect.emit(ReviewEffect.ShowToast("No scanned pages to save"))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val pageUris = currentState.pages.map { it.imageUri }
                repository.saveMultiPageDocument(
                    pageUris = pageUris,
                    pdfUri = currentState.pdfUri,
                    title = currentState.documentTitle,
                    category = currentState.category,
                    tags = currentState.tags,
                    context = context
                )
                _uiState.update { it.copy(isSaving = false, isSaveSuccess = true) }
                scanDraftHolder.clearDraft()
                _uiEffect.emit(ReviewEffect.SaveCompleted)
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _uiEffect.emit(ReviewEffect.ShowToast(e.localizedMessage ?: "Couldn't save the document. Please try again."))
            }
        }
    }
}
