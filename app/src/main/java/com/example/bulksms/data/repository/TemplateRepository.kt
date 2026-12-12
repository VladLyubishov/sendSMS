package com.example.bulksms.data.repository

import com.example.bulksms.data.db.MessageTemplateDao
import com.example.bulksms.data.model.MessageTemplate
import kotlinx.coroutines.flow.Flow

class TemplateRepository(private val dao: MessageTemplateDao) {

    fun observeAll(): Flow<List<MessageTemplate>> = dao.observeAll()

    suspend fun getById(id: Long): MessageTemplate? = dao.getById(id)

    suspend fun create(title: String, content: String): Long =
        dao.insert(MessageTemplate(title = title.trim(), content = content.trim()))

    suspend fun update(template: MessageTemplate, title: String, content: String) =
        dao.update(template.copy(title = title.trim(), content = content.trim()))

    suspend fun delete(id: Long) = dao.deleteById(id)
}
