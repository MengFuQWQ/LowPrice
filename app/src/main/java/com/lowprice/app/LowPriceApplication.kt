package com.lowprice.app

import android.app.Application
import com.lowprice.app.data.AppDatabase
import com.lowprice.app.data.ProductRepository
import com.lowprice.app.data.SettingsStore
import com.lowprice.app.images.ImageStore
import com.lowprice.app.monitor.ManualOnlyPriceMonitor
import com.lowprice.app.monitor.PriceMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.build(application) }
    val settings: SettingsStore by lazy { SettingsStore(application) }
    val repository: ProductRepository by lazy { ProductRepository(database, settings) }
    val imageStore: ImageStore by lazy { ImageStore(application) }
    val priceMonitor: PriceMonitor by lazy { ManualOnlyPriceMonitor() }
}

class LowPriceApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ioScope.launch { container.imageStore.ensureThumbnails() }
        ioScope.launch {
            container.database.cartDao().observeCount().distinctUntilChanged().collect {
                CartWidget.refresh(this@LowPriceApplication)
            }
        }
    }
}
