package com.cloudgaminghub.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.cloudgaminghub.app.core.data.accounts.CookieAccountMonitor
import com.cloudgaminghub.app.core.data.artwork.ArtworkPipeline
import com.cloudgaminghub.app.core.data.catalog.CatalogSyncRepository
import com.cloudgaminghub.app.core.data.catalog.CatalogSyncWorker
import com.cloudgaminghub.app.core.data.db.AppDatabase
import com.cloudgaminghub.app.core.data.nativegames.NativeGamesScanner
import com.cloudgaminghub.app.core.data.network.NetworkTelemetryManager
import com.cloudgaminghub.app.core.data.prefs.UserPreferencesRepository
import com.cloudgaminghub.app.core.data.updater.AppUpdateManager
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import com.cloudgaminghub.app.feature.controller.HapticsEngine
import com.cloudgaminghub.app.feature.streaming.StreamingForegroundService
import okio.Path.Companion.toOkioPath

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getInstance(context)
    val gameDao = database.gameDao()
    val profileDao = database.controllerProfileDao()
    val prefsRepo = UserPreferencesRepository(context)
    val networkTelemetryManager = NetworkTelemetryManager(context)
    val cookieAccountMonitor = CookieAccountMonitor(context)
    val nativeGamesScanner = NativeGamesScanner(context)
    val artworkPipeline = ArtworkPipeline()
    val catalogSyncRepository = CatalogSyncRepository(
        context = context,
        gameDao = gameDao,
        prefsRepo = prefsRepo,
        nativeScanner = nativeGamesScanner,
        artworkPipeline = artworkPipeline,
    )
    val appUpdateManager = AppUpdateManager(context)
    val hapticsEngine = HapticsEngine(context)
}

class CloudGamingHubApp : Application(), SingletonImageLoader.Factory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()

        // Hook global micro-haptics & simulated trigger impulses into the gamepad bus
        GamepadInputBus.onMicroHaptic = { container.hapticsEngine.playMicroTick() }
        GamepadInputBus.onTriggerValuesChanged = { lt, rt ->
            container.hapticsEngine.onAnalogTriggers(lt, rt)
        }

        CatalogSyncWorker.schedule(this)
    }

    override fun newImageLoader(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory())
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("coil_artwork").toOkioPath())
                    .maxSizeBytes(256L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()

    private fun createNotificationChannels() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val streamChannel = NotificationChannel(
            StreamingForegroundService.CHANNEL_ID,
            getString(R.string.notification_channel_stream),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_stream_desc)
            setShowBadge(false)
        }
        val updateChannel = NotificationChannel(
            "cgh_updates_channel",
            getString(R.string.notification_channel_updates),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = getString(R.string.notification_channel_updates_desc)
        }
        nm.createNotificationChannel(streamChannel)
        nm.createNotificationChannel(updateChannel)
    }
}
