package com.example.bulksms.data.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contact_groups")
data class ContactGroup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Группа вместе с количеством контактов — для списка групп. */
data class GroupWithCount(
    @Embedded val group: ContactGroup,
    val contactCount: Int
)
