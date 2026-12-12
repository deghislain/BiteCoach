package com.bitecoach.app.di

import com.bitecoach.data.repository.ChatRepositoryImpl
import com.bitecoach.data.repository.GroceryRepositoryImpl
import com.bitecoach.data.repository.GroqRepositoryImpl
import com.bitecoach.data.repository.PriceRepositoryImpl
import com.bitecoach.data.repository.ProductRepositoryImpl
import com.bitecoach.data.repository.StoreUrlRepositoryImpl
import com.bitecoach.data.repository.UserRepositoryImpl
import com.bitecoach.domain.repository.ChatRepository
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.repository.GroqRepository
import com.bitecoach.domain.repository.PriceRepository
import com.bitecoach.domain.repository.ProductRepository
import com.bitecoach.domain.repository.StoreUrlRepository
import com.bitecoach.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// AuthRepository binding lives in a build-variant-specific module:
//   src/release/…/AuthModule.kt  →  AuthRepositoryImpl  (Firebase)
//   src/debug/…/AuthModule.kt    →  FakeAuthRepository  (offline)
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds @Singleton
    abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository

    @Binds @Singleton
    abstract fun bindGroceryRepository(impl: GroceryRepositoryImpl): GroceryRepository

    @Binds @Singleton
    abstract fun bindPriceRepository(impl: PriceRepositoryImpl): PriceRepository

    @Binds @Singleton
    abstract fun bindGroqRepository(impl: GroqRepositoryImpl): GroqRepository

    @Binds @Singleton
    abstract fun bindStoreUrlRepository(impl: StoreUrlRepositoryImpl): StoreUrlRepository

    @Binds @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository
}
