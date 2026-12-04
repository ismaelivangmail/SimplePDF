package com.example.simplepdf.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un PDF guardado en la base de datos propia de la app.
 * El archivo se copia a la carpeta interna de la app y aquí
 * solo guardamos su nombre, su ruta interna, su tamaño y la fecha.
 */
@Entity(tableName = "pdfs")
data class PdfDoc(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val ruta: String,
    val tamano: Long,
    val fecha: Long
)
