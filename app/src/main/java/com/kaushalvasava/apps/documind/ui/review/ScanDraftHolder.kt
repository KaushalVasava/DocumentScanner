package com.kaushalvasava.apps.documind.ui.review

import android.net.Uri
import com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class ScannedPage(
    val id: String = UUID.randomUUID().toString(),
    val imageUri: Uri,
    val pageNumber: Int
)

data class ScanDraft(
    val pages: List<ScannedPage> = emptyList(),
    val pdfUri: Uri? = null,
    val initialTitle: String = "",
    val category: DocumentCategory = DocumentCategory.INVOICE,
    val tags: List<String> = listOf("invoice", "scanned")
)

@Singleton
class ScanDraftHolder @Inject constructor() {
    private var currentDraft: ScanDraft? = null

    fun setDraft(pageUris: List<Uri>, pdfUri: Uri?, defaultTitle: String) {
        val pages = pageUris.mapIndexed { index, uri ->
            ScannedPage(imageUri = uri, pageNumber = index + 1)
        }
        currentDraft = ScanDraft(
            pages = pages,
            pdfUri = pdfUri,
            initialTitle = defaultTitle
        )
    }

    fun getDraft(): ScanDraft? = currentDraft

    fun updateDraftPages(pages: List<ScannedPage>) {
        currentDraft = currentDraft?.copy(pages = pages)
    }

    fun clearDraft() {
        currentDraft = null
    }
}
