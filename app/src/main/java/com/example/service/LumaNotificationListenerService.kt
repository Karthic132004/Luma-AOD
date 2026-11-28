package com.example.service

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.LumaRuntimeState
import com.example.data.SanitizedAppNotification

/**
 * Strictly privacy-preserving NotificationListenerService.
 *
 * Security & Privacy Contract:
 * - Reads ONLY sbn.packageName and resolves the application label & icon from PackageManager.
 * - Explicitly NEVER accesses notification.extras, EXTRA_TITLE, EXTRA_TEXT, EXTRA_BIG_TEXT,
 *   sender names, or message payloads.
 * - Filters out ongoing foreground service notifications and Luma AOD's own service notification.
 */
class LumaNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        LumaRuntimeState.setNotificationListenerConnected(true)
        syncSanitizedNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        LumaRuntimeState.setNotificationListenerConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        syncSanitizedNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        syncSanitizedNotifications()
    }

    private fun syncSanitizedNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val pm = packageManager

        val grouped = active
            .filter { sbn ->
                // Exclude Luma AOD's own foreground notification and silent ongoing system banners
                sbn.packageName != packageName && !sbn.isOngoing
            }
            .groupBy { it.packageName }
            .mapNotNull { (pkg, notifications) ->
                val appName = resolveAppLabel(pm, pkg) ?: return@mapNotNull null
                val iconBitmap = resolveAppIconBitmap(pm, pkg)
                val latestTime = notifications.maxOfOrNull { it.postTime } ?: System.currentTimeMillis()
                SanitizedAppNotification(
                    packageName = pkg,
                    appName = appName,
                    iconBitmap = iconBitmap,
                    count = notifications.size,
                    lastUpdatedMs = latestTime
                )
            }
            .sortedByDescending { it.lastUpdatedMs }
            .take(6)

        LumaRuntimeState.updateSanitizedNotifications(grouped)
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String? {
        return runCatching {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrNull()
    }

    private fun resolveAppIconBitmap(pm: PackageManager, packageName: String): Bitmap? {
        return runCatching {
            val drawable = pm.getApplicationIcon(packageName)
            drawableToBitmap(drawable, sizePx = 64)
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
