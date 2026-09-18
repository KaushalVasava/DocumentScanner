package com.kaushalvasava.apps.documind.ui.screen

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kaushalvasava.apps.documind.R
import com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory
import com.kaushalvasava.apps.documind.domain.repository.CompressionTarget
import com.kaushalvasava.apps.documind.domain.repository.QualityMode
import com.kaushalvasava.apps.documind.ui.detail.AiProcessingStatus
import com.kaushalvasava.apps.documind.ui.detail.DetailEffect
import com.kaushalvasava.apps.documind.ui.detail.DetailIntent
import com.kaushalvasava.apps.documind.ui.detail.DetailViewModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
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
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCompressSheet by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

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
    val doc = state.document

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.rename_document)) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text(stringResource(R.string.document_title)) },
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
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_document_title)) },
            text = { Text(stringResource(R.string.delete_document_msg)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.handleIntent(DetailIntent.DeleteDocument)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showCategoryDialog) {
        var selectedCategory by remember(doc?.categoryTag) { mutableStateOf(doc?.categoryTag ?: DocumentCategory.OTHER) }

        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text(stringResource(R.string.move)) },
            text = {
                Column {
                    Text(
                        text = "Select a category to move this document:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DocumentCategory.entries.forEach { cat ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCategory = cat }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = (selectedCategory == cat),
                                onClick = { selectedCategory = cat }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = cat.displayName)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.handleIntent(DetailIntent.UpdateCategory(selectedCategory))
                        showCategoryDialog = false
                    }
                ) {
                    Text(stringResource(R.string.move))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCategoryDialog = false }) {
                    Text(stringResource(R.string.cancel))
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
                        Text(stringResource(R.string.decline))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            showPrivacySheet = false
                            viewModel.handleIntent(DetailIntent.AcceptPrivacyConsent)
                            viewModel.handleIntent(DetailIntent.RunOcrAndAiAnalysis(context))
                        }
                    ) {
                        Text(stringResource(R.string.accept_and_proceed))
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

                Text(stringResource(R.string.compression_type), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = compressMode == 0,
                        onClick = { compressMode = 0 },
                        label = { Text(stringResource(R.string.by_percentage)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = compressMode == 1,
                        onClick = { compressMode = 1 },
                        label = { Text(stringResource(R.string.by_target_size)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (compressMode == 0) {
                    Text(stringResource(R.string.reduction_percentage), style = MaterialTheme.typography.bodyMedium)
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
                    Text(stringResource(R.string.target_file_size), style = MaterialTheme.typography.bodyMedium)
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
                Text(stringResource(R.string.quality_setting), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = qualityMode == QualityMode.MAINTAIN_QUALITY,
                        onClick = { qualityMode = QualityMode.MAINTAIN_QUALITY },
                        label = { Text(stringResource(R.string.maintain_quality)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = qualityMode == QualityMode.WITHOUT_MAINTAINING_QUALITY,
                        onClick = { qualityMode = QualityMode.WITHOUT_MAINTAINING_QUALITY },
                        label = { Text(stringResource(R.string.max_compression)) },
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
                    if (state.isCompressing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.compressing))
                    } else {
                        Text(stringResource(R.string.start_compression))
                    }
                }
            }
        }
    }

    val pageCount = remember(doc?.pdfUri) {
        getPdfPageCount(context, doc?.pdfUri)
    }

    val fileSizeStr = remember(doc?.pdfUri, state.isCompressing) {
        getFileSizeString(context, doc?.pdfUri)
    }

    val monthYearStr = remember(doc?.timestamp) {
        if (doc != null) {
            SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(doc.timestamp))
        } else {
            "September 2026"
        }
    }

    val createdTimeStr = remember(doc?.timestamp) {
        if (doc != null) formatCreatedTime(doc.timestamp) else "Created today, 10:15 AM"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = doc?.title ?: "Electricity Bill",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Options"
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.run_ai_analysis)) },
                                onClick = {
                                    showMenu = false
                                    viewModel.handleIntent(DetailIntent.RunOcrAndAiAnalysis(context))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.print_document)) },
                                onClick = {
                                    showMenu = false
                                    printPdf(context, doc?.pdfUri, doc?.title ?: "Document")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.download_pdf)) },
                                onClick = {
                                    showMenu = false
                                    val pdfUri = doc?.pdfUri
                                    if (pdfUri != null) {
                                        downloadPdf(context, pdfUri, doc.title)
                                    } else {
                                        Toast.makeText(context, context.getString(R.string.no_pdf_file_available), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Image Preview Box with Crop Corner Markers
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                // Corner Crop Markers
                CornerBracketsOverlay(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                    bracketLength = 22.dp
                )

                // Image content
                if (doc?.jpegUri != null) {
                    AsyncImage(
                        model = doc.jpegUri,
                        contentDescription = "Scanned Document",
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(360.dp)
                            .padding(16.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.FillBounds
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_pdf),
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Page count overlay badge at bottom-right inside preview box
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.75f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "1 / $pageCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.surface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Document Title & Category Badge Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = doc?.title ?: "Electricity Bill",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))

                val categoryText = when (doc?.categoryTag) {
                    DocumentCategory.INVOICE -> "Utility / Paid"
                    DocumentCategory.RECEIPT -> "Receipt / Paid"
                    DocumentCategory.FORM -> "Tax Form"
                    DocumentCategory.NOTE -> "Notes"
                    DocumentCategory.OTHER -> "Utility / Paid"
                    null -> "Utility / Paid"
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.clickable { showCategoryDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                        Text(
                            text = categoryText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Month / Year Subtitle
            Text(
                text = monthYearStr,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Metadata info row (pages · PDF · size • Created time)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$pageCount pages · PDF · $fileSizeStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = createdTimeStr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Status chip: OCR Indexed / AI Analyzed
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.clickable {
                    viewModel.handleIntent(DetailIntent.RunOcrAndAiAnalysis(context))
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (doc?.aiSummary != null) "AI Analyzed" else "OCR Indexed",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons Row: Open PDF & Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Open PDF Button
                Button(
                    onClick = {
                        val pdfUriStr = doc?.pdfUri
                        if (pdfUriStr != null) {
                            onNavigateToPdfViewer(pdfUriStr)
                        } else {
                            Toast.makeText(context, context.getString(R.string.no_pdf_file_available), Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Open PDF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Share Button
                Button(
                    onClick = {
                        val pdfUriStr = doc?.pdfUri
                        if (pdfUriStr != null) {
                            sharePdf(context, pdfUriStr)
                        } else {
                            Toast.makeText(context, context.getString(R.string.no_pdf_available_for_sharing), Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Share",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // AI Insights Section (if available or loading)
            if (doc?.aiSummary != null || state.aiProcessingStatus !is AiProcessingStatus.Idle) {
                Spacer(modifier = Modifier.height(24.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "✨ AI Insights",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = doc?.categoryTag?.displayName ?: "OTHER",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    labelColor = MaterialTheme.colorScheme.onTertiary
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        when (val status = state.aiProcessingStatus) {
                            AiProcessingStatus.OcrLoading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Extracting text with OCR...")
                                }
                            }
                            AiProcessingStatus.AiLoading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Analyzing document with Gemini AI...")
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

            Spacer(modifier = Modifier.height(28.dp))

            // More Section
            Text(
                text = "More",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Rename
                    MoreMenuItem(
                        icon = Icons.Default.Edit,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Rename",
                        subtitle = "${(doc?.title ?: "Electricity_Bill").replace("\\s+".toRegex(), "_")}.pdf",
                        onClick = {
                            renameInput = doc?.title ?: ""
                            showRenameDialog = true
                        }
                    )

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)

                    // Move
                    MoreMenuItem(
                        icon = Icons.Default.DriveFileMove,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Move",
                        subtitle = "My Documents / ${doc?.categoryTag?.displayName ?: "Utilities"}",
                        onClick = { showCategoryDialog = true }
                    )

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)

                    // Compress & Print
                    MoreMenuItem(
                        icon = Icons.Default.Print,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Compress & Print",
                        subtitle = if (state.isCompressing) "Compressing document..." else "Reduce size to 340 KB or send to printer",
                        onClick = { showCompressSheet = true }
                    )

                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), thickness = 1.dp)

                    // Delete
                    MoreMenuItem(
                        icon = Icons.Default.Delete,
                        iconBg = MaterialTheme.colorScheme.errorContainer,
                        iconTint = MaterialTheme.colorScheme.onErrorContainer,
                        title = "Delete",
                        titleColor = MaterialTheme.colorScheme.error,
                        subtitle = "Move to trash bin",
                        trailingTint = MaterialTheme.colorScheme.error,
                        onClick = { showDeleteDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun CornerBracketsOverlay(
    color: Color,
    strokeWidth: Dp,
    bracketLength: Dp
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = strokeWidth.toPx()
        val lenPx = bracketLength.toPx()
        val w = size.width
        val h = size.height
        val pad = 12.dp.toPx()

        // Top-Left corner ┌
        drawLine(color, Offset(pad, pad), Offset(pad + lenPx, pad), strokePx)
        drawLine(color, Offset(pad, pad), Offset(pad, pad + lenPx), strokePx)

        // Top-Right corner ┐
        drawLine(color, Offset(w - pad, pad), Offset(w - pad - lenPx, pad), strokePx)
        drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + lenPx), strokePx)

        // Bottom-Left corner └
        drawLine(color, Offset(pad, h - pad), Offset(pad + lenPx, h - pad), strokePx)
        drawLine(color, Offset(pad, h - pad), Offset(pad, h - pad - lenPx), strokePx)

        // Bottom-Right corner ┘
        drawLine(color, Offset(w - pad, h - pad), Offset(w - pad - lenPx, h - pad), strokePx)
        drawLine(color, Offset(w - pad, h - pad), Offset(w - pad, h - pad - lenPx), strokePx)
    }
}

@Composable
private fun MoreMenuItem(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    titleColor: Color = Color.Unspecified,
    trailingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(iconBg, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (titleColor != Color.Unspecified) titleColor else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = trailingTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun getPdfPageCount(context: Context, pdfUriString: String?): Int {
    if (pdfUriString == null) return 1
    return try {
        val uri = Uri.parse(pdfUriString)
        val pfd: ParcelFileDescriptor? = if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            if (file.exists()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
        } else {
            context.contentResolver.openFileDescriptor(uri, "r")
        }
        pfd?.use { descriptor ->
            val renderer = PdfRenderer(descriptor)
            val count = renderer.pageCount
            renderer.close()
            count
        } ?: 1
    } catch (e: Exception) {
        1
    }
}

private fun getFileSizeString(context: Context, pdfUriString: String?): String {
    if (pdfUriString == null) return "1.2 MB"
    return try {
        val uri = Uri.parse(pdfUriString)
        if (uri.scheme == "file") {
            val file = File(uri.path ?: "")
            if (file.exists()) formatFileSize(file.length()) else "1.2 MB"
        } else {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                formatFileSize(pfd.statSize)
            } ?: "1.2 MB"
        }
    } catch (e: Exception) {
        "1.2 MB"
    }
}

private fun formatFileSize(sizeBytes: Long): String {
    return when {
        sizeBytes < 1024 -> "$sizeBytes B"
        sizeBytes < 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f KB", sizeBytes / 1024.0)
        else -> String.format(Locale.getDefault(), "%.1f MB", sizeBytes / (1024.0 * 1024.0))
    }
}

private fun formatCreatedTime(timestamp: Long): String {
    val date = Date(timestamp)
    val isToday = android.text.format.DateUtils.isToday(timestamp)
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    return if (isToday) {
        "Created today, ${timeFormat.format(date)}"
    } else {
        val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        "Created ${dateFormat.format(date)}"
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
        Toast.makeText(context, context.getString(R.string.unable_to_share_pdf, e.localizedMessage), Toast.LENGTH_SHORT).show()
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
            Toast.makeText(context, context.getString(R.string.pdf_file_not_found), Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, context.getString(R.string.pdf_downloaded_to_downloads_folder), Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, context.getString(R.string.failed_to_download_pdf), Toast.LENGTH_SHORT).show()
            }
        } else {
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val destFile = File(downloadsDir, fileName)
            sourceFile.copyTo(destFile, overwrite = true)
            Toast.makeText(context, context.getString(R.string.pdf_downloaded_to_downloads_folder), Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.download_failed, e.localizedMessage), Toast.LENGTH_SHORT).show()
    }
}

private fun printPdf(context: Context, pdfUriString: String?, documentTitle: String) {
    if (pdfUriString == null) {
        Toast.makeText(context, context.getString(R.string.no_pdf_file_available_to_print), Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? android.print.PrintManager
        if (printManager == null) {
            Toast.makeText(context, context.getString(R.string.printing_not_supported_on_this_device), Toast.LENGTH_SHORT).show()
            return
        }
        val uri = Uri.parse(pdfUriString)
        val file = if (uri.scheme == "file") File(uri.path ?: "") else null
        if (file != null && file.exists()) {
            val printAdapter = object : android.print.PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: android.print.PrintAttributes?,
                    newAttributes: android.print.PrintAttributes?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: android.os.Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val builder = android.print.PrintDocumentInfo.Builder("${documentTitle}.pdf")
                        .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(android.print.PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    callback?.onLayoutFinished(builder.build(), true)
                }

                override fun onWrite(
                    pages: Array<out android.print.PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: android.os.CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    try {
                        file.inputStream().use { input ->
                            FileOutputStream(destination?.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }
            printManager.print(documentTitle, printAdapter, null)
        } else {
            Toast.makeText(context, context.getString(R.string.pdf_file_not_found_for_printing), Toast.LENGTH_SHORT).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.print_failed, e.localizedMessage), Toast.LENGTH_SHORT).show()
    }
}
