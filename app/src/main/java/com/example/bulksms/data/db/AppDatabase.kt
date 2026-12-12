package com.example.bulksms.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.bulksms.data.model.ContactGroup
import com.example.bulksms.data.model.GroupContact
import com.example.bulksms.data.model.MessageHistory
import com.example.bulksms.data.model.MessageTemplate
import com.example.bulksms.security.DbPassphraseStore
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        ContactGroup::class,
        GroupContact::class,
        MessageTemplate::class,
        MessageHistory::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun contactGroupDao(): ContactGroupDao
    abstract fun groupContactDao(): GroupContactDao
    abstract fun messageTemplateDao(): MessageTemplateDao
    abstract fun messageHistoryDao(): MessageHistoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: run {
                    // Нативная библиотека SQLCipher должна быть загружена до
                    // создания фабрики открытия базы.
                    System.loadLibrary("sqlcipher")
                    val passphrase = DbPassphraseStore.getOrCreate(context.applicationContext)
                    Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        "bulk_sms.db"
                    )
                        .openHelperFactory(SupportOpenHelperFactory(passphrase))
                        .build()
                        .also { instance = it }
                }
            }
    }
}
