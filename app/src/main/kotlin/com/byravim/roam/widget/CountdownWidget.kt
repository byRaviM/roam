package com.byravim.roam.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.widget.RemoteViews
import com.byravim.roam.MainActivity
import com.byravim.roam.R
import com.byravim.roam.RoamApp
import com.byravim.roam.data.badge
import com.byravim.roam.data.nextPlan
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Days until the next planned trip. */
class CountdownWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, ACTION_REFRESH -> draw(context)
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = draw(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = draw(context)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context))
    }

    private fun draw(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidget::class.java))
        if (ids.isEmpty()) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val content = content(context)
                for (id in ids) manager.updateAppWidget(id, views(context, content, manager.getAppWidgetOptions(id)))
                // Shortly after midnight the number changes. Inexact, so it needs no permission.
                val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault())
                context.getSystemService(AlarmManager::class.java)
                    .set(AlarmManager.RTC, midnight.toInstant().toEpochMilli() + 5_000, refreshIntent(context))
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun content(context: Context): WidgetContent {
        val store = (context.applicationContext as RoamApp).store
        val today = LocalDate.now()
        val plan = nextPlan(store.current().plans, today) ?: return WidgetContent.Empty
        val country = store.byCode[plan.country] ?: return WidgetContent.Empty
        val (big, small) = badge(plan, today)
        // "2028" in the ring already is the date.
        return WidgetContent(big, small, country.name, if (plan.date?.month == null) country.capital else plan.date.label())
    }

    private fun views(context: Context, content: WidgetContent, options: Bundle): RemoteViews {
        val portrait = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
        val width = options.getInt(if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val height = options.getInt(if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val picture = drawWidget(context, content, if (width > 0) width else 220, if (height > 0) height else 90)
        return RemoteViews(context.packageName, R.layout.countdown_widget).apply {
            setImageViewBitmap(R.id.widget_picture, picture)
            setContentDescription(R.id.widget_picture, content.spoken)
            val open = Intent(context, MainActivity::class.java)
            setOnClickPendingIntent(
                R.id.widget_picture,
                PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.byravim.roam.REFRESH_WIDGET"

        private fun refreshIntent(context: Context) = PendingIntent.getBroadcast(
            context, 1, Intent(context, CountdownWidget::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun refresh(context: Context) {
            context.sendBroadcast(Intent(context, CountdownWidget::class.java).setAction(ACTION_REFRESH))
        }
    }
}
