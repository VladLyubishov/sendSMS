package com.example.bulksms.data.model

/** Контакт, прочитанный из телефонной книги устройства. */
data class DeviceContact(
    val id: Long,
    val name: String,
    val phoneNumber: String
)
