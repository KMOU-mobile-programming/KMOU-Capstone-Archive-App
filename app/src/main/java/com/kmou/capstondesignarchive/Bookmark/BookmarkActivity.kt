package com.kmou.capstondesignarchive.Bookmark

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.Home.ContentItem
import com.google.firebase.firestore.Blob
import com.kmou.capstondesignarchive.model.Project
import android.widget.Toast
import com.google.android.material.bottomnavigation.BottomNavigationView
import android.content.Intent
import com.kmou.capstondesignarchive.Home.HomeActivity
import com.kmou.capstondesignarchive.Profile.ProfileActivity
import com.kmou.capstondesignarchive.Upload.UploadActivity
import com.kmou.capstondesignarchive.LoginActivity


class BookmarkActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: BookmarkAdapter
    private lateinit var bottomNav: BottomNavigationView
    private val bookmarkList = mutableListOf<ContentItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bookmark)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val toolbar: androidx.appcompat.widget.Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        bottomNav = findViewById(R.id.bottom_navigation)
        setupRecyclerView()
        setupBottomNavigation()

        if (auth.currentUser != null) {
            loadBookmarkedProjects()
        } else {
            Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        bottomNav.selectedItemId = R.id.nav_bookmark
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.bookmark_recycler_view)
        adapter = BookmarkAdapter(bookmarkList)
        recyclerView.adapter = adapter
        recyclerView.layoutManager = GridLayoutManager(this, 2) // 2열 그리드
    }

    private fun setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_search -> {
                    startActivity(Intent(this, com.kmou.capstondesignarchive.Search.SearchActivity::class.java))
                    true
                }
                R.id.nav_upload -> {
                    if (auth.currentUser != null) {
                        val intent = Intent(this, UploadActivity::class.java)
                        intent.putExtra("uid", auth.currentUser?.uid)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    true
                }
                R.id.nav_bookmark -> {
                    true
                }
                R.id.nav_profile -> {
                    if (auth.currentUser != null) {
                        startActivity(Intent(this, ProfileActivity::class.java))
                        finish()
                    } else {
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun loadBookmarkedProjects() {
        val userId = auth.currentUser!!.uid
        db.collection("users").document(userId).collection("bookmarks")
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    // 북마크한 프로젝트가 없을 경우 처리
                    return@addOnSuccessListener
                }
                
                bookmarkList.clear()
                for (doc in documents) {
                    val projectId = doc.id
                    loadProjectDetails(projectId)
                }
            }
    }

    private fun loadProjectDetails(projectId: String) {
        db.collection("projects").document(projectId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val project = document.toObject(Project::class.java)
                    val firstImageBlob = project?.content
                        ?.firstOrNull { it["type"] == "image" }?.get("value") as? Blob
                    val imageData = firstImageBlob?.toBytes()

                    val contentItem = ContentItem(
                        id = projectId,
                        imageData = imageData,
                        title = project?.title ?: "제목 없음",
                        subtitle = project?.team ?: "팀 정보 없음"
                    )
                    bookmarkList.add(contentItem)
                    adapter.notifyDataSetChanged()
                }
            }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
