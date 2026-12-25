package com.avero.atomicreminder

import android.app.Application
import com.avero.atomicreminder.data.local.AtomicDatabase
import com.avero.atomicreminder.data.prefs.UserPreferences
import com.avero.atomicreminder.data.repository.AtomicRepository
import com.avero.atomicreminder.notify.NotificationHelper
import com.avero.atomicreminder.notify.ReminderScheduler
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AtomicReminderApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        try {
            MobileAds.initialize(this) {}
        } catch (_: Exception) {
            // Ads are optional; never crash the app if Play Services is missing.
        }
        scope.launch {
            runCatching { container.scheduler.rescheduleAll() }
        }
    }
}

class AppContainer(app: Application) {
    val database = AtomicDatabase.create(app)
    val repository = AtomicRepository(database)
    val preferences = UserPreferences(app)
    val scheduler = ReminderScheduler(app)
}
