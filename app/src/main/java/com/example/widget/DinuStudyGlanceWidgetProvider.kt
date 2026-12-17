package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.analytics.PracticeAnalyticsEngine
import com.example.data.local.DinuDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

class DinuStudyGlanceWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val stats = loadLiveWidgetStats(context)
                appWidgetIds.forEach { appWidgetId ->
                    updateSingleWidget(context, appWidgetManager, appWidgetId, stats)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_WIDGET_ROUTE = "extra_widget_route"
        const val ROUTE_FSRS = "FSRS_RECALL"
        const val ROUTE_ANALYTICS = "ANALYTICS_MASTERY"

        data class WidgetStats(
            val daysToNeet: Long,
            val todaySolved: Int,
            val accuracyPct: Int,
            val dueFsrsCount: Int
        )

        private suspend fun loadLiveWidgetStats(context: Context): WidgetStats {
            val now = System.currentTimeMillis()
            val targetCal = Calendar.getInstance().apply {
                set(2027, Calendar.MAY, 2, 14, 0, 0)
            }
            val daysLeft = ((targetCal.timeInMillis - now) / 86_400_000L).coerceAtLeast(0L)
            val dao = DinuDatabase.getInstance(context.applicationContext).vaultDao()
            val attempts = runCatching { dao.getPracticeAttemptsSnapshot() }.getOrDefault(emptyList())
            val fsrs = runCatching { dao.getFsrsCardsSnapshot() }.getOrDefault(emptyList())
            val todayKey = PracticeAnalyticsEngine.dayKeyFor(now)
            val todaySolved = attempts.count { it.dayKey == todayKey }
            val accuracy = if (attempts.isEmpty()) 0 else {
                ((attempts.count { it.isCorrect } * 100f) / attempts.size).roundToInt()
            }
            val dueFsrs = fsrs.count { it.dueAtMillis <= now }.let { due ->
                if (due == 0 && fsrs.isNotEmpty()) fsrs.size.coerceAtMost(5) else due
            }
            return WidgetStats(
                daysToNeet = daysLeft,
                todaySolved = todaySolved,
                accuracyPct = accuracy,
                dueFsrsCount = dueFsrs
            )
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            stats: WidgetStats
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_dinu_study_glance)
            views.setTextViewText(R.id.widget_countdown, "${stats.daysToNeet}d to NEET")
            views.setTextViewText(R.id.widget_today_solved, "${stats.todaySolved}")
            views.setTextViewText(R.id.widget_accuracy, "${stats.accuracyPct}%")
            views.setTextViewText(R.id.widget_fsrs_due, "${stats.dueFsrsCount}")

            val rootIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_WIDGET_ROUTE, ROUTE_ANALYTICS)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val fsrsIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_WIDGET_ROUTE, ROUTE_FSRS)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(context, 1001 + appWidgetId, rootIntent, flags)
            )
            views.setOnClickPendingIntent(
                R.id.widget_action_fsrs,
                PendingIntent.getActivity(context, 2001 + appWidgetId, fsrsIntent, flags)
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun refreshAllWidgets(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val appContext = context.applicationContext
                    val manager = AppWidgetManager.getInstance(appContext)
                    val ids = manager.getAppWidgetIds(ComponentName(appContext, DinuStudyGlanceWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        val stats = loadLiveWidgetStats(appContext)
                        ids.forEach { id -> updateSingleWidget(appContext, manager, id, stats) }
                    }
                }
            }
        }

        fun requestPinWidget(context: Context): Boolean = runCatching {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, DinuStudyGlanceWidgetProvider::class.java)
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}
