package com.time2text.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ScheduledMessageEntity::class,
        MessageTemplateEntity::class,
        DeliveryLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class Time2TextDatabase : RoomDatabase() {

    abstract fun scheduledMessageDao(): ScheduledMessageDao
    abstract fun messageTemplateDao(): MessageTemplateDao
    abstract fun deliveryLogDao(): DeliveryLogDao

    companion object {
        const val DATABASE_NAME = "time2text_db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE scheduled_messages ADD COLUMN emailSubject TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE scheduled_messages ADD COLUMN repeatIntervalDays INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        fun create(context: Context): Time2TextDatabase {
            lateinit var instance: Time2TextDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                Time2TextDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            instance.messageTemplateDao()
                                .insertAll(DatabaseSeeder.defaultBuiltInTemplates())
                        }
                    }
                })
                .build()
            return instance
        }
    }
}
