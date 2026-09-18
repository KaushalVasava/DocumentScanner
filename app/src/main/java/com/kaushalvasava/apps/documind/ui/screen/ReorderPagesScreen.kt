package com.kaushalvasava.apps.documind.ui.screen

import android.app.Activity
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.kaushalvasava.apps.documind.R
import com.kaushalvasava.apps.documind.ui.review.ReviewEvent
import com.kaushalvasava.apps.documind.ui.review.ReviewViewModel
import com.kaushalvasava.apps.documind.ui.review.ScannedPage
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderPagesScreen(
    onNavigateBack: () -> Unit,
    viewModel: ReviewViewModel
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val activity = context as? Activity

    var pageToDelete by remember { mutableStateOf<ScannedPage?>(null) }

    // Scanner for "+ Add Page"
    val scannerOptions = remember {
        GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
    }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanningResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val newPageUris = scanningResult?.pages?.map { it.imageUri } ?: emptyList()
            if (newPageUris.isNotEmpty()) {
                viewModel.handleEvent(ReviewEvent.AddNewPages(newPageUris))
            }
        }
    }

    val scannerClient = remember {
        GmsDocumentScanning.getClient(scannerOptions)
    }

    val launchScanner: () -> Unit = {
        activity?.let {
            scannerClient.getStartScanIntent(it)
                .addOnSuccessListener { intentSender ->
                    scannerLauncher.launch(
                        IntentSenderRequest.Builder(intentSender).build()
                    )
                }
                .addOnFailureListener { e ->
                    Log.e("ReorderPagesScreen", "Failed to launch scanner: ${e.message}")
                    Toast.makeText(context, context.getString(R.string.could_not_add_pages), Toast.LENGTH_SHORT).show()
                }
        }
    }

    // Confirmation Dialog on Delete
    if (pageToDelete != null) {
        val targetPage = pageToDelete
        AlertDialog(
            onDismissRequest = { pageToDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.delete_page_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_page_confirm_msg, targetPage?.pageNumber ?: 1)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (targetPage != null) {
                            val index = state.pages.indexOfFirst { it.id == targetPage.id }
                            if (index >= 0) {
                                viewModel.handleEvent(ReviewEvent.DeletePage(index))
                            }
                        }
                        pageToDelete = null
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
                OutlinedButton(onClick = { pageToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.reorder_pages),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.pages_drag_subtitle, state.pages.size),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onNavigateBack) {
                        Text(
                            text = stringResource(R.string.done),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Info Banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        SixDotDragHandleIcon(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = stringResource(R.string.reorder_banner_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Add Page Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { launchScanner() },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.add_page),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 15.sp
                    )
                }
            }

            // 3. 2-Column Grid of Scanned Pages with Drag-and-Drop Reordering
            ReorderablePageGrid(
                pages = state.pages,
                onReorder = { reordered ->
                    viewModel.handleEvent(ReviewEvent.ApplyReorderedPages(reordered))
                },
                onDeleteClick = { page ->
                    pageToDelete = page
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SixDotDragHandleIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(tint))
            Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(tint))
            Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(tint))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(tint))
            Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(tint))
            Box(modifier = Modifier.size(3.5.dp).clip(CircleShape).background(tint))
        }
    }
}

@Composable
private fun ReorderablePageGrid(
    pages: List<ScannedPage>,
    onReorder: (List<ScannedPage>) -> Unit,
    onDeleteClick: (ScannedPage) -> Unit,
    modifier: Modifier = Modifier
) {
    var localPages by remember(pages) { mutableStateOf(pages) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val currentLocalPages by rememberUpdatedState(localPages)
    val currentOnReorder by rememberUpdatedState(onReorder)

    LaunchedEffect(pages) {
        localPages = pages
    }

    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val gridWidth = this.maxWidth
        val spacing = 12.dp
        val cardWidth = (gridWidth - spacing) / 2
        val cardHeight = 310.dp

        val cellWidthPx = with(density) { (cardWidth + spacing).toPx() }
        val cellHeightPx = with(density) { (cardHeight + spacing).toPx() }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = (draggedId == null),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            itemsIndexed(
                items = localPages,
                key = { _, page -> page.id }
            ) { _, page ->
                val isDragging = (draggedId == page.id)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .then(if (isDragging) Modifier.zIndex(10f) else Modifier)
                        .graphicsLayer {
                            if (isDragging) {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = 1.05f
                                scaleY = 1.05f
                                shadowElevation = 12.dp.toPx()
                            }
                        },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (isDragging) 8.dp else 1.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Header: Page title & Drag Handle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Page ${page.pageNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Touch & Drag ONLY active on the drag handle icon
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .pointerInput(page.id) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggedId = page.id
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val activeList = currentLocalPages
                                                val currentIdx = activeList.indexOfFirst { it.id == draggedId }
                                                if (currentIdx == -1) return@detectDragGestures

                                                dragOffset += dragAmount

                                                val deltaCol = (dragOffset.x / cellWidthPx).roundToInt()
                                                val deltaRow = (dragOffset.y / cellHeightPx).roundToInt()

                                                if (deltaCol != 0 || deltaRow != 0) {
                                                    val currentRow = currentIdx / 2
                                                    val currentCol = currentIdx % 2

                                                    val maxRow = (activeList.size - 1) / 2
                                                    val targetRow = (currentRow + deltaRow).coerceIn(0, maxRow)
                                                    val targetCol = (currentCol + deltaCol).coerceIn(0, 1)

                                                    val targetIdx = ((targetRow * 2) + targetCol).coerceIn(0, activeList.lastIndex)

                                                    if (targetIdx != currentIdx) {
                                                        val list = activeList.toMutableList()
                                                        val item = list.removeAt(currentIdx)
                                                        list.add(targetIdx, item)

                                                        val actualTargetRow = targetIdx / 2
                                                        val actualTargetCol = targetIdx % 2

                                                        val actualRowChange = actualTargetRow - currentRow
                                                        val actualColChange = actualTargetCol - currentCol

                                                        dragOffset -= Offset(
                                                            actualColChange * cellWidthPx,
                                                            actualRowChange * cellHeightPx
                                                        )

                                                        val reindexed = list.mapIndexed { idx, p -> p.copy(pageNumber = idx + 1) }
                                                        localPages = reindexed
                                                        currentOnReorder(reindexed)
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                draggedId = null
                                                dragOffset = Offset.Zero
                                                currentOnReorder(currentLocalPages)
                                            },
                                            onDragCancel = {
                                                draggedId = null
                                                dragOffset = Offset.Zero
                                                currentOnReorder(currentLocalPages)
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                SixDotDragHandleIcon(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Center Vertical Rectangular Preview Image
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .border(
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = page.imageUri,
                                contentDescription = "Page ${page.pageNumber}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Bottom Delete Button
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = { onDeleteClick(page) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Page ${page.pageNumber}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
