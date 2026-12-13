package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleNotification(
        id: Int,
        triggerAtMillis: Long,
        title: String,
        body: String
    ) {
        AladeenAlarmReceiver.ensureChannel(context)
        val intent = Intent(context, AladeenAlarmReceiver::class.java).apply {
            putExtra(AladeenAlarmReceiver.EXTRA_TITLE, title)
            putExtra(AladeenAlarmReceiver.EXTRA_BODY, body)
            putExtra(AladeenAlarmReceiver.EXTRA_NOTIF_ID, id)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val targetTime = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 1000L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetTime, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetTime, pending)
        }
    }

    fun cancelNotification(id: Int) {
        val intent = Intent(context, AladeenAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
        }
    }
}
