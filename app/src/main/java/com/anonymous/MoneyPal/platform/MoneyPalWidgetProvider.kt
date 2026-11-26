package com.anonymous.MoneyPal.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.anonymous.MoneyPal.R

class MoneyPalWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        private const val PREFS_NAME = "moneypal_widget_cache"
        private const val KEY_TODAY_LABEL = "today_label"
        private const val KEY_TX_HEADER_LABEL = "tx_header_label"
        private const val KEY_NO_TX_LABEL = "no_tx_label"
        private const val KEY_NET_TEXT = "net_text"
        private const val KEY_IS_POSITIVE = "is_positive"
        private const val KEY_LATEST_CATEGORY = "latest_category"
        private const val KEY_LATEST_DESC = "latest_desc"
        private const val KEY_LATEST_AMOUNT_TEXT = "latest_amount_text"
        private const val KEY_LATEST_IS_INCOME = "latest_is_income"
        private const val KEY_EXTRA_COUNT = "extra_count"

        private val COLOR_POSITIVE = Color.parseColor("#4CAF50")
        private val COLOR_NEGATIVE = Color.parseColor("#F44336")

        fun updateCacheAndRefresh(
            context: Context,
            todayLabel: String,
            txHeaderLabel: String,
            noTxLabel: String,
            netText: String,
            isPositive: Boolean,
            latestCategory: String?,
            latestDesc: String?,
            latestAmountText: String?,
            latestIsIncome: Boolean,
            extraCount: Int
        ) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_TODAY_LABEL, todayLabel)
                .putString(KEY_TX_HEADER_LABEL, txHeaderLabel)
                .putString(KEY_NO_TX_LABEL, noTxLabel)
                .putString(KEY_NET_TEXT, netText)
                .putBoolean(KEY_IS_POSITIVE, isPositive)
                .putString(KEY_LATEST_CATEGORY, latestCategory)
                .putString(KEY_LATEST_DESC, latestDesc)
                .putString(KEY_LATEST_AMOUNT_TEXT, latestAmountText)
                .putBoolean(KEY_LATEST_IS_INCOME, latestIsIncome)
                .putInt(KEY_EXTRA_COUNT, extraCount)
                .apply()

            refreshAll(context)
        }

        fun refreshAll(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, MoneyPalWidgetProvider::class.java)
            val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
            for (widgetId in widgetIds) {
                updateAppWidget(context, appWidgetManager, widgetId)
            }
        }

        internal fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val todayLabel = prefs.getString(KEY_TODAY_LABEL, "Today") ?: "Today"
            val txHeaderLabel = prefs.getString(KEY_TX_HEADER_LABEL, "Transactions") ?: "Transactions"
            val noTxLabel = prefs.getString(KEY_NO_TX_LABEL, "No transactions today") ?: "No transactions today"
            val netText = prefs.getString(KEY_NET_TEXT, "+ $0") ?: "+ $0"
            val isPositive = prefs.getBoolean(KEY_IS_POSITIVE, true)
            val latestCategory = prefs.getString(KEY_LATEST_CATEGORY, null)
            val latestDesc = prefs.getString(KEY_LATEST_DESC, null)
            val latestAmountText = prefs.getString(KEY_LATEST_AMOUNT_TEXT, null)
            val latestIsIncome = prefs.getBoolean(KEY_LATEST_IS_INCOME, false)
            val extraCount = prefs.getInt(KEY_EXTRA_COUNT, 0)

            val views = RemoteViews(context.packageName, R.layout.widget_moneypal)
            views.setTextViewText(R.id.widget_today_label, todayLabel)
            views.setTextViewText(R.id.widget_tx_header, txHeaderLabel)
            views.setTextViewText(R.id.widget_net_total, netText)
            views.setTextColor(
                R.id.widget_net_total,
                if (isPositive) COLOR_POSITIVE else COLOR_NEGATIVE
            )

            if (latestCategory.isNullOrBlank() && latestAmountText.isNullOrBlank()) {
                views.setTextViewText(R.id.widget_empty_text, noTxLabel)
                views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
                views.setViewVisibility(R.id.widget_latest_container, View.GONE)
                views.setViewVisibility(R.id.widget_extra_count, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_empty_text, View.GONE)
                views.setViewVisibility(R.id.widget_latest_container, View.VISIBLE)
                views.setTextViewText(R.id.widget_latest_category, latestCategory.orEmpty())
                views.setTextViewText(R.id.widget_latest_amount, latestAmountText.orEmpty())
                views.setTextColor(
                    R.id.widget_latest_amount,
                    if (latestIsIncome) COLOR_POSITIVE else COLOR_NEGATIVE
                )

                if (latestDesc.isNullOrBlank()) {
                    views.setViewVisibility(R.id.widget_latest_desc, View.GONE)
                } else {
                    views.setTextViewText(R.id.widget_latest_desc, latestDesc)
                    views.setViewVisibility(R.id.widget_latest_desc, View.VISIBLE)
                }

                if (extraCount > 0) {
                    views.setTextViewText(R.id.widget_extra_count, "+$extraCount")
                    views.setViewVisibility(R.id.widget_extra_count, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_extra_count, View.GONE)
                }
            }

            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            if (launchIntent != null) {
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
