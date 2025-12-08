package com.kmou.capstondesignarchive.Profile

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.kmou.capstondesignarchive.LoginActivity
import com.kmou.capstondesignarchive.R

class ProfileActivity : AppCompatActivity() {

    private lateinit var btnWork: Button
    private lateinit var btnInfo: Button

    private val auth = FirebaseAuth.getInstance()
    private val uid: String?
        get() = auth.currentUser?.uid

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // 🔥 로그인 검증
        if (uid == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // UI 초기화
        btnWork = findViewById(R.id.btnWork)
        btnInfo = findViewById(R.id.btnInfo)

        // 기본 탭 = Info
        selectTab(btnInfo)
        replaceFragment(ProfileInfoFragment())

        // 탭 클릭 이벤트
        btnWork.setOnClickListener {
            selectTab(btnWork)
            replaceFragment(ProfileWorkFragment())   // uid 전달 X
        }

        btnInfo.setOnClickListener {
            selectTab(btnInfo)
            replaceFragment(ProfileInfoFragment())
        }
    }

    // 🔹 프래그먼트 교체
    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.slide_in_left, android.R.anim.slide_out_right)
            .replace(R.id.profileFragmentContainer, fragment)
            .commit()
    }

    // 🔹 선택된 탭 UI 변경
    private fun selectTab(selected: Button) {
        val selectedBg = ContextCompat.getDrawable(this, R.drawable.tab_selected_bg)
        val unselectedBg = ContextCompat.getDrawable(this, R.drawable.tab_unselected_bg)

        val white = ContextCompat.getColor(this, android.R.color.white)
        val black = ContextCompat.getColor(this, android.R.color.black)

        val buttons = listOf(btnWork, btnInfo)
        for (btn in buttons) {
            if (btn == selected) {
                btn.background = selectedBg
                btn.setTextColor(white)
            } else {
                btn.background = unselectedBg
                btn.setTextColor(black)
            }
        }
    }
}
