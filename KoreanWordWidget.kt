package com.abhinav.koreanwords

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class KoreanWordWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    companion object {
        const val ACTION_REFRESH = "com.abhinav.koreanwords.WIDGET_REFRESH"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, KoreanWordWidget::class.java))
            ids.forEach { updateOne(context, manager, it) }
        }

        fun refreshNow(context: Context) {
            val prefs = context.getSharedPreferences("korean_widget", Context.MODE_PRIVATE)
            prefs.edit().putInt("offset", prefs.getInt("offset", 0) + 1).apply()
            updateAll(context)
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val word = WordRepository.rotating(context)
            val views = RemoteViews(context.packageName, R.layout.word_widget)
            views.setTextViewText(R.id.widget_korean, word.korean)
            views.setTextViewText(R.id.widget_english, word.english)
            views.setTextViewText(R.id.widget_category, "DAY ${word.day}  •  ${word.category}")

            val refresh = Intent(context, WidgetActionReceiver::class.java).setAction(ACTION_REFRESH)
            val refreshPending = PendingIntent.getBroadcast(
                context, id, refresh,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending)
            // Tap the Hangul word itself to cycle to the next vocabulary item.
            views.setOnClickPendingIntent(R.id.widget_korean, refreshPending)

            val open = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context, id + 10000, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)
            manager.updateAppWidget(id, views)
        }
    }
}

class WidgetActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == KoreanWordWidget.ACTION_REFRESH) KoreanWordWidget.refreshNow(context)
    }
}
