package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.example.widget.RupeePulseWidgetProvider.Companion.handleManualRefreshBroadcast
import com.example.widget.RupeePulseWidgetProvider.Companion.handleWidgetUpdate

class RupeePulseCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        handleWidgetUpdate(context, appWidgetManager, appWidgetIds, sizeOption = WidgetSizeOption.COMPACT_2X2)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == RupeePulseWidgetProvider.ACTION_REFRESH_RATE) {
            handleManualRefreshBroadcast(context)
        }
    }
}
