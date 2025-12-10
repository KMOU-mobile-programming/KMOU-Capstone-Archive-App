package com.kmou.capstondesignarchive

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.kmou.capstondesignarchive.Home.HomeActivity

class LoadingActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loading)

        auth = FirebaseAuth.getInstance()

        Handler(Looper.getMainLooper()).postDelayed({
            // 현재 로그인된 사용자를 확인
            if (auth.currentUser == null) {
                // 로그인되지 않았으면 LoginActivity로 이동
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                // 로그인되었으면 HomeActivity로 이동
                startActivity(Intent(this, HomeActivity::class.java))
            }
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            finish()
        }, 2000)
    }
}