package com.kaushalvasava.apps.documind.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.kaushalvasava.apps.documind.data.local.dao.DocumentDao
import com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory
import com.kaushalvasava.apps.documind.data.local.entity.DocumentEntity
import com.kaushalvasava.apps.documind.di.IoDispatcher
import com.kaushalvasava.apps.documind.domain.repository.CompressionTarget
import com.kaushalvasava.apps.documind.domain.repository.DocuMindRepository
import com.kaushalvasava.apps.documind.domain.repository.QualityMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class DocuMindRepositoryImpl @Inject constructor(
    private val documentDao: DocumentDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : DocuMindRepository {

    override fun getAllDocuments(): Flow<List<DocumentEntity>> {
        return documentDao.getAllDocuments()
    }

    override fun getDocumentById(id: String): Flow<DocumentEntity?> {
        return documentDao.getDocumentById(id)
    }

    override suspend fun saveScannedDocument(
        jpegUri: Uri?,
        pdfUri: Uri?,
        title: String,
        context: Context
    ): String = withContext(ioDispatcher) {
        val newId = UUID.randomUUID().toString()
        val timeStampStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val finalTitle = title.trim().ifEmpty { "Doc_$timeStampStr" }

        val savedJpegUri = jpegUri?.let { copyToInternalStorage(context, it, "doc_$newId.jpg") }
        val savedPdfUri = if (jpegUri != null) {
            compilePagesToPdf(context, listOf(jpegUri), "doc_$newId.pdf")
        } else {
            pdfUri?.let { copyToInternalStorage(context, it, "doc_$newId.pdf") }
        }

        var rawOcrText: String? = null
        var category = DocumentCategory.OTHER
        var aiSummary: String? = null

        if (savedJpegUri != null) {
            try {
                val inputImage = InputImage.fromFilePath(context, savedJpegUri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val visionText = recognizer.process(inputImage).awaitTask()
                rawOcrText = visionText.text

                if (!rawOcrText.isNullOrEmpty()) {
                    category = inferCategoryFromText(rawOcrText)
                    aiSummary = generateFallbackSummary(rawOcrText, category)
                }
            } catch (e: Exception) {
                Log.e("DocuMindRepository", "Automatic OCR extraction failed: ${e.message}", e)
            }
        }

        val entity = DocumentEntity(
            id = newId,
            title = finalTitle,
            pdfUri = savedPdfUri?.toString(),
            jpegUri = savedJpegUri?.toString(),
            rawOcrText = rawOcrText,
            aiSummary = aiSummary,
            categoryTag = category,
            timestamp = System.currentTimeMillis()
        )
        documentDao.insert(entity)

        if (!rawOcrText.isNullOrEmpty()) {
            try {
                analyzeDocumentWithGemini(newId)
            } catch (e: Exception) {
                Log.w("DocuMindRepository", "Background Gemini analysis failed, retaining local category $category")
            }
        }

        newId
    }

    override suspend fun saveMultiPageDocument(
        pageUris: List<Uri>,
        pdfUri: Uri?,
        title: String,
        category: DocumentCategory,
        tags: List<String>,
        context: Context
    ): String = withContext(ioDispatcher) {
        val newId = UUID.randomUUID().toString()
        val timeStampStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val finalTitle = title.trim().ifEmpty { "Doc_$timeStampStr" }

        val firstPageUri = pageUris.firstOrNull()
        val savedJpegUri = firstPageUri?.let { copyToInternalStorage(context, it, "doc_$newId.jpg") }

        // Compile multi-page PDF using downsampling and optimized compression
        val savedPdfUri = if (pageUris.isNotEmpty()) {
            compilePagesToPdf(context, pageUris, "doc_$newId.pdf")
        } else if (pdfUri != null) {
            copyToInternalStorage(context, pdfUri, "doc_$newId.pdf")
        } else {
            null
        }

        var rawOcrText: String? = null
        var inferredCategory = category
        var aiSummary: String? = null

        if (savedJpegUri != null) {
            try {
                val inputImage = InputImage.fromFilePath(context, savedJpegUri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val visionText = recognizer.process(inputImage).awaitTask()
                rawOcrText = visionText.text

                if (!rawOcrText.isNullOrEmpty()) {
                    if (category == DocumentCategory.OTHER) {
                        inferredCategory = inferCategoryFromText(rawOcrText)
                    }
                    aiSummary = generateFallbackSummary(rawOcrText, inferredCategory)
                }
            } catch (e: Exception) {
                Log.e("DocuMindRepository", "Automatic OCR extraction failed: ${e.message}", e)
            }
        }

        val entity = DocumentEntity(
            id = newId,
            title = finalTitle,
            pdfUri = savedPdfUri?.toString(),
            jpegUri = savedJpegUri?.toString(),
            rawOcrText = rawOcrText,
            aiSummary = aiSummary,
            categoryTag = inferredCategory,
            timestamp = System.currentTimeMillis()
        )
        documentDao.insert(entity)

        if (!rawOcrText.isNullOrEmpty()) {
            try {
                analyzeDocumentWithGemini(newId)
            } catch (e: Exception) {
                Log.w("DocuMindRepository", "Background Gemini analysis failed, retaining local category $inferredCategory")
            }
        }

        newId
    }

    /**
     * Compiles pages to PDF using smart `inSampleSize` downsampling and optimized JPEG encoding.
     * Keeps text and image details razor-sharp while reducing file size down to ~200KB per page.
     */
    private fun compilePagesToPdf(context: Context, pageUris: List<Uri>, fileName: String): Uri {
        return try {
            val scansDir = File(context.filesDir, "scans").apply { if (!exists()) mkdirs() }
            val destFile = File(scansDir, fileName)

            val pdfDocument = PdfDocument()
            pageUris.forEachIndexed { index, pageUri ->
                val bitmap = decodeSampledBitmap(context, pageUri, maxDimension = 1200) ?: return@forEachIndexed

                // Compress bitmap with 75% JPEG quality for optimal text legibility and small file size
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 75, stream)
                val jpegBytes = stream.toByteArray()
                bitmap.recycle()

                val compressedBitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size) ?: return@forEachIndexed

                val pageInfo = PdfDocument.PageInfo.Builder(
                    compressedBitmap.width,
                    compressedBitmap.height,
                    index + 1
                ).create()
                val pdfPage = pdfDocument.startPage(pageInfo)
                val destRect = android.graphics.Rect(0, 0, compressedBitmap.width, compressedBitmap.height)
                pdfPage.canvas.drawBitmap(compressedBitmap, null, destRect, null)
                pdfDocument.finishPage(pdfPage)
                compressedBitmap.recycle()
            }

            FileOutputStream(destFile).use { output ->
                pdfDocument.writeTo(output)
            }
            pdfDocument.close()

            Uri.fromFile(destFile)
        } catch (e: Exception) {
            Log.e("DocuMindRepository", "Failed to compile pages to PDF", e)
            Uri.EMPTY
        }
    }

    /**
     * Decodes bitmap with smart `inSampleSize` downsampling and caps maximum page dimension.
     */
    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int = 1200): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            }

            if (options.outWidth <= 0 || options.outHeight <= 0) return null

            options.inSampleSize = calculateInSampleSize(options, maxDimension, maxDimension)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.RGB_565

            val sampledBitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            } ?: return null

            val maxDim = maxOf(sampledBitmap.width, sampledBitmap.height)
            if (maxDim > maxDimension) {
                val scale = maxDimension.toFloat() / maxDim
                val scaledW = (sampledBitmap.width * scale).toInt().coerceAtLeast(1)
                val scaledH = (sampledBitmap.height * scale).toInt().coerceAtLeast(1)
                val scaledBitmap = Bitmap.createScaledBitmap(sampledBitmap, scaledW, scaledH, true)
                if (scaledBitmap != sampledBitmap) {
                    sampledBitmap.recycle()
                }
                scaledBitmap
            } else {
                sampledBitmap
            }
        } catch (e: Exception) {
            Log.e("DocuMindRepository", "Failed to decode sampled bitmap from $uri", e)
            null
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2

            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    override suspend fun updateDocumentTitle(documentId: String, newTitle: String) = withContext(ioDispatcher) {
        val document = documentDao.getDocumentById(documentId).firstOrNull() ?: return@withContext
        val updated = document.copy(title = newTitle.trim().ifEmpty { document.title })
        documentDao.update(updated)
    }

    override suspend fun updateDocumentCategory(
        documentId: String,
        newCategory: DocumentCategory
    ) = withContext(ioDispatcher) {
        val document = documentDao.getDocumentById(documentId).firstOrNull() ?: return@withContext
        val updated = document.copy(categoryTag = newCategory)
        documentDao.update(updated)
    }

    private fun copyToInternalStorage(context: Context, sourceUri: Uri, fileName: String): Uri {
        return try {
            val scansDir = File(context.filesDir, "scans").apply { if (!exists()) mkdirs() }
            val destFile = File(scansDir, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile)
        } catch (e: Exception) {
            Log.e("DocuMindRepository", "Failed to copy $sourceUri to internal storage", e)
            sourceUri
        }
    }

    override suspend fun extractTextFromImage(documentId: String, context: Context): Result<String> = withContext(ioDispatcher) {
        runCatching {
            val document = documentDao.getDocumentById(documentId).firstOrNull()
                ?: throw IllegalStateException("Document not found with ID: $documentId")
            val jpegUriString = document.jpegUri
                ?: throw IllegalStateException("No JPEG image Uri available for OCR")
            val uri = Uri.parse(jpegUriString)

            val inputImage = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val visionText = recognizer.process(inputImage).awaitTask()

            val rawText = visionText.text
            val category = inferCategoryFromText(rawText)
            val updatedDocument = document.copy(
                rawOcrText = rawText,
                categoryTag = category
            )
            documentDao.update(updatedDocument)
            rawText
        }
    }

    override suspend fun analyzeDocumentWithGemini(documentId: String): Result<Pair<String, String>> = withContext(ioDispatcher) {
        runCatching {
            val document = documentDao.getDocumentById(documentId).firstOrNull()
                ?: throw IllegalStateException("Document not found with ID: $documentId")
            val rawOcrText = document.rawOcrText
                ?: throw IllegalStateException("OCR text is empty. Run OCR first.")

            val summary: String
            val category: DocumentCategory

            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel("gemini-2.5-flash")

                val prompt = "Analyze the following raw OCR text. Provide a 2-sentence summary and categorize it into exactly one of these labels: [INVOICE, RECEIPT, NOTE, FORM, OTHER]. Return ONLY a valid JSON object with keys 'summary' and 'categoryTag'. OCR Text: $rawOcrText"

                val response = model.generateContent(prompt)
                val responseText = response.text ?: throw IllegalStateException("Empty response from Gemini")

                val jsonString = responseText.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                val json = JSONObject(jsonString)
                summary = json.optString("summary", "No summary generated.")
                val categoryString = json.optString("categoryTag", "OTHER")

                category = try {
                    DocumentCategory.valueOf(categoryString.uppercase())
                } catch (e: Exception) {
                    inferCategoryFromText(rawOcrText)
                }
            } catch (e: Exception) {
                Log.w("DocuMindRepository", "Gemini API call failed: ${e.message}. Using local analysis fallback.", e)
                val fallbackCategory = inferCategoryFromText(rawOcrText)
                val fallbackSummary = generateFallbackSummary(rawOcrText, fallbackCategory)

                val updatedDocument = document.copy(
                    aiSummary = "$fallbackSummary\n\n(Local fallback analysis: To enable live Gemini AI, add a valid google-services.json to your project.)",
                    categoryTag = fallbackCategory
                )
                documentDao.update(updatedDocument)
                return@runCatching Pair(updatedDocument.aiSummary!!, fallbackCategory.name)
            }

            val updatedDocument = document.copy(
                aiSummary = summary,
                categoryTag = category
            )
            documentDao.update(updatedDocument)

            Pair(summary, category.name)
        }
    }

    private fun inferCategoryFromText(text: String): DocumentCategory {
        val lower = text.lowercase()
        return when {
            lower.contains("invoice") || lower.contains("inv") || lower.contains("bill to") || lower.contains("amount due") || lower.contains("balance due") || lower.contains("subtotal") || lower.contains("vendor") -> DocumentCategory.INVOICE
            lower.contains("receipt") || lower.contains("total") || lower.contains("tax") || lower.contains("payment") || lower.contains("cash") || lower.contains("card") || lower.contains("visa") || lower.contains("mastercard") || lower.contains("thank you") || lower.contains("change") || lower.contains("subtotal") || lower.contains("qty") || lower.contains("item") || lower.contains("usd") || lower.contains("$") -> DocumentCategory.RECEIPT
            lower.contains("form") || lower.contains("application") || lower.contains("signature") || lower.contains("date of birth") || lower.contains("ssn") || lower.contains("schedule") || lower.contains("tax form") || lower.contains("w-2") || lower.contains("1040") || lower.contains("department") -> DocumentCategory.FORM
            lower.contains("note") || lower.contains("memo") || lower.contains("summary") || lower.contains("dear") || lower.contains("todo") || lower.contains("meeting") || lower.contains("agenda") || lower.contains("contract") -> DocumentCategory.NOTE
            else -> DocumentCategory.OTHER
        }
    }

    private fun generateFallbackSummary(text: String, category: DocumentCategory): String {
        val cleanText = text.replace("\\s+".toRegex(), " ").trim()
        val snippet = if (cleanText.length > 120) cleanText.take(120) + "..." else cleanText
        return if (snippet.isNotBlank()) {
            "Analyzed document as $category based on extracted OCR text. Key content: '$snippet'."
        } else {
            "Document categorized as $category. No substantial text extracted during OCR scan."
        }
    }

    override suspend fun deleteDocument(document: DocumentEntity) = withContext(ioDispatcher) {
        documentDao.delete(document)
    }

    override suspend fun compressPdf(
        documentId: String,
        qualityMode: QualityMode,
        compressionTarget: CompressionTarget
    ): Result<Pair<Long, Long>> = withContext(ioDispatcher) {
        runCatching {
            val document = documentDao.getDocumentById(documentId).firstOrNull()
                ?: throw IllegalStateException("Document not found with ID: $documentId")
            val pdfUriString = document.pdfUri
                ?: throw IllegalStateException("No PDF available to compress")

            val uri = Uri.parse(pdfUriString)
            val file = if (uri.scheme == "file") {
                File(uri.path ?: throw IllegalStateException("Invalid PDF path"))
            } else {
                throw IllegalStateException("PDF URI is not a local file")
            }

            if (!file.exists()) {
                throw IllegalStateException("PDF file does not exist on disk")
            }

            val oldSize = file.length()

            val (jpegQuality, maxDimension) = when (qualityMode) {
                QualityMode.MAINTAIN_QUALITY -> 75 to 1200
                QualityMode.WITHOUT_MAINTAINING_QUALITY -> 50 to 900
            }

            val scaleFactor = when (compressionTarget) {
                is CompressionTarget.ByPercentage -> {
                    when (compressionTarget.reductionPercent) {
                        25 -> 0.85f
                        50 -> 0.70f
                        75 -> 0.50f
                        else -> 0.70f
                    }
                }
                is CompressionTarget.ByTargetSize -> {
                    val target = compressionTarget.targetSizeBytes
                    if (oldSize <= target) {
                        1.0f
                    } else {
                        Math.sqrt(target.toDouble() / oldSize.toDouble()).coerceIn(0.3, 0.95).toFloat()
                    }
                }
            }

            val parcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val pdfRenderer = PdfRenderer(parcelFileDescriptor)
            val pdfDocument = PdfDocument()

            for (i in 0 until pdfRenderer.pageCount) {
                val page = pdfRenderer.openPage(i)
                val originalWidth = page.width
                val originalHeight = page.height

                val targetMax = (maxDimension * scaleFactor).toInt().coerceAtLeast(600)
                val currentMax = maxOf(originalWidth, originalHeight)
                val scale = if (currentMax > targetMax) targetMax.toFloat() / currentMax else 1.0f

                val scaledWidth = (originalWidth * scale).toInt().coerceAtLeast(100)
                val scaledHeight = (originalHeight * scale).toInt().coerceAtLeast(100)

                val bitmap = Bitmap.createBitmap(scaledWidth, scaledHeight, Bitmap.Config.RGB_565)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                page.close()

                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, stream)
                val jpegBytes = stream.toByteArray()
                bitmap.recycle()

                val compressedBitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                val pageInfo = PdfDocument.PageInfo.Builder(scaledWidth, scaledHeight, i + 1).create()
                val pdfPage = pdfDocument.startPage(pageInfo)

                val destRect = android.graphics.Rect(0, 0, scaledWidth, scaledHeight)
                pdfPage.canvas.drawBitmap(compressedBitmap, null, destRect, null)

                pdfDocument.finishPage(pdfPage)
                compressedBitmap.recycle()
            }

            val compressedFile = File(file.parent, "doc_${document.id}_compressed.pdf")
            FileOutputStream(compressedFile).use { output ->
                pdfDocument.writeTo(output)
            }
            pdfDocument.close()
            pdfRenderer.close()
            parcelFileDescriptor.close()

            val newSize = compressedFile.length()
            if (compressedFile.exists() && newSize > 0) {
                compressedFile.copyTo(file, overwrite = true)
                compressedFile.delete()
            }

            val finalNewSize = file.length()
            Pair(oldSize, finalNewSize)
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result -> continuation.resume(result) }
        addOnFailureListener { exception -> continuation.resumeWithException(exception) }
        addOnCanceledListener { continuation.cancel() }
    }
}
