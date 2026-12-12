package com.example.bulksms.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.bulksms.data.model.ContactGroup
import com.example.bulksms.data.model.GroupWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactGroupDao {

    @Insert
    suspend fun insert(group: ContactGroup): Long

    @Update
    suspend fun update(group: ContactGroup)

    @Delete
    suspend fun delete(group: ContactGroup)

    @Query("SELECT * FROM contact_groups ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ContactGroup>>

    @Query("SELECT * FROM contact_groups WHERE id = :id")
    suspend fun getById(id: Long): ContactGroup?

    @Query("SELECT * FROM contact_groups WHERE id = :id")
    fun observeById(id: Long): Flow<ContactGroup?>

    @Query(
        """
        SELECT g.id AS id,
               g.name AS name,
               g.createdAt AS createdAt,
               COUNT(c.id) AS contactCount
        FROM contact_groups g
        LEFT JOIN group_contacts c ON c.groupId = g.id
        GROUP BY g.id, g.name, g.createdAt
        ORDER BY g.name COLLATE NOCASE ASC
        """
    )
    fun observeAllWithCounts(): Flow<List<GroupWithCount>>
}
