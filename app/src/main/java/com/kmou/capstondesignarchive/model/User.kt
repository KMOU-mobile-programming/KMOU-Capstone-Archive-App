package com.kmou.capstondesignarchive.model

// Firestore의 'users' 컬렉션 문서와 매핑될 데이터 클래스
data class User(
    val userName: String = "",
    val userProfile: String? = null // 프로필 이미지 URL, 없을 수도 있음
)
