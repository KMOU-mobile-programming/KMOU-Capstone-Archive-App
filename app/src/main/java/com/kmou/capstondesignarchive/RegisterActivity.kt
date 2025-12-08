package com.kmou.capstondesignarchive

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private val db = FirebaseDatabase.getInstance().reference

    private lateinit var userTypeSpinner: Spinner
    private lateinit var studentLayout: LinearLayout
    private lateinit var professorLayout: LinearLayout
    private lateinit var companyLayout: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        userTypeSpinner = findViewById(R.id.userTypeSpinner)
        studentLayout = findViewById(R.id.studentLayout)
        professorLayout = findViewById(R.id.professorLayout)
        companyLayout = findViewById(R.id.companyLayout)

        userTypeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                when (pos) {
                    0 -> showLayout("student")
                    1 -> showLayout("professor")
                    2 -> showLayout("company")
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btnRegister).setOnClickListener {
            registerUser()
        }
    }

    private fun showLayout(role: String) {
        studentLayout.visibility = if (role == "student") View.VISIBLE else View.GONE
        professorLayout.visibility = if (role == "professor") View.VISIBLE else View.GONE
        companyLayout.visibility = if (role == "company") View.VISIBLE else View.GONE
    }

    // -----------------------------------------------------
    //  사용자 유형에 따라 분기
    // -----------------------------------------------------
    private fun registerUser() {
        when (userTypeSpinner.selectedItem.toString()) {
            "한국해양대 학생" -> registerStudent()
            "교수" -> registerProfessor()
            "기업" -> registerCompany()
        }
    }

    // -----------------------------------------------------
    //  학생: 학번 → 이메일 변환하여 Auth 등록
    // -----------------------------------------------------
    private fun registerStudent() {
        val studentNumber = findViewById<EditText>(R.id.editStudentNumber).text.toString()
        val name = findViewById<EditText>(R.id.editStudentName).text.toString()
        val password = findViewById<EditText>(R.id.editStudentPassword).text.toString()
        val faculty = findViewById<EditText>(R.id.editStudentFaculty).text.toString()
        val major = findViewById<EditText>(R.id.editStudentMajor).text.toString()

        if (studentNumber.isEmpty() || name.isEmpty() || password.isEmpty() ||
            faculty.isEmpty() || major.isEmpty()
        ) {
            Toast.makeText(this, "모든 항목을 입력하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        val email = "$studentNumber@kmou.app"   //  학번 기반 이메일 생성

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val uid = it.user!!.uid

                val data = mapOf(
                    "role" to "student",
                    "studentNumber" to studentNumber,
                    "name" to name,
                    "faculty" to faculty,
                    "major" to major
                )

                db.child("users").child(uid).setValue(data)
                Toast.makeText(this, "학생 회원가입 완료", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "회원가입 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // -----------------------------------------------------
    //  교수: 이메일 그대로 사용
    // -----------------------------------------------------
    private fun registerProfessor() {
        val email = findViewById<EditText>(R.id.editProfessorEmail).text.toString()
        val name = findViewById<EditText>(R.id.editProfessorName).text.toString()
        val password = findViewById<EditText>(R.id.editProfessorPassword).text.toString()
        val faculty = findViewById<EditText>(R.id.editProfessorFaculty).text.toString()
        val major = findViewById<EditText>(R.id.editProfessorMajor).text.toString()

        if (email.isEmpty() || name.isEmpty() || password.isEmpty() ||
            faculty.isEmpty() || major.isEmpty()
        ) {
            Toast.makeText(this, "모든 항목을 입력하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val uid = it.user!!.uid

                val data = mapOf(
                    "role" to "professor",
                    "email" to email,
                    "name" to name,
                    "faculty" to faculty,
                    "major" to major
                )

                db.child("users").child(uid).setValue(data)
                Toast.makeText(this, "교수 회원가입 완료", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "회원가입 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // -----------------------------------------------------
    //  기업: 이메일 그대로 사용
    // -----------------------------------------------------
    private fun registerCompany() {
        val email = findViewById<EditText>(R.id.editCompanyEmail).text.toString()
        val companyName = findViewById<EditText>(R.id.editCompanyName).text.toString()
        val password = findViewById<EditText>(R.id.editCompanyPassword).text.toString()

        if (email.isEmpty() || companyName.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "모든 항목을 입력하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val uid = it.user!!.uid

                val data = mapOf(
                    "role" to "company",
                    "email" to email,
                    "companyName" to companyName
                )

                db.child("users").child(uid).setValue(data)
                Toast.makeText(this, "기업 회원가입 완료", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "회원가입 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
