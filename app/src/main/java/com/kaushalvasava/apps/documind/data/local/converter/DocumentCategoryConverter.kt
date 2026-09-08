package com.kaushalvasava.apps.documind.data.local.converter

import androidx.room.TypeConverter
import com.kaushalvasava.apps.documind.data.local.entity.DocumentCategory

class DocumentCategoryConverter {
    @TypeConverter
    fun fromCategory(category: DocumentCategory): String {
        return category.name
    }

    @TypeConverter
    fun toCategory(value: String): DocumentCategory {
        return try {
            DocumentCategory.valueOf(value)
        } catch (e: Exception) {
            DocumentCategory.OTHER
        }
    }
}
