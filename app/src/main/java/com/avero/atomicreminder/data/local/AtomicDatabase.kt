package com.avero.atomicreminder.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.avero.atomicreminder.data.local.dao.FocusSessionDao
import com.avero.atomicreminder.data.local.dao.HabitCheckInDao
import com.avero.atomicreminder.data.local.dao.HabitDao
import com.avero.atomicreminder.data.local.dao.ReminderDao
import com.avero.atomicreminder.data.local.entity.FocusSessionEntity
import com.avero.atomicreminder.data.local.entity.HabitCheckInEntity
import com.avero.atomicreminder.data.local.entity.HabitEntity
import com.avero.atomicreminder.data.local.entity.ReminderEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitCheckInEntity::class,
        ReminderEntity::class,
        FocusSessionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AtomicDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun checkInDao(): HabitCheckInDao
    abstract fun reminderDao(): ReminderDao
    abstract fun focusSessionDao(): FocusSessionDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN lastFiredDueMillis INTEGER")
            }
        }

        fun create(context: Context): AtomicDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AtomicDatabase::class.java,
                "atomic_reminder.db",
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
