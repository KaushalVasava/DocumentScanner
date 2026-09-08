package com.kaushalvasava.apps.documind.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kaushalvasava.apps.documind.R
import com.kaushalvasava.apps.documind.domain.repository.CompressionTarget
import com.kaushalvasava.apps.documind.domain.repository.QualityMode
import com.kaushalvasava.apps.documind.ui.detail.AiProcessingStatus
import androidx.compose.material3.FilterChip
import androidx.compose.ui.graphics.Color
import com.kaushalvasava.apps.documind.ui.detail.DetailEffect
import com.kaushalvasava.apps.documind.ui.detail.DetailIntent
import com.kaushalvasava.apps.documind.ui.detail.DetailViewModel
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    docId: String,
    onNavigateBack: () -> Unit,
    onNavigateToPdfViewer: (String) -> Unit = {},
    viewModel: DetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showPrivacySheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameInput by remember { mutableStateOf("") }
    var showCompressSheet by remember { mutableStateOf(false) }
    var compressMode by remember { mutableStateOf(0) }
    var selectedPercentage by remember { mutableStateOf(50) }
    var selectedTargetSizeMb by remember { mutableStateOf(1f) }
    var qualityMode by remember { mutableStateOf(QualityMode.MAINTAIN_QUALITY) }

    LaunchedEffect(docId) {
        viewModel.handleIntent(DetailIntent.LoadDocument(docId))
    }

    LaunchedEffect(Unit) {
        viewModel.uiEffect.collect { effect ->
            when (effect) {
                DetailEffect.ShowPrivacyDialog -> showPrivacySheet = true
                is DetailEffect.ShowToast -> Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                DetailEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    val sheetState = rememberModalBottomSheetState()

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Document") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameInput.isNotBlank()) {
                            viewModel.handleIntent(DetailIntent.UpdateTitle(renameInput.trim()))
                        }
                        showRenameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPrivacySheet) {
        ModalBottomSheet(
            onDismissRequest = { showPrivacySheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "DocuMind Cloud AI Analysis",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "DocuMind uses Google Gemini to analyze your documents. Your extracted text will be sent to the cloud securely.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = { showPrivacySheet = false }
                    ) {
                        Text("Decline")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            showPrivacySheet = false
                            viewModel.handleIntent(DetailIntent.AcceptPrivacyConsent)
                            viewModel.handleIntent(DetailIntent.RunOcrAndAiAnalysis(context))
                        }
                    ) {
                        Text("Accept & Proceed")
                    }
                }
            }
        }
    }

    if (showCompressSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCompressSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp)
            ) {
                Text(
                    text = "Compress PDF Document",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text("Compression Type", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = compressMode == 0,
                        onClick = { compressMode = 0 },
                        label = { Text("By Percentage") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = compressMode == 1,
                        onClick = { compressMode = 1 },
                        label = { Text("By Target Size") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (compressMode == 0) {
                    Text("Reduction Percentage", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(25, 50, 75).forEach { pct ->
                            FilterChip(
                                selected = selectedPercentage == pct,
                                onClick = { selectedPercentage = pct },
                                label = { Text("$pct%") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Text("Target File Size", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.5f to "500 KB", 1f to "1 MB", 2f to "2 MB", 5f to "5 MB").forEach { (sizeMb, label) ->
                            FilterChip(
                                selected = selectedTargetSizeMb == sizeMb,
                                onClick = { selectedTargetSizeMb = sizeMb },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Quality Setting", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = qualityMode == QualityMode.MAINTAIN_QUALITY,
                        onClick = { qualityMode = QualityMode.MAINTAIN_QUALITY },
                        label = { Text("Maintain Quality") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = qualityMode == QualityMode.WITHOUT_MAINTAINING_QUALITY,
                        onClick = { qualityMode = QualityMode.WITHOUT_MAINTAINING_QUALITY },
                        label = { Text("Max Compression") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        showCompressSheet = false
                        val target = if (compressMode == 0) {
                            CompressionTarget.ByPercentage(selectedPercentage)
                        } else {
                            CompressionTarget.ByTargetSize((selectedTargetSizeMb * 1024 * 1024).toLong())
                        }
                        viewModel.handleIntent(DetailIntent.CompressPdf(qualityMode, target))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start Compression")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            renameInput = state.document?.title ?: ""
                            showRenameDialog = true
                        }
                    ) {
                        Text(
                            text = state.document?.title ?: "Document Detail",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.height(18.dp)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        },
        bottomBar = {
            HorizontalFloatingToolbar(
                onDelete = { viewModel.handleIntent(DetailIntent.DeleteDocument) },
                onShare = {
                    val pdfUriString = state.document?.pdfUri
                    if (pdfUriString != null) {
                        sharePdf(context, pdfUriString)
                    } else {
                        Toast.makeText(context, "No PDF available for sharing", Toast.LENGTH_SHORT).show()
                    }
                },
                onRunAi = {
                    viewModel.handleIntent(DetailIntent.RunOcrAndAiAnalysis(context))
                },
                isLoading = state.aiProcessingStatus is AiProcessingStatus.OcrLoading || state.aiProcessingStatus is AiProcessingStatus.AiLoading
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // Document Image Preview taking up top 60% of viewport height
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.6f)
                    .height(380.dp)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (state.document?.jpegUri != null) {
                    AsyncImage(
                        model = state.document?.jpegUri,
                        contentDescription = "Scanned Document",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_pdf),
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // PDF Document Ready Card
            val pdfUriStr = state.document?.pdfUri
            if (pdfUriStr != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_pdf),
                                    contentDescription = "PDF Icon",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.height(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "PDF Document",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    val fileSizeText = remember(pdfUriStr, state.document?.timestamp) {
                                        try {
                                            val uri = Uri.parse(pdfUriStr)
                                            if (uri.scheme == "file") {
                                                val file = File(uri.path ?: "")
                                                if (file.exists()) formatFileSize(file.length()) else null
                                            } else null
                                        } catch (e: Exception) {
                                            null
                                        }
                                    }
                                    if (fileSizeText != null) {
                                        Text(
                                            text = "Size: $fileSizeText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { onNavigateToPdfViewer(pdfUriStr) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                Text("Open")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { showCompressSheet = true },
                            enabled = !state.isCompressing,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            if (state.isCompressing) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .height(18.dp)
                                        .width(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Compressing PDF...")
                            } else {
                                Text("Compress PDF (Reduce Size)")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                val title = state.document?.title ?: "Document"
                                downloadPdf(context, pdfUriStr, title)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Text("📥 Download PDF")
                        }
                    }
                }
            }

            // AI Insights Container (Emphasized Material 3 Tertiary Container)
            val doc = state.document
            if (doc?.aiSummary != null || state.aiProcessingStatus !is AiProcessingStatus.Idle) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "✨ AI Insights",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }

                            val categoryName = when (val status = state.aiProcessingStatus) {
                                is AiProcessingStatus.Success -> status.category
                                else -> doc?.categoryTag?.name ?: "OTHER"
                            }

                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = categoryName,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    labelColor = MaterialTheme.colorScheme.onTertiary
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when (val status = state.aiProcessingStatus) {
                            AiProcessingStatus.OcrLoading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .height(20.dp)
                                            .width(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Performing ML Kit Text Extraction...")
                                }
                            }
                            AiProcessingStatus.AiLoading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .height(20.dp)
                                            .width(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Analyzing with Gemini AI...")
                                }
                            }
                            is AiProcessingStatus.Success -> {
                                Text(
                                    text = status.summary,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            is AiProcessingStatus.Error -> {
                                Text(
                                    text = "Error: ${status.message}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            AiProcessingStatus.Idle -> {
                                if (doc?.aiSummary != null) {
                                    Text(
                                        text = doc.aiSummary,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun openPdf(context: Context, pdfUriString: String) {
    try {
        val uri = Uri.parse(pdfUriString)
        val contentUri = if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
        } else {
            uri
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "Unable to open PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

private fun sharePdf(context: Context, pdfUriString: String) {
    try {
        val uri = Uri.parse(pdfUriString)
        val contentUri = if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
        } else {
            uri
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Document PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "Unable to share PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun HorizontalFloatingToolbar(
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onRunAi: () -> Unit,
    isLoading: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50.dp),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Document",
                    tint = MaterialTheme.colorScheme.error
                )
            }

            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share PDF",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = onRunAi,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .height(16.dp)
                            .width(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onTertiary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Processing...")
                } else {
                    Text("✨ Run AI Analysis")
                }
            }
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

private fun downloadPdf(context: Context, pdfUriString: String, documentTitle: String) {
    try {
        val uri = Uri.parse(pdfUriString)
        val sourceFile = if (uri.scheme == "file") {
            File(uri.path ?: return)
        } else {
            return
        }

        if (!sourceFile.exists()) {
            Toast.makeText(context, "PDF file not found", Toast.LENGTH_SHORT).show()
            return
        }

        val fileName = "${documentTitle.replace("\\s+".toRegex(), "_")}_${System.currentTimeMillis()}.pdf"

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            val destUri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (destUri != null) {
                resolver.openOutputStream(destUri)?.use { output ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }
                Toast.makeText(context, "PDF downloaded to Downloads folder", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Failed to download PDF", Toast.LENGTH_SHORT).show()
            }
        } else {
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val destFile = File(downloadsDir, fileName)
            sourceFile.copyTo(destFile, overwrite = true)
            Toast.makeText(context, "PDF downloaded to Downloads folder", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Download failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
