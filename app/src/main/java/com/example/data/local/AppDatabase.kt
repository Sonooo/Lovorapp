package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CoupleStateEntity::class,
        TodoItemEntity::class,
        PingEventEntity::class,
        QuestionDeckEntity::class,
        QuestionEntity::class,
        DailyAnswerEntity::class,
        InboxThreadEntity::class,
        InboxReplyEntity::class,
        DrawingSnapshotEntity::class,
        DateIdeaEntity::class,
        GameStateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lovoraDao(): LovoraDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lovora_p2p.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
