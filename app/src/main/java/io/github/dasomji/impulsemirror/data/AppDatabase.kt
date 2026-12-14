package io.github.dasomji.impulsemirror.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** On-device store. Schema changes ship with a Room migration and an exported schema (`app/schemas`). */
@Database(entities = [TargetEntity::class, ReachEntity::class, TrackingPeriodEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun targets(): TargetDao

    abstract fun reaches(): ReachDao

    companion object {
        fun build(context: Context): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "impulse-mirror.db").build()
    }
}
