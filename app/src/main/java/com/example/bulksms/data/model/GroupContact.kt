package com.example.bulksms.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "group_contacts",
    foreignKeys = [
        ForeignKey(
            entity = ContactGroup::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("groupId"),
        Index(value = ["groupId", "phoneNumber"], unique = true)
    ]
)
data class GroupContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupId: Long,
    val phoneNumber: String,
    val displayName: String? = null
)
