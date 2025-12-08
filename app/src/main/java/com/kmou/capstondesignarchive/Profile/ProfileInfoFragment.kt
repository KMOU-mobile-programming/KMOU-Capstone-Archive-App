package com.kmou.capstondesignarchive.Profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.kmou.capstondesignarchive.R

class ProfileInfoFragment : Fragment() {

    private lateinit var tvSchool: TextView
    private lateinit var tvFaculty: TextView
    private lateinit var tvMajor: TextView
    private lateinit var tvName: TextView

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().reference

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_profile_info, container, false)

        tvSchool = view.findViewById(R.id.tvSchool)
        tvFaculty = view.findViewById(R.id.tvFaculty)
        tvMajor = view.findViewById(R.id.tvMajor)
        tvName = view.findViewById(R.id.tvName)

        val uid = auth.currentUser?.uid ?: return view

        loadProfileInfo(uid)

        return view
    }

    // ---------------------------------------------------
    // 🔥 uid 기반 프로필 정보 로딩
    // ---------------------------------------------------
    private fun loadProfileInfo(uid: String) {
        db.child("users").child(uid).get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.exists()) {
                    tvName.text = "사용자 정보를 불러올 수 없습니다."
                    return@addOnSuccessListener
                }

                val name = snapshot.child("name").value?.toString() ?: "이름 없음"
                val role = snapshot.child("role").value?.toString() ?: "student"

                tvSchool.text = "국립한국해양대학교"
                tvName.text = name

                when (role) {
                    "student" -> {
                        val faculty = snapshot.child("faculty").value?.toString() ?: ""
                        val major = snapshot.child("major").value?.toString() ?: ""
                        tvFaculty.text = "학부: $faculty"
                        tvMajor.text = "전공: $major"
                    }

                    "professor" -> {
                        val faculty = snapshot.child("faculty").value?.toString() ?: ""
                        val major = snapshot.child("major").value?.toString() ?: ""
                        tvFaculty.text = "소속: $faculty"
                        tvMajor.text = "전공: $major"
                    }

                    "company" -> {
                        val company = snapshot.child("companyName").value?.toString() ?: ""
                        tvFaculty.text = "기업명: $company"
                        tvMajor.text = ""
                    }
                }
            }
            .addOnFailureListener {
                tvName.text = "DB 오류: ${it.message}"
            }
    }
}
