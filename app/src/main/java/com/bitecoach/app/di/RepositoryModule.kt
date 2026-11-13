package com.bitecoach.app.di

import com.bitecoach.data.repository.AuthRepositoryImpl
import com.bitecoach.data.repository.GroceryRepositoryImpl
import com.bitecoach.data.repository.PriceRepositoryImpl
import com.bitecoach.data.repository.ProductRepositoryImpl
import com.bitecoach.data.repository.UserRepositoryImpl
import com.bitecoach.domain.repository.AuthRepository
import com.bitecoach.domain.repository.GroceryRepository
import com.bitecoach.domain.repository.PriceRepository
import com.bitecoach.domain.repository.ProductRepository
import com.bitecoach.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds @Singleton
    abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository

    @Binds @Singleton
    abstract fun bindGroceryRepository(impl: GroceryRepositoryImpl): GroceryRepository

    @Binds @Singleton
    abstract fun bindPriceRepository(impl: PriceRepositoryImpl): PriceRepository
}
