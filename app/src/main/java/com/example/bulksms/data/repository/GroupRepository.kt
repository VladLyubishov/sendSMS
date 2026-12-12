package com.example.bulksms.data.repository

import com.example.bulksms.data.db.ContactGroupDao
import com.example.bulksms.data.db.GroupContactDao
import com.example.bulksms.data.model.ContactGroup
import com.example.bulksms.data.model.DeviceContact
import com.example.bulksms.data.model.GroupContact
import com.example.bulksms.data.model.GroupWithCount
import kotlinx.coroutines.flow.Flow

class GroupRepository(
    private val groupDao: ContactGroupDao,
    private val contactDao: GroupContactDao
) {

    fun observeGroupsWithCounts(): Flow<List<GroupWithCount>> = groupDao.observeAllWithCounts()

    fun observeGroup(id: Long): Flow<ContactGroup?> = groupDao.observeById(id)

    fun observeContacts(groupId: Long): Flow<List<GroupContact>> = contactDao.observeForGroup(groupId)

    suspend fun createGroup(name: String): Long =
        groupDao.insert(ContactGroup(name = name.trim()))

    suspend fun renameGroup(group: ContactGroup, newName: String) =
        groupDao.update(group.copy(name = newName.trim()))

    suspend fun deleteGroup(group: ContactGroup) = groupDao.delete(group)

    /** @return true, если контакт добавлен; false — если такой номер уже есть в группе. */
    suspend fun addContact(groupId: Long, phoneNumber: String, displayName: String?): Boolean {
        val id = contactDao.insert(
            GroupContact(
                groupId = groupId,
                phoneNumber = phoneNumber,
                displayName = displayName?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
        return id != -1L
    }

    suspend fun addContacts(groupId: Long, contacts: List<DeviceContact>): Int {
        if (contacts.isEmpty()) return 0
        val rows = contacts.map { contact ->
            GroupContact(
                groupId = groupId,
                phoneNumber = contact.phoneNumber,
                displayName = contact.name.takeIf { it.isNotBlank() }
            )
        }
        return contactDao.insertAll(rows).count { it != -1L }
    }

    suspend fun removeContact(contactId: Long) = contactDao.deleteById(contactId)

    suspend fun getNumbers(groupId: Long): List<String> = contactDao.getNumbers(groupId)

    suspend fun contactCount(groupId: Long): Int = contactDao.count(groupId)
}
