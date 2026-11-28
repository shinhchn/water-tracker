package com.team8.watertracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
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
        if (savedInstanceState == null) show(HomeFragment())
    }

    private fun show(fragment: Fragment) = supportFragmentManager.commit {
        replace(R.id.fragmentContainer, fragment)
    }
}
