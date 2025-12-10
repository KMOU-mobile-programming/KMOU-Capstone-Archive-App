package com.kmou.capstondesignarchive.Profile

import android.app.AlertDialog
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
import com.google.firebase.storage.FirebaseStorage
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

        // ★ WorkAdapter 최신 구조에 맞게 수정
        adapter = WorkAdapter(
            items = projectList,
            onClick = { project ->
                val intent = Intent(requireContext(), ProjectDetailActivity::class.java)
                intent.putExtra("documentId", project.id)
                startActivity(intent)
            },
            onEdit = { project ->
                // val intent = Intent(requireContext(), EditProjectActivity::class.java)
                // intent.putExtra("documentId", project.id)
                // startActivity(intent)
                 Toast.makeText(requireContext(), "수정 기능은 준비 중입니다.", Toast.LENGTH_SHORT).show()
            },
            onDelete = { project ->
                showDeleteDialog(project)
            }
        )


        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerProfileWork)
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 2)
        recyclerView.adapter = adapter

        loadMyProjects()

        return view
    }

    override fun onResume() {
        super.onResume()
        loadMyProjects()
    }

    // ---------------------------------------------------------
    // 🔥 내가 업로드한 프로젝트 불러오기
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
                    val project = doc.toObject(Project::class.java)?.apply {
                        id = doc.id
                    }
                    if (project != null) projectList.add(project)
                }
                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "프로젝트 로딩 실패", Toast.LENGTH_SHORT).show()
            }
    }

    // ---------------------------------------------------------
    // 🔥 삭제 다이얼로그 + Firestore/스토리지 삭제
    // ---------------------------------------------------------
    private fun showDeleteDialog(project: Project) {
        AlertDialog.Builder(requireContext())
            .setTitle("삭제")
            .setMessage("정말 삭제할까요?")
            .setPositiveButton("삭제") { _, _ ->
                deleteProject(project)
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun deleteProject(project: Project) {
        val docRef = db.collection("projects").document(project.id)

        // Firestore 문서 삭제
        docRef.delete()
            .addOnSuccessListener {
                projectList.remove(project)
                adapter.notifyDataSetChanged()
                Toast.makeText(requireContext(), "삭제 완료", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "삭제 실패", Toast.LENGTH_SHORT).show()
            }
    }
}
