package com.kmou.capstondesignarchive.model

import com.google.firebase.database.IgnoreExtraProperties

// Firebase Realtime Database의 'users' 노드와 매핑될 데이터 클래스
@IgnoreExtraProperties
data class User(
    val name: String = "",
    val userProfile: String? = null, // 프로필 이미지 URL, 없을 수도 있음
    val studentNumber: String = "",
    val faculty: String = "",
    val major: String = "",
    val role: String = ""
)
