package com.kaushalvasava.apps.documind.ui.screen

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.pdf.ExperimentalPdfApi
import androidx.pdf.Highlight
import androidx.pdf.PdfDocument
import androidx.pdf.PdfRect
import androidx.pdf.SandboxedPdfLoader
import androidx.pdf.compose.PdfViewer
import androidx.pdf.compose.PdfViewerState
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import com.kaushalvasava.apps.documind.R
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private data class SearchMatch(
    val pageNum: Int,
    val rectF: RectF
)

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
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    val pdfLoader = remember { SandboxedPdfLoader(context, Dispatchers.Default) }
    val pdfViewerState = remember { PdfViewerState() }

    var pdfDocument by remember(pdfUri) { mutableStateOf<PdfDocument?>(null) }
    var isLoading by remember(pdfUri) { mutableStateOf(true) }
    var errorMessage by remember(pdfUri) { mutableStateOf<String?>(null) }

    // Search state
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchMatches by remember { mutableStateOf<List<SearchMatch>>(emptyList()) }
    var currentMatchIndex by remember { mutableIntStateOf(0) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    // Menu state
    var showMenu by remember { mutableStateOf(false) }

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

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }

    // Function to perform document search with native + ML Kit fallback
    fun performSearch(query: String) {
        searchJob?.cancel()

        val doc = pdfDocument
        val trimmedQuery = query.trim()

        if (doc == null || trimmedQuery.isBlank()) {
            isSearching = false
            searchMatches = emptyList()
            currentMatchIndex = 0
            pdfViewerState.setHighlights(emptyList())
            return
        }

        searchJob = coroutineScope.launch {
            isSearching = true
            try {
                // Try 1: Native PDF Search
                var matches: List<SearchMatch> = withContext(Dispatchers.Default) {
                    ensureActive()
                    val list = mutableListOf<SearchMatch>()
                    try {
                        val sparseArray = doc.searchDocument(trimmedQuery, 0 until doc.pageCount)
                        for (i in 0 until sparseArray.size()) {
                            ensureActive()
                            val pageNum = sparseArray.keyAt(i)
                            val boundsList = sparseArray.valueAt(i)
                            for (pageMatch in boundsList) {
                                for (rectF in pageMatch.bounds) {
                                    list.add(SearchMatch(pageNum, rectF))
                                }
                            }
                        }
                    } catch (t: Throwable) {
                        // Native search not supported on device or image-based PDF
                    }
                    list
                }

                // Try 2: ML Kit Text Recognition fallback for scanned / image PDFs
                if (matches.isEmpty()) {
                    ensureActive()
                    matches = searchWithMlKit(context, pdfUri, trimmedQuery, doc.pageCount)
                }

                ensureActive()

                // Final check to prevent race conditions if text was cleared while searching
                if (searchQuery.trim().isBlank()) {
                    searchMatches = emptyList()
                    currentMatchIndex = 0
                    pdfViewerState.setHighlights(emptyList())
                } else {
                    searchMatches = matches
                    currentMatchIndex = 0

                    if (matches.isNotEmpty()) {
                        updateHighlightsAndScroll(matches, 0, pdfViewerState, coroutineScope)
                    } else {
                        pdfViewerState.setHighlights(emptyList())
                    }
                }
            } catch (e: CancellationException) {
                // Job cancelled by new search or query clear; ignore
            } catch (e: Exception) {
                Toast.makeText(context, context.getString(R.string.search_error, e.message), Toast.LENGTH_SHORT).show()
            } finally {
                isSearching = false
            }
        }
    }

    Scaffold(
        topBar = {
            if (isSearchActive) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    performSearch(it)
                                },
                                placeholder = { Text(stringResource(R.string.search_in_pdf)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        keyboardController?.hide()
                                        performSearch(searchQuery)
                                    }
                                ),
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = {
                                            searchJob?.cancel()
                                            searchQuery = ""
                                            performSearch("")
                                        }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear search"
                                            )
                                        }
                                    }
                                }
                            )

                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .height(24.dp)
                                        .width(24.dp)
                                        .padding(horizontal = 4.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (searchMatches.isNotEmpty() && searchQuery.isNotBlank()) {
                                Text(
                                    text = "${currentMatchIndex + 1}/${searchMatches.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                IconButton(
                                    onClick = {
                                        if (searchMatches.isNotEmpty()) {
                                            val newIndex = if (currentMatchIndex > 0) currentMatchIndex - 1 else searchMatches.size - 1
                                            currentMatchIndex = newIndex
                                            updateHighlightsAndScroll(searchMatches, newIndex, pdfViewerState, coroutineScope)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Previous match"
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (searchMatches.isNotEmpty()) {
                                            val newIndex = (currentMatchIndex + 1) % searchMatches.size
                                            currentMatchIndex = newIndex
                                            updateHighlightsAndScroll(searchMatches, newIndex, pdfViewerState, coroutineScope)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Next match"
                                    )
                                }
                            } else if (searchQuery.isNotBlank()) {
                                Text(
                                    text = "0 matches",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                searchJob?.cancel()
                                isSearchActive = false
                                searchQuery = ""
                                searchMatches = emptyList()
                                pdfViewerState.setHighlights(emptyList())
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close search"
                            )
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = {
                        Text(
                            text = "PDF Viewer",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                        if (pdfDocument != null) {
                            IconButton(
                                onClick = { isSearchActive = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search PDF"
                                )
                            }

                            IconButton(
                                onClick = { sharePdf(context, pdfUri) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share PDF"
                                )
                            }

                            IconButton(
                                onClick = { printPdf(context, pdfUri) }
                            ) {
                                Text(
                                    text = "🖨️",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Box {
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More Options"
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.download_save_pdf)) },
                                        leadingIcon = {
                                            Text(
                                                text = "📥",
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            downloadPdfFile(context, pdfUri)
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }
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
                        Spacer(modifier = Modifier.height(8.dp))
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
                        onUrlLinkClicked = { _ ->
                            true
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalPdfApi::class)
private fun updateHighlightsAndScroll(
    matches: List<SearchMatch>,
    activeIndex: Int,
    pdfViewerState: PdfViewerState,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    if (matches.isEmpty() || activeIndex !in matches.indices) return

    val activeMatch = matches[activeIndex]

    val highlights = matches.mapIndexed { index, match ->
        val colorInt = if (index == activeIndex) {
            AndroidColor.rgb(255, 152, 0) // Orange for active match
        } else {
            AndroidColor.rgb(255, 235, 59) // Yellow for other matches
        }
        Highlight(
            area = PdfRect(match.pageNum, match.rectF),
            color = colorInt
        )
    }

    pdfViewerState.setHighlights(highlights)

    coroutineScope.launch {
        pdfViewerState.scrollToPage(activeMatch.pageNum)
    }
}

private suspend fun searchWithMlKit(
    context: Context,
    pdfUri: Uri,
    query: String,
    pageCount: Int
): List<SearchMatch> = withContext(Dispatchers.IO) {
    val matches = mutableListOf<SearchMatch>()
    val queryLower = query.lowercase().trim()
    if (queryLower.isBlank()) return@withContext emptyList()

    val pfd = try {
        context.contentResolver.openFileDescriptor(pdfUri, "r") ?: return@withContext emptyList()
    } catch (e: Exception) {
        return@withContext emptyList()
    }

    try {
        val pdfRenderer = PdfRenderer(pfd)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val totalPages = minOf(pdfRenderer.pageCount, pageCount)

        for (pageNum in 0 until totalPages) {
            coroutineContext.ensureActive()
            val page = pdfRenderer.openPage(pageNum)
            val renderWidth = page.width
            val renderHeight = page.height

            val bitmap = Bitmap.createBitmap(renderWidth, renderHeight, Bitmap.Config.ARGB_8888)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()

            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val visionText = try {
                recognizer.process(inputImage).awaitTask()
            } catch (e: Exception) {
                bitmap.recycle()
                null
            }
            bitmap.recycle()

            if (visionText != null) {
                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        val lineTextLower = line.text.lowercase()
                        var startIndex = lineTextLower.indexOf(queryLower)
                        while (startIndex != -1) {
                            val endIndex = startIndex + queryLower.length

                            var currentCharIndex = 0
                            val matchingBoxes = mutableListOf<RectF>()

                            for (element in line.elements) {
                                val elemStart = currentCharIndex
                                val elemEnd = currentCharIndex + element.text.length

                                if (elemEnd > startIndex && elemStart < endIndex) {
                                    element.boundingBox?.let { box ->
                                        matchingBoxes.add(
                                            RectF(
                                                box.left.toFloat(),
                                                box.top.toFloat(),
                                                box.right.toFloat(),
                                                box.bottom.toFloat()
                                            )
                                        )
                                    }
                                }
                                currentCharIndex = elemEnd + 1
                            }

                            if (matchingBoxes.isNotEmpty()) {
                                var minLeft = matchingBoxes[0].left
                                var minTop = matchingBoxes[0].top
                                var maxRight = matchingBoxes[0].right
                                var maxBottom = matchingBoxes[0].bottom

                                for (b in matchingBoxes) {
                                    if (b.left < minLeft) minLeft = b.left
                                    if (b.top < minTop) minTop = b.top
                                    if (b.right > maxRight) maxRight = b.right
                                    if (b.bottom > maxBottom) maxBottom = b.bottom
                                }

                                matches.add(SearchMatch(pageNum, RectF(minLeft, minTop, maxRight, maxBottom)))
                            }

                            startIndex = lineTextLower.indexOf(queryLower, startIndex + 1)
                        }
                    }
                }
            }
        }
        pdfRenderer.close()
    } catch (e: Exception) {
        if (e is CancellationException) throw e
    } finally {
        try {
            pfd.close()
        } catch (_: Exception) {}
    }

    matches
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
}

private fun printPdf(context: Context, pdfUri: Uri) {
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, context.getString(R.string.printing_service_not_available), Toast.LENGTH_SHORT).show()
            return
        }

        val jobName = "DocuMind_Document_Print"
        val printAdapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("Document.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Destination file descriptor is null")
                    return
                }
                try {
                    context.contentResolver.openInputStream(pdfUri)?.use { input ->
                        ParcelFileDescriptor.AutoCloseOutputStream(destination).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.localizedMessage)
                }
            }
        }

        printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.print_failed, e.localizedMessage), Toast.LENGTH_SHORT).show()
    }
}

private fun sharePdf(context: Context, pdfUri: Uri) {
    try {
        val contentUri = if (pdfUri.scheme == "file") {
            val file = File(pdfUri.path ?: return)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
        } else {
            pdfUri
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.unable_to_share_pdf, e.localizedMessage), Toast.LENGTH_SHORT).show()
    }
}

private fun downloadPdfFile(context: Context, pdfUri: Uri) {
    try {
        val fileName = "DocuMind_${System.currentTimeMillis()}.pdf"

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            val destUri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (destUri != null) {
                resolver.openOutputStream(destUri)?.use { output ->
                    resolver.openInputStream(pdfUri)?.use { input ->
                        input.copyTo(output)
                    }
                }
                Toast.makeText(context, context.getString(R.string.pdf_saved_to_downloads_folder), Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, context.getString(R.string.failed_to_save_pdf), Toast.LENGTH_SHORT).show()
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()
            val destFile = File(downloadsDir, fileName)
            context.contentResolver.openInputStream(pdfUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Toast.makeText(context, context.getString(R.string.pdf_saved_to_downloads_folder), Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.download_failed, e.localizedMessage), Toast.LENGTH_SHORT).show()
    }
}
