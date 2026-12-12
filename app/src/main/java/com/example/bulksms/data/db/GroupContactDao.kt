package com.example.bulksms.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.bulksms.data.model.GroupContact
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupContactDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(contact: GroupContact): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(contacts: List<GroupContact>): List<Long>

    @Query(
        """
        SELECT * FROM group_contacts
        WHERE groupId = :groupId
        ORDER BY COALESCE(displayName, phoneNumber) COLLATE NOCASE ASC
        """
    )
    fun observeForGroup(groupId: Long): Flow<List<GroupContact>>

    @Query("SELECT phoneNumber FROM group_contacts WHERE groupId = :groupId")
    suspend fun getNumbers(groupId: Long): List<String>

    @Query("SELECT COUNT(*) FROM group_contacts WHERE groupId = :groupId")
    suspend fun count(groupId: Long): Int

    @Query("DELETE FROM group_contacts WHERE id = :id")
    suspend fun deleteById(id: Long)
}
