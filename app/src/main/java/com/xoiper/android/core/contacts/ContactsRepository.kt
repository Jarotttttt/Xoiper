package com.xoiper.android.core.contacts

import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContactsRepository(private val context: Context) {

    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun getContacts(searchQuery: String = ""): List<ContactModel> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()

        val contactList = mutableListOf<ContactModel>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )

        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )

        cursor?.use {
            val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val photoIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)

            val seenNumbers = mutableSetOf<String>()

            while (it.moveToNext()) {
                val id = if (idIndex != -1) it.getString(idIndex) else ""
                val name = if (nameIndex != -1) it.getString(nameIndex) ?: "" else ""
                val number = if (numberIndex != -1) it.getString(numberIndex) ?: "" else ""
                val photo = if (photoIndex != -1) it.getString(photoIndex) else null

                val normalized = ContactModel.normalizePhoneNumber(number)
                if (normalized.isNotEmpty() && !seenNumbers.contains(normalized)) {
                    seenNumbers.add(normalized)
                    val contact = ContactModel(id, name, number, photo)
                    if (contact.matchesQuery(searchQuery)) {
                        contactList.add(contact)
                    }
                }
            }
        }

        contactList
    }

    suspend fun resolveContactName(phoneNumber: String): String? = withContext(Dispatchers.IO) {
        if (!hasPermission() || phoneNumber.isBlank()) return@withContext null
        val normalizedTarget = ContactModel.normalizePhoneNumber(phoneNumber)

        val contacts = getContacts()
        val match = contacts.find {
            ContactModel.normalizePhoneNumber(it.phoneNumber) == normalizedTarget ||
                    it.phoneNumber.replace(Regex("[^0-9+]"), "") == phoneNumber.replace(Regex("[^0-9+]"), "")
        }
        match?.displayName
    }
}
