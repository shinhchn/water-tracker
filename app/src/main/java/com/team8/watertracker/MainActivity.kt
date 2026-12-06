package com.team8.watertracker

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.View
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            show(
                when (item.itemId) {
                    R.id.navForest -> ForestFragment()
                    R.id.navShop -> ShopFragment()
                    R.id.navStats -> StatsFragment()
                    R.id.navSettings -> SettingsFragment()
                    else -> HomeFragment()
                }
            )
            true
        }
        bottomNav.setOnItemReselectedListener { } // 같은 탭을 다시 눌러도 화면을 새로 만들지 않음
        // 화면 회전 등으로 다시 만들어질 땐 시스템이 Fragment를 복원하므로 처음에만 홈 표시
        if (savedInstanceState == null) {
            // 최초 실행 판별(조연수): 프로필이 없으면 설정 탭의 프로필 입력 화면부터 띄움
            if (ProfileStore(this).hasProfile()) show(HomeFragment())
            else bottomNav.selectedItemId = R.id.navSettings

            // 물 알림: 켜 둔 알림 예약 (알림 권한은 설정 탭에서 알림을 켤 때 물어봄)
            lifecycleScope.launch { WaterAlarms.syncAll(applicationContext) }
        }

        // 디버그용: 설정 탭 길게 누르기 → 가짜 기록 30일치. Android Studio ▶(디버그 빌드)에서만, 배포(release) 빌드엔 없음
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            bottomNav.findViewById<View>(R.id.navSettings).setOnLongClickListener { askFakeData(); true }
        }
    }

    private fun show(fragment: Fragment) = supportFragmentManager.commit {
        replace(R.id.fragmentContainer, fragment)
    }

    private fun askFakeData() {
        AlertDialog.Builder(this)
            .setTitle("가짜 기록 30일치 넣기")
            .setMessage("지금 있는 물 기록과 사과·동물은 전부 지워집니다.")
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
