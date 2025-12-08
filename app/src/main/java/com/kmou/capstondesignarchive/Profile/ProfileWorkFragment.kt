package com.kmou.capstondesignarchive.Profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.model.Project
import com.kmou.capstondesignarchive.Home.DetailActivity as ProjectDetailActivity

class ProfileWorkFragment : Fragment() {

    private val projectList = mutableListOf<Project>()
    private lateinit var adapter: WorkAdapter
    private lateinit var db: FirebaseFirestore

    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        val view = inflater.inflate(R.layout.fragment_profile_work, container, false)

        db = FirebaseFirestore.getInstance()
        adapter = WorkAdapter(projectList) { project ->
            val intent = Intent(requireContext(), ProjectDetailActivity::class.java)
            intent.putExtra("projectId", project.id)
            startActivity(intent)
        }

        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerProfileWork)
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 2)
        recyclerView.adapter = adapter

        loadMyProjects()

        return view
    }

    // ---------------------------------------------------------
    // 🔥 Firestore에서 내가 업로드한 프로젝트 목록 불러오기
    // ---------------------------------------------------------
    private fun loadMyProjects() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(requireContext(), "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("projects")
            .whereEqualTo("uploaderUid", uid)
            .get()
            .addOnSuccessListener { snapshot ->
                projectList.clear()

                for (doc in snapshot.documents) {
                    val project = doc.toObject(Project::class.java)
                    if (project != null) {
                        // Firestore 문서 ID를 model에 포함시키기 위해 copy 사용
                        projectList.add(project.copy(id = doc.id))
                    }
                }

                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "프로젝트 로딩 실패", Toast.LENGTH_SHORT).show()
            }
    }
}
