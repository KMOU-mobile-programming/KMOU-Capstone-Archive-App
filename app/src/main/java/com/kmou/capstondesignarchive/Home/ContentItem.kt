package com.kmou.capstondesignarchive.Home

data class ContentItem(
    val id: String, // Firestore 문서의 고유 ID
    val imageData: ByteArray?,
    val title: String,
    val subtitle: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ContentItem

        if (id != other.id) return false
        if (imageData != null) {
            if (other.imageData == null) return false
            if (!imageData.contentEquals(other.imageData)) return false
        } else if (other.imageData != null) return false
        if (title != other.title) return false
        if (subtitle != other.subtitle) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + (imageData?.contentHashCode() ?: 0)
        result = 31 * result + title.hashCode()
        result = 31 * result + subtitle.hashCode()
        return result
    }
}
