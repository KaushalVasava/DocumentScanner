package com.kaushalvasava.apps.documind.ui.detail

import android.content.Context
import com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory
import com.kaushalvasava.apps.documind.data.local.entity.DocumentEntity
import com.kaushalvasava.apps.documind.domain.repository.CompressionTarget
import com.kaushalvasava.apps.documind.domain.repository.QualityMode

sealed interface AiProcessingStatus {
    data object Idle : AiProcessingStatus
    data object OcrLoading : AiProcessingStatus
    data object AiLoading : AiProcessingStatus
    data class Success(val summary: String, val category: String) : AiProcessingStatus
    data class Error(val message: String) : AiProcessingStatus
}

data class DetailState(
    val isLoading: Boolean = false,
    val document: DocumentEntity? = null,
    val aiProcessingStatus: AiProcessingStatus = AiProcessingStatus.Idle,
    val hasConsentedToPrivacy: Boolean = false,
    val isCompressing: Boolean = false
)

sealed interface DetailIntent {
    data class LoadDocument(val id: String) : DetailIntent
    data class RunOcrAndAiAnalysis(val context: Context) : DetailIntent
    data class UpdateTitle(val newTitle: String) : DetailIntent
    data class UpdateCategory(val newCategory: DocumentCategory) : DetailIntent
    data object AcceptPrivacyConsent : DetailIntent
    data object DeleteDocument : DetailIntent
    data class CompressPdf(
        val qualityMode: QualityMode,
        val compressionTarget: CompressionTarget
    ) : DetailIntent
}

sealed interface DetailEffect {
    data object ShowPrivacyDialog : DetailEffect
    data class ShowToast(val message: String) : DetailEffect
    data object NavigateBack : DetailEffect
}
