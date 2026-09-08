package com.kaushalvasava.apps.documind.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.kaushalvasava.apps.documind.data.local.converter.DocumentCategoryConverter
import com.kaushalvasava.apps.documind.data.local.dao.DocumentDao
import com.kaushalvasava.apps.documind.data.local.entity.DocumentEntity

@Database(entities = [DocumentEntity::class], version = 1, exportSchema = false)
@TypeConverters(DocumentCategoryConverter::class)
abstract class DocuMindDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
}
