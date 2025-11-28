package com.kmou.capstondesignarchive.Home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.model.Project
import com.kmou.capstondesignarchive.model.User

class DetailActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private var projectId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        db = FirebaseFirestore.getInstance()
        projectId = intent.getStringExtra("projectId")

        if (projectId == null) {
            Toast.makeText(this, "프로젝트 정보를 불러올 수 없습니다.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupCloseButton()
        loadProjectDetails()
    }

    private fun setupCloseButton() {
        findViewById<ImageButton>(R.id.btn_close_detail).setOnClickListener { finish() }
    }

    private fun loadProjectDetails() {
        db.collection("projects").document(projectId!!).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val project = document.toObject(Project::class.java)
                    project?.let {
                        findViewById<TextView>(R.id.detail_project_title).text = it.title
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
        db.collection("users").document(authorId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val user = document.toObject(User::class.java)
                    findViewById<TextView>(R.id.author_name).text = user?.userName ?: "알 수 없음"
                    // Glide를 사용하여 프로필 이미지 로드 (URL 방식)
                    // 만약 사용자 프로필 이미지도 Blob이라면 로직 수정 필요
                    val profileImageView = findViewById<ImageView>(R.id.author_profile_image)
                    Glide.with(this).load(user?.userProfile).placeholder(android.R.drawable.sym_def_app_icon).into(profileImageView)
                }
            }
    }

    private fun displayContent(contentList: List<Map<String, Any>>) {
        val container = findViewById<LinearLayout>(R.id.detail_content_container)
        container.removeAllViews()

        contentList.forEach { contentMap ->
            when (contentMap["type"]) {
                "image" -> {
                    val imageView = ImageView(this)
                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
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
                    textView.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 16.dpToPx() }
                    textView.text = contentMap["value"] as? String
                    textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    textView.setTextColor(ContextCompat.getColor(this, android.R.color.black))
                    container.addView(textView)
                }
                "link" -> {
                    val linkTextView = TextView(this)
                    linkTextView.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 16.dpToPx() }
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

    // dp를 픽셀로 변환하는 확장 함수
    private fun Int.dpToPx(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}

