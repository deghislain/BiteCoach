package com.bitecoach.app.di

import com.bitecoach.data.repository.FakeAuthRepository
import com.bitecoach.domain.repository.AuthRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Debug builds use the in-memory fake — no Firebase calls are made. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {

    @Binds @Singleton
    abstract fun bindAuthRepository(impl: FakeAuthRepository): AuthRepository
}
