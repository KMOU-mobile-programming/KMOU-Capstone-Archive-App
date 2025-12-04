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

class UploadActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private var uploaderUid: String? = null

    private lateinit var titleEditText: EditText
    private lateinit var teamEditText: EditText
    private lateinit var yearEditText: EditText
    private lateinit var departmentEditText: EditText
    private lateinit var contentRecyclerView: RecyclerView
    private lateinit var placeholderView: View
    private lateinit var progressOverlay: FrameLayout

    private lateinit var contentAdapter: UploadContentAdapter
    private val contentList = mutableListOf<Any>()

    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> handleSelectedUri(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upload)

        db = FirebaseFirestore.getInstance()
        uploaderUid = intent.getStringExtra("userId")

        if (uploaderUid.isNullOrEmpty()) {
            Toast.makeText(this, "로그인 정보가 올바르지 않습니다.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initViews()
        setupListeners()
        setupRecyclerView()
    }

    private fun initViews() {
        titleEditText = findViewById(R.id.edit_project_title)
        teamEditText = findViewById(R.id.edit_project_team)
        yearEditText = findViewById(R.id.edit_project_year)
        departmentEditText = findViewById(R.id.edit_project_department)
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

    private fun uploadProject() {
        val title = titleEditText.text.toString().trim()
        val team = teamEditText.text.toString().trim()
        val year = yearEditText.text.toString().trim()
        val department = departmentEditText.text.toString().trim()

        if (title.isEmpty() || team.isEmpty() || year.isEmpty() || department.isEmpty()) {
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
                val project = Project(
                    title = title,
                    team = team,
                    year = year,
                    department = department,
                    content = processedContent,
                    createdAt = System.currentTimeMillis(),
                    uploaderUid = uploaderUid!!
                )
                db.collection("projects").add(project).await()
                Toast.makeText(this@UploadActivity, "프로젝트가 성공적으로 업로드되었습니다.", Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                Log.e("UploadActivity", "Upload failed", e)
                Toast.makeText(this@UploadActivity, "업로드 실패: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                setLoading(false)
            }
        }
    }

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

    private suspend fun processContent(): List<Map<String, Any>> = withContext(Dispatchers.IO) {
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
}
