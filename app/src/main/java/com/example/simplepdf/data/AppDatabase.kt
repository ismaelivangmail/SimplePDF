package com.example.simplepdf.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PdfDoc::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pdfDao(): PdfDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        fun obtener(context: Context): AppDatabase {
            return instancia ?: synchronized(this) {
                val db = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "simplepdf.db"
                )
                    // App simple: consultas en el hilo principal.
                    // Para una app grande, usa corrutinas en vez de esto.
                    .allowMainThreadQueries()
                    .build()
                instancia = db
                db
            }
        }
    }
}
