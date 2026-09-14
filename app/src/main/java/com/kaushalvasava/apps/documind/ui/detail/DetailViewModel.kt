package com.kaushalvasava.apps.documind.ui.detail

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaushalvasava.apps.documind.domain.repository.CompressionTarget
import com.kaushalvasava.apps.documind.domain.repository.DocuMindRepository
import com.kaushalvasava.apps.documind.domain.repository.QualityMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: DocuMindRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailState())
    val uiState: StateFlow<DetailState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<DetailEffect>()
    val uiEffect: SharedFlow<DetailEffect> = _uiEffect.asSharedFlow()

    private var currentDocId: String? = null

    fun handleIntent(intent: DetailIntent) {
        when (intent) {
            is DetailIntent.LoadDocument -> loadDocument(intent.id)
            is DetailIntent.RunOcrAndAiAnalysis -> runOcrAndAiAnalysis(intent.context)
            is DetailIntent.UpdateTitle -> updateTitle(intent.newTitle)
            is DetailIntent.UpdateCategory -> updateCategory(intent.newCategory)
            DetailIntent.AcceptPrivacyConsent -> acceptPrivacyConsent()
            DetailIntent.DeleteDocument -> deleteDocument()
            is DetailIntent.CompressPdf -> compressPdf(intent.qualityMode, intent.compressionTarget)
        }
    }

    private fun updateCategory(newCategory: com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory) {
        val docId = currentDocId ?: return
        viewModelScope.launch {
            repository.updateDocumentCategory(docId, newCategory)
        }
    }

    private fun compressPdf(qualityMode: QualityMode, compressionTarget: CompressionTarget) {
        val docId = currentDocId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isCompressing = true) }
            val result = repository.compressPdf(docId, qualityMode, compressionTarget)
            _uiState.update { it.copy(isCompressing = false) }

            if (result.isSuccess) {
                val (oldSize, newSize) = result.getOrThrow()
                val oldStr = formatFileSize(oldSize)
                val newStr = formatFileSize(newSize)
                val diffPercent = if (oldSize > 0) ((oldSize - newSize) * 100) / oldSize else 0
                _uiEffect.emit(DetailEffect.ShowToast("PDF compressed: $oldStr → $newStr ($diffPercent% smaller)"))
            } else {
                val errorMsg = result.exceptionOrNull()?.localizedMessage ?: "PDF compression failed"
                _uiEffect.emit(DetailEffect.ShowToast(errorMsg))
            }
        }
    }

    private fun formatFileSize(sizeBytes: Long): String {
        return when {
            sizeBytes < 1024 -> "$sizeBytes B"
            sizeBytes < 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f KB", sizeBytes / 1024.0)
            else -> String.format(Locale.getDefault(), "%.1f MB", sizeBytes / (1024.0 * 1024.0))
        }
    }

    private fun loadDocument(id: String) {
        currentDocId = id
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getDocumentById(id).collect { doc ->
                _uiState.update { state ->
                    val status = if (doc?.aiSummary != null) {
                        AiProcessingStatus.Success(
                            summary = doc.aiSummary,
                            category = doc.categoryTag.name
                        )
                    } else {
                        state.aiProcessingStatus
                    }
                    state.copy(isLoading = false, document = doc, aiProcessingStatus = status)
                }
            }
        }
    }

    private fun updateTitle(newTitle: String) {
        val docId = currentDocId ?: return
        viewModelScope.launch {
            repository.updateDocumentTitle(docId, newTitle)
        }
    }

    private fun acceptPrivacyConsent() {
        _uiState.update { it.copy(hasConsentedToPrivacy = true) }
    }

    private fun runOcrAndAiAnalysis(context: Context) {
        val docId = currentDocId ?: return

        if (!_uiState.value.hasConsentedToPrivacy) {
            viewModelScope.launch {
                _uiEffect.emit(DetailEffect.ShowPrivacyDialog)
            }
            return
        }

        viewModelScope.launch {
            val doc = _uiState.value.document

            var rawOcrText = doc?.rawOcrText
            if (rawOcrText.isNullOrEmpty()) {
                _uiState.update { it.copy(aiProcessingStatus = AiProcessingStatus.OcrLoading) }
                val ocrResult = repository.extractTextFromImage(docId, context)
                if (ocrResult.isFailure) {
                    val errorMsg = ocrResult.exceptionOrNull()?.localizedMessage ?: "OCR failed"
                    _uiState.update { it.copy(aiProcessingStatus = AiProcessingStatus.Error(errorMsg)) }
                    _uiEffect.emit(DetailEffect.ShowToast(errorMsg))
                    return@launch
                }
                rawOcrText = ocrResult.getOrNull()
            }

            _uiState.update { it.copy(aiProcessingStatus = AiProcessingStatus.AiLoading) }
            val aiResult = repository.analyzeDocumentWithGemini(docId)

            if (aiResult.isSuccess) {
                val (summary, category) = aiResult.getOrThrow()
                _uiState.update {
                    it.copy(aiProcessingStatus = AiProcessingStatus.Success(summary, category))
                }
            } else {
                val errorMsg = aiResult.exceptionOrNull()?.localizedMessage ?: "Gemini analysis failed"
                _uiState.update { it.copy(aiProcessingStatus = AiProcessingStatus.Error(errorMsg)) }
                _uiEffect.emit(DetailEffect.ShowToast(errorMsg))
            }
        }
    }

    private fun deleteDocument() {
        val doc = _uiState.value.document ?: return
        viewModelScope.launch {
            repository.deleteDocument(doc)
            _uiEffect.emit(DetailEffect.NavigateBack)
        }
    }
}
