package com.kaushalvasava.apps.documind.di

import com.kaushalvasava.apps.documind.data.repository.DocuMindRepositoryImpl
import com.kaushalvasava.apps.documind.domain.repository.DocuMindRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindDocuMindRepository(
        impl: DocuMindRepositoryImpl
    ): DocuMindRepository
}
