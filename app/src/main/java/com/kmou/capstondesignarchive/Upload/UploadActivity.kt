package com.kmou.capstondesignarchive.Upload

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.model.Project
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Calendar

class UploadActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var uploaderUid: String

    private lateinit var titleEditText: EditText
    private lateinit var teamEditText: EditText
    private lateinit var departmentEditText: EditText
    private lateinit var majorEditText: EditText
    private lateinit var contentRecyclerView: RecyclerView
    private lateinit var placeholderView: View
    private lateinit var progressOverlay: FrameLayout

    private lateinit var contentAdapter: UploadContentAdapter
    private val contentList = mutableListOf<Any>()

    private val pickMedia =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            handleSelectedUri(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upload)

        db = FirebaseFirestore.getInstance()

        // 🔥 Auth 기반 uid 사용 (Intent에서 받지 않음)
        uploaderUid = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        createUserDocumentIfNotExists(uploaderUid)

        initViews()
        setupListeners()
        setupRecyclerView()
    }

    private fun initViews() {
        titleEditText = findViewById(R.id.edit_project_title)
        teamEditText = findViewById(R.id.edit_project_team)
        departmentEditText = findViewById(R.id.edit_project_department)
        majorEditText = findViewById(R.id.edit_project_major)
        contentRecyclerView = findViewById(R.id.recycler_view_content)
        placeholderView = findViewById(R.id.placeholder_view)
        progressOverlay = findViewById(R.id.progress_overlay)
    }

    private fun setupRecyclerView() {
        contentAdapter = UploadContentAdapter(contentList) { position -> deleteItem(position) }
        contentRecyclerView.layoutManager = LinearLayoutManager(this)
        contentRecyclerView.adapter = contentAdapter
        updatePlaceholderVisibility()
    }

    private fun setupListeners() {
        findViewById<TextView>(R.id.btn_close).setOnClickListener { finish() }
        findViewById<TextView>(R.id.btn_next).setOnClickListener { uploadProject() }
        findViewById<ImageButton>(R.id.btn_add_image).setOnClickListener { launchPhotoPicker() }
        findViewById<ImageButton>(R.id.btn_add_text).setOnClickListener { addTextItem() }
        findViewById<ImageButton>(R.id.btn_add_html).setOnClickListener { showAddLinkDialog() }
    }

    private fun launchPhotoPicker() {
        pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun addTextItem() {
        contentList.add("")
        contentAdapter.notifyItemInserted(contentList.size - 1)
        updatePlaceholderVisibility()
    }

    private fun deleteItem(position: Int) {
        contentList.removeAt(position)
        contentAdapter.notifyItemRemoved(position)
        contentAdapter.notifyItemRangeChanged(position, contentList.size)
        updatePlaceholderVisibility()
    }

    private fun showAddLinkDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("링크 추가")
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        builder.setView(input)
        builder.setPositiveButton("추가") { _, _ ->
            var url = input.text.toString().trim()
            if (url.isNotEmpty()) {
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://$url"
                }
                contentList.add(url)
                contentAdapter.notifyItemInserted(contentList.size - 1)
                updatePlaceholderVisibility()
            } else {
                Toast.makeText(this, "URL을 입력해주세요.", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("취소") { dialog, _ -> dialog.cancel() }
        builder.show()
    }

    private fun handleSelectedUri(uri: Uri?) {
        if (uri != null) {
            contentList.add(uri)
            contentAdapter.notifyItemInserted(contentList.size - 1)
            updatePlaceholderVisibility()
        } else {
            Toast.makeText(this, "파일을 가져오지 못했습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updatePlaceholderVisibility() {
        placeholderView.isVisible = contentList.isEmpty()
        contentRecyclerView.isVisible = contentList.isNotEmpty()
    }

    // -------------------------------------------------------------------
    // 🔥 업로드 로직 (Firestore + uploaderUid 저장)
    // -------------------------------------------------------------------
    private fun uploadProject() {
        val title = titleEditText.text.toString().trim()
        val team = teamEditText.text.toString().trim()
        val year = java.util.Calendar.getInstance().get(Calendar.YEAR).toString()
        val department = departmentEditText.text.toString().trim()
        val major = majorEditText.text.toString().trim()

        if (title.isEmpty() || team.isEmpty() || department.isEmpty() || major.isEmpty()) {
            Toast.makeText(this, "프로젝트의 모든 정보를 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        if (contentList.isEmpty()) {
            Toast.makeText(this, "프로젝트 내용을 1개 이상 추가해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val processedContent = processContent()

                // 🔥 uploaderUid 필드 Auth 기반으로 올바르게 저장
                val project = Project(
                    title = title,
                    team = team,
                    year = year,
                    department = department,
                    major = major,
                    content = processedContent,
                    createdAt = System.currentTimeMillis(),
                    uploaderUid = uploaderUid // <= 핵심
                )

                db.collection("projects").add(project).await()

                Toast.makeText(
                    this@UploadActivity,
                    "프로젝트가 성공적으로 업로드되었습니다.",
                    Toast.LENGTH_SHORT
                ).show()

                finish()

            } catch (e: Exception) {
                Log.e("UploadActivity", "Upload failed", e)
                Toast.makeText(this@UploadActivity, "업로드 실패: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                setLoading(false)
            }
        }
    }

    // 이미지/텍스트/링크 변환
    private fun getBytesFromUri(uri: Uri): ByteArray? {
        return contentResolver.openInputStream(uri)?.use { inputStream ->
            val bitmap = BitmapFactory.decodeStream(inputStream) ?: return@use null

            val outputStream = ByteArrayOutputStream()
            var quality = 100
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, outputStream)

            while (outputStream.size() > 1_000_000 && quality > 10) {
                outputStream.reset()
                quality -= 10
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, outputStream)
            }

            outputStream.toByteArray()
        }
    }

    private suspend fun processContent(): List<Map<String, Any>> =
        withContext(Dispatchers.IO) {
            val processedList = mutableListOf<Map<String, Any>>()
            contentList.forEach { item ->
                when (item) {
                    is Uri -> {
                        val imageBytes = getBytesFromUri(item)
                        if (imageBytes != null) {
                            if (imageBytes.size > 1_000_000) {
                                throw Exception("이미지를 압축했지만 파일 크기가 여전히 1MB를 초과합니다.")
                            }
                            val blob = Blob.fromBytes(imageBytes)
                            processedList.add(mapOf("type" to "image", "value" to blob))
                        }
                    }
                    is String -> {
                        val type = if (item.startsWith("http")) "link" else "text"
                        processedList.add(mapOf("type" to type, "value" to item))
                    }
                }
            }
            processedList
        }

    private fun setLoading(isLoading: Boolean) {
        progressOverlay.visibility = if (isLoading) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.btn_next).isEnabled = !isLoading
        findViewById<TextView>(R.id.btn_close).isEnabled = !isLoading
        findViewById<ImageButton>(R.id.btn_add_image).isEnabled = !isLoading
        findViewById<ImageButton>(R.id.btn_add_text).isEnabled = !isLoading
        findViewById<ImageButton>(R.id.btn_add_html).isEnabled = !isLoading
    }

    private fun createUserDocumentIfNotExists(uid: String) {
        val user = FirebaseAuth.getInstance().currentUser!!
        val email = user.email ?: "unknown"

        val userData = mapOf(
            "userName" to email.substringBefore("@"),
            "userProfile" to ""
        )

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    db.collection("users").document(uid).set(userData)
                }
            }
    }

}
