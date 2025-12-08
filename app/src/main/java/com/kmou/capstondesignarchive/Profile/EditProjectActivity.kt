package com.kmou.capstondesignarchive.Profile

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.kmou.capstondesignarchive.R

class EditProjectActivity : AppCompatActivity() {

    private lateinit var editTitle: EditText
    private lateinit var editDepartment: EditText
    private lateinit var editContent: EditText
    private lateinit var btnSave: Button

    private lateinit var db: FirebaseFirestore
    private var projectId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_project)

        db = FirebaseFirestore.getInstance()

        editTitle = findViewById(R.id.editTitle)
        editDepartment = findViewById(R.id.editDepartment)
        editContent = findViewById(R.id.editContent)
        btnSave = findViewById(R.id.btnSave)

        // 🔥 전달받은 projectId
        projectId = intent.getStringExtra("projectId") ?: ""

        if (projectId.isEmpty()) {
            Toast.makeText(this, "잘못된 접근입니다.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadProjectData()     // Firestore에서 기존 프로젝트 데이터 로드

        btnSave.setOnClickListener {
            saveChanges()
        }
    }

    // ---------------------------------------------------------
    // 🔥 Firestore에서 기존 데이터 불러오기
    // ---------------------------------------------------------
    private fun loadProjectData() {
        db.collection("projects").document(projectId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    editTitle.setText(doc.getString("title"))
                    editDepartment.setText(doc.getString("department"))

                    // content는 List<Map<String, Any>>
                    // 기본 텍스트만 뽑아보자 (첫 번째 text 항목 기준)
                    val contentList = doc.get("content") as? List<Map<String, Any>>
                    val firstText = contentList?.firstOrNull { it["type"] == "text" }?.get("value") as? String
                    editContent.setText(firstText ?: "")
                }
            }
    }

    // ---------------------------------------------------------
    // 🔥 Firestore 업데이트
    // ---------------------------------------------------------
    private fun saveChanges() {
        val newTitle = editTitle.text.toString()
        val newDepartment = editDepartment.text.toString()
        val newContent = editContent.text.toString()

        if (newTitle.isBlank()) {
            Toast.makeText(this, "제목을 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        // content는 기존 구조 유지하면서 텍스트만 업데이트
        val updatedContent = listOf(
            mapOf(
                "type" to "text",
                "value" to newContent
            )
        )

        db.collection("projects").document(projectId)
            .update(
                mapOf(
                    "title" to newTitle,
                    "department" to newDepartment,
                    "content" to updatedContent
                )
            )
            .addOnSuccessListener {
                Toast.makeText(this, "수정 완료!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "저장 실패", Toast.LENGTH_SHORT).show()
            }
    }
}
