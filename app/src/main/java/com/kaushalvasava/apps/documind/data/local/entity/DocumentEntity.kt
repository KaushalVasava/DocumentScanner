package com.kaushalvasava.apps.documind.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Scanned Document",
    val pdfUri: String? = null,
    val jpegUri: String? = null,
    val rawOcrText: String? = null,
    val aiSummary: String? = null,
    val categoryTag: DocumentCategory = DocumentCategory.OTHER,
    val timestamp: Long = System.currentTimeMillis()
)
