package com.kmou.capstondesignarchive.model

import com.google.firebase.firestore.Blob

/**
 * @param content 프로젝트의 상세 내용을 순서대로 저장하는 리스트.
 *                각 항목은 Map으로, "type"과 "value" 키를 가짐.
 *                - type: "image", "text", "link"
 *                - value: 이미지 바이트(Blob), 텍스트 내용, 외부 링크 URL
 */
data class Project(
    val id: String = "",
    val title: String = "",
    val team: String = "",
    val department: String = "",
    var major: String = "",
    val year: String = "",
    val content: List<Map<String, Any>> = emptyList(), // 이미지 바이트와 텍스트를 모두 저장하기 위해 Any 타입 사용
    val createdAt: Long = 0L,
    val uploaderUid: String = "" // 업로드한 사용자의 UID 필드
)
