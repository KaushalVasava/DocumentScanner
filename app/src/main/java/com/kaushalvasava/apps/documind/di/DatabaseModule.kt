package com.kaushalvasava.apps.documind.di

import android.content.Context
import androidx.room.Room
import com.kaushalvasava.apps.documind.data.local.dao.DocumentDao
import com.kaushalvasava.apps.documind.data.local.database.DocuMindDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDocuMindDatabase(
        @ApplicationContext context: Context
    ): DocuMindDatabase {
        return Room.databaseBuilder(
            context,
            DocuMindDatabase::class.java,
            "documind_db"
        ).build()
    }

    @Provides
    fun provideDocumentDao(database: DocuMindDatabase): DocumentDao {
        return database.documentDao()
    }
}
