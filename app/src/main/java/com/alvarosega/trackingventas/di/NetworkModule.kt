package com.alvarosega.trackingventas.di

import com.alvarosega.trackingventas.BuildConfig
import com.alvarosega.trackingventas.data.remote.AuthApiService
import com.alvarosega.trackingventas.data.remote.AuthInterceptor
import com.alvarosega.trackingventas.data.remote.TimeSyncInterceptor
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.sanitization.data.remote.SanitizationApiService
import com.alvarosega.trackingventas.sugerido.data.remote.SugeridoApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        timeSyncInterceptor: TimeSyncInterceptor
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(authInterceptor)
            .addInterceptor(timeSyncInterceptor) // <-- Calibra la hora en cada petición HTTP
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://alvarosega.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideVisitaApiService(retrofit: Retrofit): VisitaApiService {
        return retrofit.create(VisitaApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideAuthApiService(retrofit: Retrofit): AuthApiService {
        return retrofit.create(AuthApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideSanitizationApiService(retrofit: Retrofit): SanitizationApiService {
        return retrofit.create(SanitizationApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideSugeridoApiService(retrofit: Retrofit): SugeridoApiService {
        return retrofit.create(SugeridoApiService::class.java)
    }
}