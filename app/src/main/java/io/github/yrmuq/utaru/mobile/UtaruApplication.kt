package io.github.yrmuq.utaru.mobile

import android.app.Application
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import io.github.yrmuq.utaru.mobile.data.NotificationHelper
import io.github.yrmuq.utaru.mobile.data.ServerStore
import io.github.yrmuq.utaru.mobile.data.UtaruDatabase
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class UtaruApplication : Application(), SingletonImageLoader.Factory {
    lateinit var repository: UtaruRepository
        private set

    override fun onCreate() {
        super.onCreate()
        runCatching {
            EmojiCompat.init(
                BundledEmojiCompatConfig(this).setUseAfterUpdatableSystemFonts(true),
            )
        }
        NotificationHelper.ensureChannels(this)
        val store = ServerStore(this)
        NotificationHelper.ensureFirebaseInitializedFromCache(this, store)
        val db = UtaruDatabase.get(this)
        repository = UtaruRepository(this, store, db)
        repository.bootstrap()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val imageClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                val req = chain.request()
                val base = if (::repository.isInitialized) repository.currentBaseUrl() else null
                val token = if (::repository.isInitialized) repository.currentToken() else null
                val url = req.url.toString()
                val next = if (!base.isNullOrBlank() && !token.isNullOrBlank() && (url == base || url.startsWith("$base/"))) {
                    req.newBuilder().header("Authorization", "Bearer $token").build()
                } else {
                    req
                }
                chain.proceed(next)
            }
            .build()
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { imageClient }))
            }
            .build()
    }
}
