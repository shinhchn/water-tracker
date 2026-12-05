package com.team8.watertracker

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.team8.watertracker.data.WaterRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WaterAlarmReceiverTest {
    /** 오늘 목표를 못 채웠으면 알림, 채웠으면 알림 없음 (기기에 있는 오늘 기록 기준) */
    @Test fun alarmNotifiesOnlyWhenGoalNotReached() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.cancelAll()

        WaterAlarmReceiver().onReceive(
            context, Intent(context, WaterAlarmReceiver::class.java).putExtra(WaterAlarms.EXTRA_HOUR, 9)
        )

        val achieved = runBlocking { WaterRepository(context).todayAchieved() }
        Thread.sleep(1000) // 리시버가 DB를 읽고 알림을 띄울 때까지
        val shown = nm.activeNotifications.any {
            it.notification.extras.getString(Notification.EXTRA_TITLE) == WaterAlarms.TITLE
        }
        assertEquals(!achieved, shown)
    }
}
