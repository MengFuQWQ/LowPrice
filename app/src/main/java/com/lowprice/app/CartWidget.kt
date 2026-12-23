package com.lowprice.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class CartWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext as LowPriceApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refresh(app)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val OPEN_CART = "com.lowprice.app.OPEN_CART"
        private val updates = Mutex()
        private const val FRAME_COUNT = 30

        private fun idle(app: LowPriceApplication, id: Int, count: Int): RemoteViews {
            val intent = Intent(app, CartLaunchActivity::class.java)
                .setAction(OPEN_CART)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            val open = PendingIntent.getActivity(app, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            return RemoteViews(app.packageName, R.layout.cart_widget).apply {
                setImageViewBitmap(R.id.cart_shortcut, CartArtwork(count).snapshot())
                setContentDescription(R.id.cart_shortcut, app.getString(R.string.cart_count, count))
                setOnClickPendingIntent(R.id.cart_shortcut, open)
            }
        }

        suspend fun refresh(app: LowPriceApplication) = updates.withLock {
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, CartWidget::class.java))
            if (ids.isEmpty()) return@withLock
            val count = app.container.database.cartDao().observeCount().first()
            ids.forEach { id -> manager.updateAppWidget(id, idle(app, id, count)) }
        }

        // The launcher measures every frame in precisely the same ImageView as the idle state.
        // Send a single full update, rather than a stream of binder calls per frame.
        suspend fun play(app: LowPriceApplication, id: Int) = updates.withLock {
            val manager = AppWidgetManager.getInstance(app)
            if (id !in manager.getAppWidgetIds(ComponentName(app, CartWidget::class.java))) return@withLock
            val count = app.container.database.cartDao().observeCount().first()
            val artwork = CartArtwork(count)
            val metrics = app.resources.displayMetrics
            val scale = frameScale(metrics.widthPixels, metrics.heightPixels)
            val motion = RemoteViews(app.packageName, R.layout.cart_motion)
            motion.setContentDescription(R.id.cart_motion, app.getString(R.string.cart_count, count))
            motion.removeAllViews(R.id.cart_motion)
            repeat(FRAME_COUNT) { index ->
                val frame = RemoteViews(app.packageName, R.layout.cart_widget)
                frame.setImageViewBitmap(R.id.cart_shortcut,
                    artwork.snapshot(index.toFloat() / (FRAME_COUNT - 1), scale))
                motion.addView(R.id.cart_motion, frame)
            }
            try {
                manager.updateAppWidget(id, motion)
                delay(CART_LAUNCH_MS)
            } catch (e: IllegalArgumentException) {
                Log.w("CartWidget", "Launcher rejected animation, using static widget", e)
            } finally {
                withContext(NonCancellable) {
                    manager.updateAppWidget(id, idle(app, id, count))
                }
            }
        }

        internal fun frameScale(width: Int, height: Int): Int {
            val bytes = CartArtwork.W.toLong() * CartArtwork.H.toLong() * 4 * FRAME_COUNT
            return if (4 * bytes <= width.toLong() * height * 5) 2 else 1
        }
    }
}
