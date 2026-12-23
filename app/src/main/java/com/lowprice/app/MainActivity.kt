package com.lowprice.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lowprice.app.domain.ShareInbox
import com.lowprice.app.ui.AppViewModelFactory
import com.lowprice.app.ui.LowPriceNavHost
import com.lowprice.app.ui.theme.LowPriceTheme
import com.lowprice.app.ui.theme.ThemeViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var openCart by mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        val locale = Locale.SIMPLIFIED_CHINESE
        Locale.setDefault(locale)
        val configuration = Configuration(newBase.resources.configuration)
        configuration.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleLaunch(intent)
        val container = (application as LowPriceApplication).container
        setContent {
            val themeViewModel: ThemeViewModel = viewModel(
                factory = AppViewModelFactory(container)
            )
            val settings by themeViewModel.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            LowPriceTheme(darkTheme = settings.themeMode.isDark(systemDark)) {
                LowPriceNavHost(
                    openCart = openCart,
                    onCartOpened = { openCart = false },
                    onExit = { finishAndRemoveTask() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunch(intent)
    }

    private fun handleLaunch(intent: Intent?) {
        if (intent?.action == CartWidget.OPEN_CART) {
            openCart = true
            intent.action = null
            return
        }
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isBlank()) return
        ShareInbox.publish(text, intent.getStringExtra(Intent.EXTRA_TITLE))
        intent.action = null
    }
}
