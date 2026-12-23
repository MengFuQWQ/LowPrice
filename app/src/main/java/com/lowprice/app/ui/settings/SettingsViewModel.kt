package com.lowprice.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lowprice.app.data.ProductRepository
import com.lowprice.app.domain.AppSettings
import com.lowprice.app.domain.LibraryStats
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.SortOption
import com.lowprice.app.domain.ThemeMode
import com.lowprice.app.monitor.PriceMonitor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: ProductRepository,
    priceMonitor: PriceMonitor
) : ViewModel() {

    val monitorName: String = priceMonitor.displayName

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val stats: StateFlow<LibraryStats> = repository.observeLibraryStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryStats(0, 0))

    fun setDefaultPlatform(platform: Platform) {
        viewModelScope.launch { repository.setDefaultPlatform(platform) }
    }

    fun setDefaultSort(sort: SortOption) {
        viewModelScope.launch { repository.setDefaultSort(sort) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }
}
