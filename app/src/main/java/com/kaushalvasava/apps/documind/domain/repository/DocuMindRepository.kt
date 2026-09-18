package com.kaushalvasava.apps.documind.domain.repository

import android.content.Context
import android.net.Uri
import com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory
import com.kaushalvasava.apps.documind.data.local.entity.DocumentEntity
import kotlinx.coroutines.flow.Flow

enum class QualityMode {
    MAINTAIN_QUALITY,
    WITHOUT_MAINTAINING_QUALITY
}

sealed interface CompressionTarget {
    data class ByPercentage(val reductionPercent: Int) : CompressionTarget
    data class ByTargetSize(val targetSizeBytes: Long) : CompressionTarget
}

interface DocuMindRepository {
    fun getAllDocuments(): Flow<List<DocumentEntity>>
    fun getDocumentById(id: String): Flow<DocumentEntity?>
    suspend fun saveScannedDocument(jpegUri: Uri?, pdfUri: Uri?, title: String, context: Context): String
    suspend fun saveMultiPageDocument(
        pageUris: List<Uri>,
        pdfUri: Uri?,
        title: String,
        category: DocumentCategory,
        tags: List<String>,
        context: Context
    ): String
    suspend fun updateDocumentTitle(documentId: String, newTitle: String)
    suspend fun updateDocumentCategory(documentId: String, newCategory: DocumentCategory)
    suspend fun extractTextFromImage(documentId: String, context: Context): Result<String>
    suspend fun analyzeDocumentWithGemini(documentId: String): Result<Pair<String, String>>
    suspend fun deleteDocument(document: DocumentEntity)
    suspend fun compressPdf(
        documentId: String,
        qualityMode: QualityMode,
        compressionTarget: CompressionTarget
    ): Result<Pair<Long, Long>>
}
