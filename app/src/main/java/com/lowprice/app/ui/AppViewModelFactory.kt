package com.lowprice.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.lowprice.app.AppContainer
import com.lowprice.app.LowPriceApplication
import com.lowprice.app.ui.add.AddViewModel
import com.lowprice.app.ui.calculator.CalculatorViewModel
import com.lowprice.app.ui.detail.DetailViewModel
import com.lowprice.app.ui.home.HomeViewModel
import com.lowprice.app.ui.cart.CartViewModel
import com.lowprice.app.ui.settings.SettingsViewModel
import com.lowprice.app.ui.theme.ThemeViewModel

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
        extras: CreationExtras
    ): T {
        val savedStateHandle = extras.createSavedStateHandle()
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(container.repository) as T

            modelClass.isAssignableFrom(CartViewModel::class.java) ->
                CartViewModel(container.database.cartDao()) as T

            modelClass.isAssignableFrom(CalculatorViewModel::class.java) ->
                CalculatorViewModel(container.repository) as T

            modelClass.isAssignableFrom(AddViewModel::class.java) ->
                AddViewModel(container.repository, container.imageStore) as T

            modelClass.isAssignableFrom(DetailViewModel::class.java) ->
                DetailViewModel(container.repository, container.imageStore, savedStateHandle) as T

            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(container.repository, container.priceMonitor) as T

            modelClass.isAssignableFrom(ThemeViewModel::class.java) ->
                ThemeViewModel(container.repository) as T

            else -> error("Unknown ViewModel: ${modelClass.name}")
        }
    }
}

@Composable
fun appContainer(): AppContainer =
    (LocalContext.current.applicationContext as LowPriceApplication).container

@Composable
fun rememberAppViewModelFactory(): AppViewModelFactory {
    val container = appContainer()
    return remember(container) { AppViewModelFactory(container) }
}
