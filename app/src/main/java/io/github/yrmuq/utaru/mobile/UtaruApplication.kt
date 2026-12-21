package io.github.yrmuq.utaru.mobile

import android.app.Application
import io.github.yrmuq.utaru.mobile.data.NotificationHelper
import io.github.yrmuq.utaru.mobile.data.ServerStore
import io.github.yrmuq.utaru.mobile.data.UtaruDatabase
import io.github.yrmuq.utaru.mobile.data.UtaruRepository

class UtaruApplication : Application() {
    lateinit var repository: UtaruRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        val store = ServerStore(this)
        val db = UtaruDatabase.get(this)
        repository = UtaruRepository(this, store, db)
        repository.bootstrap()
    }
}
