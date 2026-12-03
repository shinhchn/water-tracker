package com.team8.watertracker

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.team8.watertracker.data.ProfileStore
import com.team8.watertracker.data.WaterRepository
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    // 거절해도 앱은 그대로 쓰고, 알림만 안 뜸
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            show(
                when (item.itemId) {
                    R.id.navStats -> StatsFragment()
                    R.id.navSettings -> SettingsFragment()
                    else -> HomeFragment()
                }
            )
            true
        }
        // 화면 회전 등으로 다시 만들어질 땐 시스템이 Fragment를 복원하므로 처음에만 홈 표시
        if (savedInstanceState == null) {
            // 최초 실행 판별(조연수): 프로필이 없으면 설정 탭의 프로필 입력 화면부터 띄움
            if (ProfileStore(this).hasProfile()) show(HomeFragment())
            else bottomNav.selectedItemId = R.id.navSettings

            // 물 알림: 켜 둔 알림 예약 + Android 13 이상은 알림 권한 요청
            lifecycleScope.launch { WaterAlarms.syncAll(applicationContext) }
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // 디버그용: 설정 탭 길게 누르기 → 가짜 기록 30일치. 최종 발표 전에 이 줄 삭제
        bottomNav.findViewById<View>(R.id.navSettings).setOnLongClickListener { askFakeData(); true }
    }

    private fun show(fragment: Fragment) = supportFragmentManager.commit {
        replace(R.id.fragmentContainer, fragment)
    }

    private fun askFakeData() {
        AlertDialog.Builder(this)
            .setTitle("가짜 기록 30일치 넣기")
            .setMessage("지금 있는 물 기록은 전부 지워집니다.")
            .setPositiveButton("넣기") { _, _ ->
                lifecycleScope.launch {
                    WaterRepository(this@MainActivity).replaceWithFakeData()
                    Toast.makeText(this@MainActivity, "가짜 기록 30일치를 넣었어요", Toast.LENGTH_SHORT).show()
                    recreate() // 지금 보고 있는 화면이 새 데이터를 다시 읽도록
                }
            }
            .setNegativeButton("취소", null)
            .show()
    }
}
