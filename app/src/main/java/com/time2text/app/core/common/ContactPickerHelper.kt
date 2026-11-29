package com.time2text.app.core.common

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

data class PickedContact(
    val displayName: String,
    val phoneNumber: String?,
    val email: String?
)

object ContactPickerHelper {

    fun readContactFromUri(context: Context, contactUri: Uri): PickedContact? {
        val resolver = context.contentResolver
        var contactId: String? = null
        var displayName = ""

        resolver.query(
            contactUri,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                if (idIdx >= 0) contactId = cursor.getString(idIdx)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
            }
        }

        val id = contactId ?: return null
        var phone: String? = null
        var email: String? = null

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(id),
            null
        )?.use { phoneCursor ->
            if (phoneCursor.moveToFirst()) {
                val numIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (numIdx >= 0) phone = phoneCursor.getString(numIdx)
            }
        }

        resolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
            "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?",
            arrayOf(id),
            null
        )?.use { emailCursor ->
            if (emailCursor.moveToFirst()) {
                val addrIdx = emailCursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                if (addrIdx >= 0) email = emailCursor.getString(addrIdx)
            }
        }

        return PickedContact(
            displayName = displayName,
            phoneNumber = phone?.trim(),
            email = email?.trim()
        )
    }
}
