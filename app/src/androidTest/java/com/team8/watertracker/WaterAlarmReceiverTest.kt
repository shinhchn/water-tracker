package com.team8.watertracker

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.team8.watertracker.data.ProfileStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WaterAlarmReceiverTest {
    /** 페이스보다 고른 기준량 이상 뒤처졌으면 알림, 아니면 알림 없음 (기기에 있는 오늘 기록·하루 구간·지금 시각 기준) */
    @Test fun alarmNotifiesOnlyWhenBehindPace() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.cancelAll()

        WaterAlarmReceiver().onReceive(
            context, Intent(context, WaterAlarmReceiver::class.java).putExtra(WaterAlarms.EXTRA_SLOT, 0)
        )

        val (pace, drunk) = runBlocking { WaterAlarms.paceNow(context) }
        Thread.sleep(1000) // 리시버가 DB를 읽고 알림을 띄울 때까지
        val shown = nm.activeNotifications.any {
            it.notification.extras.getString(Notification.EXTRA_TITLE) == WaterAlarms.TITLE
        }
        assertEquals(pace - drunk >= ProfileStore(context).behindMl, shown)
    }
}
