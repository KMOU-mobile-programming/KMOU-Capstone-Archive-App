package com.kmou.capstondesignarchive

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.kmou.capstondesignarchive.Home.HomeActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private lateinit var editTextId: EditText
    private lateinit var editTextPassword: EditText
    private lateinit var btnSignIn: Button
    private lateinit var tvRegister: TextView
    private lateinit var btnBack: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        editTextId = findViewById(R.id.editTextId)
        editTextPassword = findViewById(R.id.editTextPassword)
        btnSignIn = findViewById(R.id.btnSignIn)
        tvRegister = findViewById(R.id.tvRegister)
        btnBack = findViewById(R.id.btnBack)

        btnBack.setOnClickListener { finish() }

        btnSignIn.setOnClickListener { loginUser() }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun loginUser() {
        val idOrEmail = editTextId.text.toString().trim()
        val password = editTextPassword.text.toString().trim()

        if (idOrEmail.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "아이디(학번/이메일)와 비밀번호를 입력하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        // 학생인지? 교수/기업인지? → 구분 방법:
        // 학번은 8자리 숫자로만 구성됨
        val email = if (idOrEmail.matches(Regex("^[0-9]{8}\$"))) {
            // 학생
            "${idOrEmail}@kmou.app"
        } else {
            // 교수/기업 (실제 이메일)
            idOrEmail
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "로그인 실패: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
