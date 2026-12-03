package com.pronotes.app.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pronotes.app.MainActivity
import com.pronotes.app.R

/**
 * Unified Live Activities controller for Android 16+ Live Updates, Samsung Now Bar,
 * OnePlus Live Alerts / OxygenOS & ColorOS Fluid Cloud, and ongoing quick-resume pills.
 *
 * Strictly optional: controlled by [AppSettings.liveActivities] and activates after the user
 * uses the app and switches away, letting them jump straight back into their active note.
 */
object LiveActivityManager {
    private const val CHANNEL_ID = "pronotes_live_activity"
    private const val NOTIF_ID = 4219
    internal const val ACTION_DISMISS = "com.pronotes.app.action.DISMISS_LIVE_ACTIVITY"

    @Volatile
    private var activeNoteId: String? = null

    @Volatile
    private var activeNoteTitle: String = ""

    @Volatile
    private var activePageIndex: Int = 0

    @Volatile
    private var activeTotalPages: Int = 1

    @Volatile
    private var sessionStartMs: Long = 0L

    @Volatile
    private var hasUsedAppThisSession: Boolean = false

    fun markAppUsed() {
        hasUsedAppThisSession = true
        if (sessionStartMs == 0L) sessionStartMs = System.currentTimeMillis()
    }

    fun recordActiveNote(noteId: String, title: String, pageIndex: Int, totalPages: Int) {
        activeNoteId = noteId
        activeNoteTitle = title.ifBlank { "Untitled Note" }
        activePageIndex = pageIndex.coerceAtLeast(0)
        activeTotalPages = totalPages.coerceAtLeast(1)
        hasUsedAppThisSession = true
        if (sessionStartMs == 0L) sessionStartMs = System.currentTimeMillis()
    }

    fun isAllowed(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return true
    }

    fun onAppForeground(context: Context) {
        markAppUsed()
        // Keep the status bar clean while actively inside Pro Notes; it reappears when leaving the app.
        dismiss(context)
    }

    fun onAppBackground(context: Context) {
        val settings = SettingsStore.get(context).settings.value
        if (!settings.liveActivities || !hasUsedAppThisSession) return
        showActivePill(context)
    }

    fun showActivePill(context: Context) {
        if (!isAllowed(context)) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        ensureChannel(nm)

        val noteId = activeNoteId
        val title = activeNoteTitle.ifBlank { "Pro Notes" }
        val pageNum = (activePageIndex + 1).coerceAtLeast(1)
        val total = activeTotalPages.coerceAtLeast(1)
        val shortChip = if (noteId != null) "P$pageNum/$total" else "Notes"
        val subtitle = if (noteId != null) {
            "Page $pageNum of $total · Tap to resume writing"
        } else {
            "Recent session · Tap to jump back in"
        }

        val resumeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (noteId != null) {
                action = "open_notebook"
                putExtra("notebookId", noteId)
            } else {
                action = "resume_notebook"
            }
        }
        val resumePi = PendingIntent.getActivity(
            context,
            11,
            resumeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(context, LiveActivityDismissReceiver::class.java).apply {
            action = ACTION_DISMISS
        }
        val dismissPi = PendingIntent.getBroadcast(
            context,
            12,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val extras = Bundle().apply {
            // Android 16+ Promoted Ongoing Live Updates / Samsung Now Bar
            putBoolean("android.requestPromotedOngoing", true)
            // OnePlus Live Alerts / OxygenOS & ColorOS Fluid Cloud capsule hints
            putBoolean("oplus_live_alert", true)
            putString("oplus_live_title", title)
            putString("oplus_live_sub_title", shortChip)
            putString("live_alert_capsule_title", shortChip)
            putInt("live_alert_capsule_bg_color", 0xFF0044EA.toInt())
        }

        val startedAt = if (sessionStartMs > 0L) sessionStartMs else System.currentTimeMillis()
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText("Live Activity")
            .setColor(0xFF6D28D9.toInt())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setWhen(startedAt)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(resumePi)
            .addExtras(extras)
            .addAction(
                Notification.Action.Builder(null, "Resume", resumePi).build(),
            )
            .addAction(
                Notification.Action.Builder(null, "Close", dismissPi).build(),
            )

        if (noteId != null && total > 1) {
            builder.setProgress(total, pageNum.coerceAtMost(total), false)
        }

        if (Build.VERSION.SDK_INT >= 36) {
            Api36LiveActivityHelper.applyPromoted(nm, builder, shortChip)
        }

        val notif = builder.build().apply {
            flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
        }
        runCatching { nm.notify(NOTIF_ID, notif) }
    }

    fun dismiss(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(NOTIF_ID) }
    }

    private fun ensureChannel(nm: NotificationManager) {
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing != null && existing.importance >= NotificationManager.IMPORTANCE_DEFAULT) return
        val ch = NotificationChannel(
            CHANNEL_ID,
            "Live Activities (Now Bar & Live Alerts)",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Quick-resume Live Activity pill for Samsung Now Bar, OnePlus Live Alerts, and Android Live Updates"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ch)
    }
}

@androidx.annotation.RequiresApi(36)
private object Api36LiveActivityHelper {
    fun applyPromoted(nm: NotificationManager, builder: Notification.Builder, shortText: String) {
        runCatching {
            if (nm.canPostPromotedNotifications()) {
                builder.setShortCriticalText(shortText)
            }
        }
    }
}

class LiveActivityDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == LiveActivityManager.ACTION_DISMISS) {
            LiveActivityManager.dismiss(context)
        }
    }
}
