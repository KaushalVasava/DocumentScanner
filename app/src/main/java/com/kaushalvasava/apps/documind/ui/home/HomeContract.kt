package com.kaushalvasava.apps.documind.ui.home

import android.content.Context
import android.net.Uri
import com.kaushalvasava.apps.documind.data.local.entity.DocumentEntity

data class HomeState(
    val isLoading: Boolean = false,
    val documents: List<DocumentEntity> = emptyList()
)

sealed interface HomeIntent {
    data object LoadDocuments : HomeIntent
    data class OnScanSuccess(
        val jpegUri: Uri?,
        val pdfUri: Uri?,
        val title: String,
        val context: Context
    ) : HomeIntent
    data class DeleteDocument(val document: DocumentEntity) : HomeIntent
}

sealed interface HomeEffect {
    data class NavigateToDetail(val id: String) : HomeEffect
    data class ShowError(val message: String) : HomeEffect
}
