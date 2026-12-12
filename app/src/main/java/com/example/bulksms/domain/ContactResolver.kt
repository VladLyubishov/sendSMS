package com.example.bulksms.domain

import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.Phone
import com.example.bulksms.data.model.DeviceContact
import com.example.bulksms.util.PhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Чтение телефонной книги устройства через ContactsContract. */
class ContactResolver(private val context: Context) {

    suspend fun loadContacts(): List<DeviceContact> = withContext(Dispatchers.IO) {
        val result = mutableListOf<DeviceContact>()
        val projection = arrayOf(Phone._ID, Phone.DISPLAY_NAME, Phone.NUMBER)

        context.contentResolver.query(
            Phone.CONTENT_URI,
            projection,
            null,
            null,
            null
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(Phone._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(Phone.DISPLAY_NAME)
            val numberColumn = cursor.getColumnIndexOrThrow(Phone.NUMBER)

            while (cursor.moveToNext()) {
                val rawNumber = cursor.getString(numberColumn) ?: continue
                val number = PhoneUtils.normalize(rawNumber)
                if (!PhoneUtils.isValid(number)) continue
                val name = cursor.getString(nameColumn)?.trim().orEmpty()
                result += DeviceContact(
                    id = cursor.getLong(idColumn),
                    name = name.ifEmpty { number },
                    phoneNumber = number
                )
            }
        }

        result
            .distinctBy { it.phoneNumber }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }
    }
}
