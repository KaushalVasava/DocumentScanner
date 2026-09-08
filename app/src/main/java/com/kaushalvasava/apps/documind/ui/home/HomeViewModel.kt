package com.kaushalvasava.apps.documind.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaushalvasava.apps.documind.data.local.entity.DocumentEntity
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
class HomeViewModel @Inject constructor(
    private val repository: DocuMindRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeState())
    val uiState: StateFlow<HomeState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<HomeEffect>()
    val uiEffect: SharedFlow<HomeEffect> = _uiEffect.asSharedFlow()

    init {
        handleIntent(HomeIntent.LoadDocuments)
    }

    fun handleIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.LoadDocuments -> loadDocuments()
            is HomeIntent.OnScanSuccess -> onScanSuccess(intent)
            is HomeIntent.DeleteDocument -> deleteDocument(intent.document)
        }
    }

    private fun deleteDocument(document: DocumentEntity) {
        viewModelScope.launch {
            try {
                repository.deleteDocument(document)
            } catch (e: Exception) {
                _uiEffect.emit(HomeEffect.ShowError(e.localizedMessage ?: "Failed to delete document"))
            }
        }
    }

    private fun loadDocuments() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getAllDocuments().collect { docs ->
                _uiState.update { it.copy(isLoading = false, documents = docs) }
            }
        }
    }

    private fun onScanSuccess(intent: HomeIntent.OnScanSuccess) {
        viewModelScope.launch {
            try {
                val newId = repository.saveScannedDocument(
                    jpegUri = intent.jpegUri,
                    pdfUri = intent.pdfUri,
                    title = intent.title,
                    context = intent.context
                )
                _uiEffect.emit(HomeEffect.NavigateToDetail(newId))
            } catch (e: Exception) {
                _uiEffect.emit(HomeEffect.ShowError(e.localizedMessage ?: "Failed to save scan"))
            }
        }
    }
}
