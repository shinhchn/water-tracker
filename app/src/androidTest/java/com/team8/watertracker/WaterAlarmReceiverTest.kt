package com.team8.watertracker

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WaterAlarmReceiverTest {
    @Test fun alarmShowsNotification() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.cancelAll()

        WaterAlarmReceiver().onReceive(
            context, Intent(context, WaterAlarmReceiver::class.java).putExtra(WaterAlarms.EXTRA_HOUR, 9)
        )

        assertTrue(nm.activeNotifications.any {
            it.notification.extras.getString(Notification.EXTRA_TITLE) == WaterAlarms.TITLE
        })
    }
}
