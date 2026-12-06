package com.team8.watertracker

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.team8.watertracker.data.ProfileStore
import com.team8.watertracker.data.WaterRepository
import com.team8.watertracker.data.paceTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * 물 마시기 알림 (9·12·18·22시). 그 시각에 페이스보다 뒤처졌을 때만 알림 (페이스 = 8~22시에 목표를 고르게 나눈 양).
 * 알림마다 "다음 한 번"만 예약하고, 울리면 다음 날 같은 시각으로 다시 예약 → 매일 반복.
 */
object WaterAlarms {
    const val EXTRA_HOUR = "hour"
    const val TITLE = "물 마실 시간이에요 💧"
    const val BEHIND_MIN_ML = 100 // 이만큼 이상 뒤처졌을 때만 알림
    private const val CHANNEL_ID = "water_reminder"
    private const val NOTIFICATION_ID = 1 // 일부러 하나: 새 알림이 안 본 이전 알림을 대체해서 쌓이지 않게

    // shortcut: 정확한 시각 알람은 Android 14부터 사용자가 따로 허용해야 해서 10분 창 안에서 울리게 함.
    //           보통 최대 10분 늦지만, 폰이 오래 가만히 있어 절전(Doze) 상태면 다음에 깨어날 때까지(수십 분 이상) 밀릴 수 있음.
    //           정각이 꼭 필요하면 SCHEDULE_EXACT_ALARM + setExactAndAllowWhileIdle로 바꿀 것
    private const val WINDOW_MS = 10 * 60 * 1000L

    fun schedule(context: Context, hour: Int) {
        val triggerAt = nextTrigger(LocalDateTime.now(), hour).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        context.getSystemService(AlarmManager::class.java)
            .setWindow(AlarmManager.RTC_WAKEUP, triggerAt, WINDOW_MS, pendingIntent(context, hour))
    }

    fun cancel(context: Context, hour: Int) =
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, hour))

    /** 설정에 맞춰 켜진 알림은 예약, 꺼진 알림은 취소 (앱 시작·재부팅 때 호출) */
    suspend fun syncAll(context: Context) =
        WaterRepository(context).alarmSettings().forEach {
            if (it.enabled) schedule(context, it.hour) else cancel(context, it.hour)
        }

    /** (지금쯤 마셨어야 할 양, 오늘 마신 양) */
    suspend fun paceNow(context: Context): Pair<Int, Int> =
        paceTarget(ProfileStore(context).todayGoal(), LocalTime.now()) to WaterRepository(context).todayTotal()

    fun showNotification(context: Context, paceMl: Int, drunkMl: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return // 알림 권한을 거절했으면 조용히 넘어감
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "물 마시기 알림", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(TITLE)
            .setContentText("지금쯤 %,dmL는 마셨어야 해요 · %,dmL 뒤처졌어요".format(paceMl, paceMl - drunkMl))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun pendingIntent(context: Context, hour: Int) = PendingIntent.getBroadcast(
        context, hour,
        Intent(context, WaterAlarmReceiver::class.java).putExtra(EXTRA_HOUR, hour),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/** 알림 시각이 되면 (페이스보다 뒤처졌을 때만) 알림을 띄우고 내일 같은 시각으로 다시 예약. 재부팅되면 켜진 알림을 다시 예약 */
class WaterAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val boot = intent.action == Intent.ACTION_BOOT_COMPLETED
        val hour = intent.getIntExtra(WaterAlarms.EXTRA_HOUR, -1)
        if (!boot && hour !in WaterRepository.ALARM_HOURS) return
        val pending = goAsync() // DB를 읽어야 해서 비동기로
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (boot) {
                    WaterAlarms.syncAll(context)
                } else {
                    WaterAlarms.schedule(context, hour) // 먼저: 아래에서 오류가 나도 내일 알림은 남게
                    val (pace, drunk) = WaterAlarms.paceNow(context)
                    if (pace - drunk >= WaterAlarms.BEHIND_MIN_ML) WaterAlarms.showNotification(context, pace, drunk)
                }
            } finally {
                pending?.finish() // 테스트에서 직접 부르면 null
            }
        }
    }
}

/** 다음 알림 시각: 오늘 그 시각 전이면 오늘, 지났으면(정각 포함) 내일 */
fun nextTrigger(now: LocalDateTime, hour: Int): LocalDateTime {
    val todayAt = now.toLocalDate().atTime(hour, 0)
    return if (now.isBefore(todayAt)) todayAt else todayAt.plusDays(1)
}
