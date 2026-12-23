package com.lowprice.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Keeps the launcher visible while the clicked widget plays its own animation. */
class CartLaunchActivity : ComponentActivity() {
    private var launch: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(View(this))
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID)
        launch = lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                CartWidget.play(application as LowPriceApplication, id)
            }
            if (!isFinishing) {
                startActivity(Intent(this@CartLaunchActivity, MainActivity::class.java)
                    .setAction(CartWidget.OPEN_CART)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
                finish()
            }
        }
    }

    override fun onPause() {
        launch?.cancel()
        super.onPause()
        if (!isFinishing) finish()
    }
}
