package com.alvarosega.trackingventas.di

import android.content.Context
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
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    const val HTTP_CACHE_DIR_NAME = "http_cache"
    const val HTTP_CACHE_SIZE_BYTES = 10L * 1024 * 1024 // 10 MB

    @Provides
    @Singleton
    fun provideHttpCache(@ApplicationContext context: Context): Cache {
        return Cache(File(context.cacheDir, HTTP_CACHE_DIR_NAME), HTTP_CACHE_SIZE_BYTES)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        httpCache: Cache,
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
        // OkHttp gestiona automáticamente Accept-Encoding: gzip e If-None-Match / 304 Not Modified
        // cuando tiene un Cache configurado y ningún interceptor añade Cache-Control: no-cache/no-store.
        return OkHttpClient.Builder()
            .cache(httpCache)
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
