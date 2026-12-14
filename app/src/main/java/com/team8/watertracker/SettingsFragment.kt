package com.team8.watertracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.materialswitch.MaterialSwitch
import com.team8.watertracker.data.BEHIND_OPTIONS
import com.team8.watertracker.data.Profile
import com.team8.watertracker.data.ProfileStore
import com.team8.watertracker.data.calcGoal
import com.team8.watertracker.data.WaterRepository
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    // ===== 프로필 (조연수) =====
    private lateinit var etName: EditText
    private lateinit var etAge: EditText
    private lateinit var etWeight: EditText
    private lateinit var rgGender: RadioGroup
    private lateinit var tvGoal: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpProfile(view)
        setUpAlarms(view)
    }

    override fun onResume() {
        super.onResume()
        showPermissionStatus() // 휴대폰 설정에서 알림을 켜고 돌아왔을 때
    }

    // ===== 알림 설정 =====
    // 알림 권한은 처음 프로필을 저장할 때(알림이 기본으로 켜져 있으므로), 그리고 알림을 켤 때 물어봄.
    // 거절해도 앱은 그대로 쓰고 알림만 안 옴 → 상태 줄로 안내
    private var afterPermission: ((granted: Boolean) -> Unit)? = null
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            showPermissionStatus()
            afterPermission?.invoke(granted)
            afterPermission = null
        }

    private fun needsPermission() = Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    /** 알림 권한을 물어보고 답을 받으면 then 실행 (이미 있거나 Android 12 이하면 바로 실행) */
    private fun askNotificationPermission(then: (granted: Boolean) -> Unit = {}) {
        if (needsPermission()) {
            afterPermission = then
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            then(true)
        }
    }

    private fun openAppNotificationSettings() = startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
    )

    private fun showPermissionStatus() {
        val status = view?.findViewById<TextView>(R.id.tvAlarmPermission) ?: return
        val enabled = NotificationManagerCompat.from(requireContext()).areNotificationsEnabled()
        status.visibility = if (enabled) View.GONE else View.VISIBLE
    }

    private fun setUpAlarms(view: View) {
        // 상태 줄: 먼저 권한 창을 띄우고, 두 번 거절해서 창이 더 안 뜨면(또는 권한은 있는데 알림을 꺼 뒀으면) 앱 알림 설정 화면으로
        view.findViewById<TextView>(R.id.tvAlarmPermission).setOnClickListener {
            if (needsPermission()) {
                askNotificationPermission { granted ->
                    if (!granted && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                        openAppNotificationSettings()
                    }
                }
            } else {
                openAppNotificationSettings()
            }
        }
        val store = ProfileStore(requireContext())
        val appContext = requireContext().applicationContext
        fun options(items: List<String>) = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, items)
        fun onPick(block: (position: Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) = block(position)
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        // 내 하루: 시작 0~22시, 끝 1~23시 (spinner 위치 = 시작 시각, 끝 시각 - 1)
        val tvCheckTimes = view.findViewById<TextView>(R.id.tvCheckTimes)
        val checkFormat = DateTimeFormatter.ofPattern("H:mm")
        fun showCheckTimes() {
            tvCheckTimes.text = checkTimes(store.dayStartHour, store.dayEndHour)
                .joinToString(" · ", prefix = "확인 시각  ") { it.format(checkFormat) }
        }
        val spStart = view.findViewById<Spinner>(R.id.spDayStart)
        val spEnd = view.findViewById<Spinner>(R.id.spDayEnd)
        spStart.adapter = options((0..22).map { "${it}시" })
        spEnd.adapter = options((1..23).map { "${it}시" })
        spStart.setSelection(store.dayStartHour)
        spEnd.setSelection(store.dayEndHour - 1)
        val onDayPicked = onPick {
            val start = spStart.selectedItemPosition
            val end = spEnd.selectedItemPosition + 1
            if (start == store.dayStartHour && end == store.dayEndHour) return@onPick // 처음 표시될 때도 불림
            if (end <= start) {
                Toast.makeText(requireContext(), "끝 시각은 시작 시각보다 늦어야 해요", Toast.LENGTH_SHORT).show()
                spStart.setSelection(store.dayStartHour)
                spEnd.setSelection(store.dayEndHour - 1)
                return@onPick
            }
            store.setDayHours(start, end)
            showCheckTimes()
            WaterAlarms.syncAll(appContext) // 확인 시각이 바뀌었으니 다시 예약
        }
        spStart.onItemSelectedListener = onDayPicked
        spEnd.onItemSelectedListener = onDayPicked
        showCheckTimes()

        // 기준량: 100 / 250(한 컵) / 500mL 중 선택
        view.findViewById<Spinner>(R.id.spBehind).apply {
            adapter = options(BEHIND_OPTIONS.map { if (it == 250) "${it}mL (한 컵)" else "${it}mL" })
            setSelection(BEHIND_OPTIONS.indexOf(store.behindMl).coerceAtLeast(0))
            onItemSelectedListener = onPick { store.behindMl = BEHIND_OPTIONS[it] }
        }

        view.findViewById<MaterialSwitch>(R.id.swAlarm).apply {
            isChecked = store.alarmOn
            setOnCheckedChangeListener { _, on ->
                if (on) askNotificationPermission()
                store.alarmOn = on
                WaterAlarms.syncAll(appContext)
            }
        }
    }

    private fun setUpProfile(view: View) {
        etName = view.findViewById(R.id.etName)
        etAge = view.findViewById(R.id.etAge)
        etWeight = view.findViewById(R.id.etWeight)
        rgGender = view.findViewById(R.id.rgGender)
        tvGoal = view.findViewById(R.id.tvGoal)
        val tvFirstRun = view.findViewById<TextView>(R.id.tvFirstRun)
        val btnSave = view.findViewById<Button>(R.id.btnSaveProfile)

        val store = ProfileStore(requireContext())
        val saved = store.load()
        var isFirstRun = saved == null
        if (saved == null) {
            tvFirstRun.visibility = View.VISIBLE   // 최초 실행: 안내 문구 표시
        } else {
            etName.setText(saved.name)
            etAge.setText(saved.age.toString())
            etWeight.setText(saved.weightKg.toString())
            when (saved.gender) {
                GENDER_MALE -> rgGender.check(R.id.rbMale)
                GENDER_FEMALE -> rgGender.check(R.id.rbFemale)
            }
        }
        showGoal()

        // 입력하는 동안 목표량 미리 보여 주기
        etWeight.doOnTextChanged { _, _, _, _ -> showGoal() }
        etAge.doOnTextChanged { _, _, _, _ -> showGoal() }
        rgGender.setOnCheckedChangeListener { _, _ -> showGoal() }

        btnSave.setOnClickListener {
            val profile = readValidProfile() ?: return@setOnClickListener
            store.save(profile)
            // 숲: 오늘 목표도 새 목표로 (같은 날 체중을 바꿔도 하루가 끝나면 이 값으로 고정)
            val appContext = requireContext().applicationContext
            requireActivity().lifecycleScope.launch { WaterRepository(appContext).saveTodayGoal() }
            tvFirstRun.visibility = View.GONE
            Toast.makeText(
                requireContext(),
                "저장했어요! 하루 목표는 ${profile.goalMl}mL예요",
                Toast.LENGTH_SHORT
            ).show()
            // 최초 실행에서 저장했으면 알림 권한을 물어본 뒤 홈 화면으로 이동
            // (알림 4개가 기본으로 켜져 있어서, 여기서 안 물어보면 Android 13 이상에선 알림이 아예 안 옴)
            if (isFirstRun) {
                isFirstRun = false
                askNotificationPermission {
                    requireActivity().findViewById<BottomNavigationView>(R.id.bottomNav)
                        .selectedItemId = R.id.navHome
                }
            }
        }
    }

    /** 입력값을 검사해서 Profile로 만들기. 잘못된 칸이 있으면 에러 표시 후 null */
    private fun readValidProfile(): Profile? {
        val name = etName.text.toString().trim()
        val age = etAge.text.toString().toIntOrNull()
        val weight = etWeight.text.toString().toIntOrNull()
        val gender = when (rgGender.checkedRadioButtonId) {
            R.id.rbMale -> GENDER_MALE
            R.id.rbFemale -> GENDER_FEMALE
            else -> null
        }

        if (name.isEmpty()) {
            etName.error = "이름을 입력하세요"; etName.requestFocus(); return null
        }
        if (age == null || age !in AGE_RANGE) {
            etAge.error = "나이는 1~120 사이로 입력하세요"; etAge.requestFocus(); return null
        }
        if (gender == null) {
            Toast.makeText(requireContext(), "성별을 선택하세요", Toast.LENGTH_SHORT).show(); return null
        }
        if (weight == null || weight !in WEIGHT_RANGE) {
            etWeight.error = "체중은 20~200kg 사이로 입력하세요"; etWeight.requestFocus(); return null
        }
        return Profile(name, age, gender, weight, calcGoal(weight, age, gender == GENDER_FEMALE))
    }

    /** 나이·성별·체중이 다 맞게 들어오면 하루 권장량과 계산 방법 표시 */
    private fun showGoal() {
        val age = etAge.text.toString().toIntOrNull()
        val weight = etWeight.text.toString().toIntOrNull()
        val gender = rgGender.checkedRadioButtonId
        tvGoal.text = if (age != null && age in AGE_RANGE && weight != null && weight in WEIGHT_RANGE && gender != View.NO_ID) {
            "하루 권장 %,dmL\n= (체중 × 30mL + 나이·성별 기준) ÷ 2\n나이·성별 기준: 한국인 영양소 섭취기준(2020)\n운동한 날은 홈에서 누르면 +500mL"
                .format(calcGoal(weight, age, gender == R.id.rbFemale))
        } else {
            "나이·성별·체중을 입력하면 하루 권장량이 표시돼요"
        }
    }

    companion object {
        const val GENDER_MALE = Profile.MALE
        const val GENDER_FEMALE = Profile.FEMALE
        val AGE_RANGE = 1..120
        val WEIGHT_RANGE = 20..200
    }
}
