package fr.calorietracker.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class CaloriesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        update(context, ids)
    }

    companion object {
        @JvmStatic fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CaloriesWidgetProvider::class.java))
            update(context, ids)
        }

        private fun update(context: Context, ids: IntArray) {
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                val dao = CalorieDatabase.get(context).foodDao()
                val day = dao.getDayOnce(LocalDate.now().toString())
                val total = day.sumOf { it.kcal }
                val goal = (dao.getGoalOnce() ?: 2500).coerceAtLeast(1)
                val manager = AppWidgetManager.getInstance(context)
                ids.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_calories)
                    views.setTextViewText(R.id.widgetCalories, "$total kcal")
                    views.setTextViewText(R.id.widgetRemaining, "${(goal-total).coerceAtLeast(0)} kcal restantes")
                    views.setProgressBar(R.id.widgetProgress, 100, (total * 100 / goal).coerceIn(0,100), false)
                    val intent = Intent(context, MainActivity::class.java)
                    val pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    views.setOnClickPendingIntent(R.id.widgetRoot, pi)
                    manager.updateAppWidget(id, views)
                }
            }
        }
    }
}