package com.example.appsaba.di

import com.example.appsaba.data.remote.apiservice.BffMaintenanceApiService
import com.example.appsaba.data.remote.client.BffRetrofitClient
import com.example.appsaba.data.remote.datasource.MaintenanceRemoteDataSource
import com.example.appsaba.data.remote.datasource.MaintenanceRemoteDataSourceImpl
import com.example.appsaba.data.repository.ScheduledMaintenanceRepositoryImpl
import com.example.appsaba.domain.repository.ScheduledMaintenanceRepository
import dagger.Module
import dagger.Provides
import dagger.Binds
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ScheduledMaintenanceModule {
    @Binds
    abstract fun bindMaintenanceSource(impl: MaintenanceRemoteDataSourceImpl): MaintenanceRemoteDataSource
    @Binds
    abstract fun bindMaintenanceRepository(impl: ScheduledMaintenanceRepositoryImpl): ScheduledMaintenanceRepository

    companion object {
        @Provides
        @Singleton
        fun provideMaintenanceApi(): BffMaintenanceApiService = BffRetrofitClient.maintenanceApi
    }
}
