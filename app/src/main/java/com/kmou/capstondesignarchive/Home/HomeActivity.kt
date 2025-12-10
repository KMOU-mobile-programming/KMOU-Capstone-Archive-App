package com.kmou.capstondesignarchive.Home

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.kmou.capstondesignarchive.Bookmark.BookmarkActivity
import com.kmou.capstondesignarchive.Filtering.FilterBottomSheet
import com.kmou.capstondesignarchive.LoginActivity
import com.kmou.capstondesignarchive.Profile.ProfileActivity
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.Upload.UploadActivity
import com.kmou.capstondesignarchive.model.Project

class HomeActivity : AppCompatActivity(), FilterBottomSheet.OnFilterAppliedListener {

    private val auth = FirebaseAuth.getInstance()
    private val uid: String?
        get() = auth.currentUser?.uid

    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ContentAdapter
    private val contentList = mutableListOf<ContentItem>()

    private var lastVisible: DocumentSnapshot? = null
    private var isLoading = false
    private val pageSize = 10L

    private var selectedYear: String? = null
    private var selectedDepartment: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        db = FirebaseFirestore.getInstance()

        setupRecyclerView()
        setupTopBarListeners()
        setupBottomNavigation()
        refreshProjects()
    }

    override fun onResume() {
        super.onResume()
        // 화면이 다시 활성화될 때마다 프로젝트 목록을 새로고침하여
        // 다른 화면(예: DetailActivity)에서 발생한 변경사항(예: 북마크 추가/삭제)을 반영할 수 있습니다.
        // 단, 이 방식은 비효율적일 수 있으므로 추후 개선이 필요할 수 있습니다.
        refreshProjects()
    }

    // -----------------------------
    // 🔥 Firestore 프로젝트 불러오기
    // -----------------------------
    private fun refreshProjects() {
        contentList.clear()
        lastVisible = null
        adapter.notifyDataSetChanged()
        loadProjectsFromFirestore()
    }

    private fun loadProjectsFromFirestore() {
        if (isLoading) return
        isLoading = true

        var query: Query = db.collection("projects")

        // 필터 적용
        if (selectedYear != null) {
            query = query.whereEqualTo("year", selectedYear)
        }
        if (selectedDepartment != null) {
            query = query.whereEqualTo("department", selectedDepartment)
        }

        query = query.orderBy("createdAt", Query.Direction.DESCENDING)

        if (lastVisible != null) {
            query = query.startAfter(lastVisible!!)
        }

        query.limit(pageSize).get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    isLoading = false
                    return@addOnSuccessListener
                }

                lastVisible = documents.documents.last()

                val newItems = documents.mapNotNull { doc ->
                    val project = doc.toObject(Project::class.java)
                    val firstImageBlob = project.content
                        .firstOrNull { it["type"] == "image" }?.get("value") as? Blob
                    val imageData = firstImageBlob?.toBytes()

                    ContentItem(
                        id = doc.id,
                        imageData = imageData,
                        title = project.title,
                        subtitle = project.team
                    )
                }

                contentList.addAll(newItems)
                adapter.notifyDataSetChanged()
                isLoading = false
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "데이터 불러오기 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                isLoading = false
            }
    }

    // 🔝 상단 검색/필터 버튼
    private fun setupTopBarListeners() {
        val searchIcon: ImageView = findViewById(R.id.icon_search)
        val filterIcon: ImageView = findViewById(R.id.icon_filter)

        searchIcon.setOnClickListener {
            startActivity(Intent(this, com.kmou.capstondesignarchive.Search.SearchActivity::class.java))
        }

        filterIcon.setOnClickListener {
            val filterBottomSheet = FilterBottomSheet.newInstance(selectedYear, selectedDepartment)
            filterBottomSheet.show(supportFragmentManager, FilterBottomSheet.TAG)
        }
    }

    // 🔻 하단 네비게이션
    private fun setupBottomNavigation() {
        val bottomNav: BottomNavigationView = findViewById(R.id.bottom_navigation)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {

                R.id.nav_home -> {
                    recyclerView.smoothScrollToPosition(0)
                    true
                }

                R.id.nav_search -> {
                    startActivity(Intent(this, com.kmou.capstondesignarchive.Search.SearchActivity::class.java))
                    true
                }

                R.id.nav_upload -> {
                    if (uid != null) {
                        val intent = Intent(this, UploadActivity::class.java)
                        intent.putExtra("uid", uid)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    true
                }

                R.id.nav_bookmark -> {
                    if (uid != null) {
                        val intent = Intent(this, BookmarkActivity::class.java)
                        startActivity(intent)
                    } else {
                        Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    true
                }

                R.id.nav_profile -> {
                    if (uid != null) {
                        val intent = Intent(this, ProfileActivity::class.java)
                        startActivity(intent)
                    } else {
                        startActivity(Intent(this, LoginActivity::class.java))
                    }
                    true
                }

                else -> false
            }
        }
    }

    override fun onFilterApplied(year: String?, department: String?) {
        selectedYear = year
        selectedDepartment = department
        refreshProjects()
    }

    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.content_recycler_view)
        val layoutManager = GridLayoutManager(this, 2)
        recyclerView.layoutManager = layoutManager
        adapter = ContentAdapter(contentList)
        recyclerView.adapter = adapter

        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                val lastVisibleItemPosition = layoutManager.findLastCompletelyVisibleItemPosition()
                val totalItemCount = layoutManager.itemCount
                if (!isLoading && totalItemCount > 0 && lastVisibleItemPosition == totalItemCount - 1) {
                    loadProjectsFromFirestore()
                }
            }
        })
    }

}
