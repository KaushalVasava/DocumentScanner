package com.kaushalvasava.apps.documind.ui.review

import android.content.Context
import android.net.Uri
import com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory

data class ReviewUiState(
    val pages: List<ScannedPage> = emptyList(),
    val selectedPageIndex: Int = 0,
    val pdfUri: Uri? = null,
    val documentTitle: String = "Invoice - ABC Electronics",
    val documentType: String = "Invoice",
    val category: DocumentCategory = DocumentCategory.INVOICE,
    val tags: List<String> = listOf("invoice", "electronics"),
    val estimatedSizeMb: Float = 2.4f,
    val isSaving: Boolean = false,
    val isSaveSuccess: Boolean = false,
    val isTextRecognized: Boolean = true,
    val isOrganizedAutomatically: Boolean = true,
    val errorMessage: String? = null
)

sealed interface ReviewEvent {
    data class AddNewPages(val newPageUris: List<Uri>) : ReviewEvent
    data class SelectPage(val index: Int) : ReviewEvent
    data class MovePageLeft(val index: Int) : ReviewEvent
    data class MovePageRight(val index: Int) : ReviewEvent
    data class ReorderPages(val fromIndex: Int, val toIndex: Int) : ReviewEvent
    data class ApplyReorderedPages(val pages: List<ScannedPage>) : ReviewEvent
    data class DeletePage(val index: Int) : ReviewEvent
    data class UpdateDetails(
        val title: String,
        val documentType: String,
        val category: DocumentCategory,
        val tags: List<String>
    ) : ReviewEvent
    data class AddTag(val tag: String) : ReviewEvent
    data class RemoveTag(val tag: String) : ReviewEvent
    data class SaveDocument(val context: Context) : ReviewEvent
}

sealed interface ReviewEffect {
    data object SaveCompleted : ReviewEffect
    data class ShowToast(val message: String) : ReviewEffect
}
