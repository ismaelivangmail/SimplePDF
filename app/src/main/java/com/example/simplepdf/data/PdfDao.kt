package com.example.simplepdf.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface PdfDao {
    @Query("SELECT * FROM pdfs ORDER BY fecha DESC")
    fun listar(): List<PdfDoc>

    @Insert
    fun insertar(doc: PdfDoc): Long

    @Query("SELECT * FROM pdfs WHERE ruta = :ruta LIMIT 1")
    fun porRuta(ruta: String): PdfDoc?

    @Delete
    fun eliminar(doc: PdfDoc)
}
