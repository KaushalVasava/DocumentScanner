package com.kaushalvasava.apps.documind.ui.screen

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.pdf.ExperimentalPdfApi
import androidx.pdf.PdfDocument
import androidx.pdf.PdfLoader
import androidx.pdf.SandboxedPdfLoader
import androidx.pdf.compose.*
import kotlinx.coroutines.Dispatchers

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalPdfApi::class
)
@Composable
fun PdfViewerScreen(
    pdfUri: Uri,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val pdfLoader = remember { SandboxedPdfLoader(context, Dispatchers.Default) }
    val pdfViewerState = remember {
        PdfViewerState()
    }

    var pdfDocument by remember(pdfUri) {
        mutableStateOf<PdfDocument?>(null)
    }

    var isLoading by remember(pdfUri) {
        mutableStateOf(true)
    }

    var errorMessage by remember(pdfUri) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(pdfUri) {
        isLoading = true
        errorMessage = null
        pdfDocument = null

        try {
            pdfDocument = pdfLoader.openDocument(
                uri = pdfUri,
                password = null
            )
        } catch (e: Exception) {
            errorMessage = e.message ?: "Unable to open PDF"
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "PDF Viewer",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Unable to open PDF",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(
                            text = errorMessage ?: "Unknown error",
                            textAlign = TextAlign.Center
                        )
                    }
                }

                pdfDocument != null -> {
                    PdfViewer(
                        pdfDocument = pdfDocument!!,
                        state = pdfViewerState,
                        modifier = Modifier.fillMaxSize(),
                        onFirstContentLoad = {
                            // PDF loaded successfully
                        },
                        onUrlLinkClicked = { uri ->
                            true
                        }
                    )
                }
            }
        }
    }
}