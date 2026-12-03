package com.example.fileshifter.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.fileshifter.data.local.dao.HistorialDao
import com.example.fileshifter.data.local.dao.ReferenciaDao
import com.example.fileshifter.data.local.entity.HistorialEntity
import com.example.fileshifter.data.local.entity.ReferenciaEntity

@Database(entities = [HistorialEntity::class, ReferenciaEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historialDao(): HistorialDao

    abstract fun referenciaDao(): ReferenciaDao

    companion object {
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `referencia` (" +
                        "`doi` TEXT NOT NULL, " +
                        "`titulo` TEXT NOT NULL, " +
                        "`autores` TEXT NOT NULL, " +
                        "`anio` TEXT NOT NULL, " +
                        "`fuente` TEXT NOT NULL, " +
                        "`tipo` TEXT NOT NULL, " +
                        "`guardadoEn` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`doi`))"
                )
            }
        }

        /** La version 3 guarda la copia publica del archivo (Documentos/FileShifter). */
        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `historial` ADD COLUMN `publica` TEXT")
            }
        }

        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "fileshifter.db"
            )
                .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
                .build()
                .also { instancia = it }
        }
    }
}
