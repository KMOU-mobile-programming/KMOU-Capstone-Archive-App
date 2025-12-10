package com.kmou.capstondesignarchive.Home

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.model.Project
import com.kmou.capstondesignarchive.model.User

class DetailActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var rtdb: FirebaseDatabase
    private lateinit var auth: FirebaseAuth
    private var projectId: String? = null
    private var currentUserId: String? = null

    private lateinit var fabBookmark: FloatingActionButton
    private var isBookmarked = false

    private val TAG = "DetailActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }

        db = FirebaseFirestore.getInstance()
        rtdb = FirebaseDatabase.getInstance()
        auth = FirebaseAuth.getInstance()
        projectId = intent.getStringExtra("documentId")
        currentUserId = auth.currentUser?.uid

        if (projectId == null) {
            Toast.makeText(this, "프로젝트 정보를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        fabBookmark = findViewById(R.id.fab_bookmark)

        setupCloseButton()
        loadProjectDetails()
        checkBookmarkStatus()
        setupBookmarkButton()
    }

    private fun setupCloseButton() {
        findViewById<ImageButton>(R.id.btn_close_detail).setOnClickListener { finish() }
    }

    private fun setupBookmarkButton() {
        fabBookmark.setOnClickListener {
            if (currentUserId == null) {
                Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (isBookmarked) {
                removeBookmark()
            } else {
                addBookmark()
            }
        }
    }

    private fun checkBookmarkStatus() {
        if (currentUserId == null) return

        db.collection("users").document(currentUserId!!)
            .collection("bookmarks").document(projectId!!)
            .get()
            .addOnSuccessListener { document ->
                isBookmarked = document.exists()
                updateBookmarkIcon()
            }
    }

    private fun addBookmark() {
        val bookmarkData = mapOf("timestamp" to System.currentTimeMillis())
        db.collection("users").document(currentUserId!!)
            .collection("bookmarks").document(projectId!!)
            .set(bookmarkData)
            .addOnSuccessListener {
                isBookmarked = true
                updateBookmarkIcon()
                Toast.makeText(this, "북마크에 추가했습니다.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error adding bookmark", e)
                Toast.makeText(this, "북마크 추가에 실패했습니다: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun removeBookmark() {
        db.collection("users").document(currentUserId!!)
            .collection("bookmarks").document(projectId!!)
            .delete()
            .addOnSuccessListener {
                isBookmarked = false
                updateBookmarkIcon()
                Toast.makeText(this, "북마크에서 삭제했습니다.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error removing bookmark", e)
                Toast.makeText(this, "북마크 삭제에 실패했습니다: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun updateBookmarkIcon() {
        if (isBookmarked) {
            fabBookmark.setImageResource(android.R.drawable.btn_star_big_on)
        } else {
            fabBookmark.setImageResource(android.R.drawable.btn_star_big_off)
        }
        fabBookmark.clearColorFilter()
    }

    private fun loadProjectDetails() {
        db.collection("projects").document(projectId!!).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val project = document.toObject(Project::class.java)
                    project?.let {
                        findViewById<TextView>(R.id.detail_project_title).text = it.title
                        findViewById<TextView>(R.id.detail_team_name).text = "팀: ${it.team}"
                        findViewById<TextView>(R.id.detail_year_text).text = "연도: ${project.year}"
                        loadAuthorInfo(it.uploaderUid)
                        displayContent(it.content)
                    }
                } else {
                    Toast.makeText(this, "프로젝트를 찾을 수 없습니다.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "데이터 로딩 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadAuthorInfo(authorId: String) {
        if (authorId.isEmpty()) {
            Log.d(TAG, "Author ID is empty. Skipping author info load.")
            return
        }

        val userRef = rtdb.getReference("users").child(authorId)
        userRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val user = snapshot.getValue(User::class.java)
                    findViewById<TextView>(R.id.author_name).text = user?.name ?: "알 수 없음"

                    val profileImageView = findViewById<ImageView>(R.id.author_profile_image)
                    val base64Image = user?.userProfile

                    Log.d(TAG, "User Profile String Length: ${base64Image?.length}")

                    if (!base64Image.isNullOrEmpty()) {
                        try {
                            val imageBytes = Base64.decode(base64Image, Base64.DEFAULT)
                            Log.d(TAG, "Base64 decoding successful. Byte array size: ${imageBytes.size}")
                            Glide.with(this@DetailActivity)
                                .load(imageBytes)
                                .placeholder(android.R.drawable.sym_def_app_icon)
                                .error(android.R.drawable.sym_def_app_icon)
                                .into(profileImageView)
                        } catch (e: IllegalArgumentException) {
                            Log.e(TAG, "Base64 decoding failed", e)
                            profileImageView.setImageResource(android.R.drawable.sym_def_app_icon)
                        }
                    } else {
                        Log.d(TAG, "userProfile string is null or empty.")
                        profileImageView.setImageResource(android.R.drawable.sym_def_app_icon)
                    }
                } else {
                    findViewById<TextView>(R.id.author_name).text = "알 수 없음"
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "Failed to load user data: ", error.toException())
                findViewById<TextView>(R.id.author_name).text = "정보 로드 실패"
            }
        })
    }

    private fun displayContent(contentList: List<Map<String, Any>>) {
        val container = findViewById<LinearLayout>(R.id.detail_content_container)
        container.removeAllViews()

        contentList.forEach { contentMap ->
            when (contentMap["type"]) {
                "image" -> {
                    val imageView = ImageView(this)
                    val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                    params.bottomMargin = 16.dpToPx()
                    imageView.layoutParams = params
                    imageView.adjustViewBounds = true
                    imageView.scaleType = ImageView.ScaleType.CENTER_CROP

                    val blob = contentMap["value"] as? Blob
                    Glide.with(this)
                        .load(blob?.toBytes())
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .into(imageView)
                    container.addView(imageView)
                }
                "text" -> {
                    val textView = TextView(this)
                    textView.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 16.dpToPx() }
                    textView.text = contentMap["value"] as? String
                    textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    textView.setTextColor(ContextCompat.getColor(this, android.R.color.black))
                    container.addView(textView)
                }
                "link" -> {
                    val linkTextView = TextView(this)
                    linkTextView.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 16.dpToPx() }
                    val url = contentMap["value"] as? String
                    linkTextView.text = url
                    linkTextView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    linkTextView.setTextColor(ContextCompat.getColor(this, R.color.hyperlink_blue))
                    linkTextView.gravity = Gravity.CENTER
                    linkTextView.setOnClickListener {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        startActivity(intent)
                    }
                    container.addView(linkTextView)
                }
            }
        }
    }

    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
