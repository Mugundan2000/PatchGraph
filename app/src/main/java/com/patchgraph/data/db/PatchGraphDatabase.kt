package com.patchgraph.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PanelEntity::class,
        PortEntity::class,
        ConnectionEntity::class,
        MaintenanceLogEntity::class,
        PortSearchFtsEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PatchGraphDatabase : RoomDatabase() {
    abstract fun panelDao(): PanelDao
    abstract fun portDao(): PortDao
    abstract fun searchDao(): SearchDao

    companion object {
        private const val DATABASE_NAME = "patchgraph.db"

        fun create(context: Context): PatchGraphDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PatchGraphDatabase::class.java,
                DATABASE_NAME
            ).build()
        }
    }
}
