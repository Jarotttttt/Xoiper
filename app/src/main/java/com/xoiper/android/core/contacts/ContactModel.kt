package com.xoiper.android.core.contacts

data class ContactModel(
    val id: String,
    val displayName: String,
    val phoneNumber: String,
    val photoUri: String? = null
) {
    fun matchesQuery(query: String): Boolean {
        if (query.isBlank()) return true
        val cleanQuery = query.trim().lowercase()
        val nameMatches = displayName.lowercase().contains(cleanQuery)
        val rawNumberMatches = phoneNumber.replace(Regex("[^0-9+]"), "").contains(cleanQuery)
        val normalizedNumberMatches = normalizePhoneNumber(phoneNumber).contains(cleanQuery)
        return nameMatches || rawNumberMatches || normalizedNumberMatches
    }

    companion object {
        fun normalizePhoneNumber(number: String): String {
            var cleaned = number.replace(Regex("[^0-9+]"), "")
            if (cleaned.startsWith("+62")) {
                cleaned = "0" + cleaned.removePrefix("+62")
            }
            return cleaned.trim()
        }
    }
}
