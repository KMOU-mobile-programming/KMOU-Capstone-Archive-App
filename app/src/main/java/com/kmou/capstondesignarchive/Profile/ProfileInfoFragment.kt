package com.kmou.capstondesignarchive.Profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.firebase.database.FirebaseDatabase
import com.kmou.capstondesignarchive.R

class ProfileInfoFragment : Fragment() {

    private lateinit var tvStudentNumber: TextView
    private lateinit var tvFaculty: TextView
    private lateinit var tvMajor: TextView

    private val db = FirebaseDatabase.getInstance().reference
    private var uid: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            uid = it.getString(ARG_UID)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile_info, container, false)

        tvStudentNumber = view.findViewById(R.id.tvStudentNumber)
        tvFaculty = view.findViewById(R.id.tvFaculty)
        tvMajor = view.findViewById(R.id.tvMajor)

        // 🔥 uid가 있을 때만 사용자 정보 로드
        uid?.let { loadUserInfo(it) }

        return view
    }

    private fun loadUserInfo(uid: String) {
        db.child("users").child(uid).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    val studentNumber = snapshot.child("studentNumber").value?.toString() ?: "-"
                    val faculty = snapshot.child("faculty").value?.toString() ?: "-"
                    val major = snapshot.child("major").value?.toString() ?: "-"

                    tvStudentNumber.text = "학번: $studentNumber"
                    tvFaculty.text = "학부: $faculty"
                    tvMajor.text = "전공: $major"
                }
            }
    }

    companion object {
        private const val ARG_UID = "user_uid"

        fun newInstance(uid: String): ProfileInfoFragment {
            val fragment = ProfileInfoFragment()
            val args = Bundle()
            args.putString(ARG_UID, uid)
            fragment.arguments = args
            return fragment
        }
    }
}