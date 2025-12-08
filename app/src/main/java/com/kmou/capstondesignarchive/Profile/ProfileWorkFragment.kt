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

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile_work, container, false)

        db = FirebaseFirestore.getInstance()
        adapter = WorkAdapter(projectList) { project ->
            // 클릭 시 상세 페이지로 이동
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

    private fun loadMyProjects() {
        val userId = arguments?.getString("userId") ?: return

        db.collection("projects")
            .whereEqualTo("uploaderUid", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                projectList.clear()
                for (doc in snapshot.documents) {
                    val p = doc.toObject(Project::class.java)
                    if (p != null) {
                        projectList.add(p.copy(id = doc.id))
                    }
                }
                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "프로젝트 로딩 실패", Toast.LENGTH_SHORT).show()
            }
    }

    companion object {
        fun newInstance(userId: String?): ProfileWorkFragment {
            val fragment = ProfileWorkFragment()
            val args = Bundle()
            args.putString("userId", userId)
            fragment.arguments = args
            return fragment
        }
    }

}
