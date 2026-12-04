package com.example.simplepdf

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.print.PrintManager
import android.provider.OpenableColumns
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.simplepdf.data.AppDatabase
import com.example.simplepdf.data.PdfDoc
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var imgPagina: ImageView
    private lateinit var txtPagina: TextView
    private lateinit var txtTitulo: TextView
    private lateinit var listaGuardados: ListView

    private var renderer: PdfRenderer? = null
    private var descriptor: ParcelFileDescriptor? = null
    private var archivoActual: File? = null
    private var paginaActual = 0
    private var totalPaginas = 0
    private var guardados = listOf<PdfDoc>()

    // Selector de archivos: solo PDF.
    private val abrirPdf = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            abrirUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        imgPagina = findViewById(R.id.imgPagina)
        txtPagina = findViewById(R.id.txtPagina)
        txtTitulo = findViewById(R.id.txtTitulo)
        listaGuardados = findViewById(R.id.listaGuardados)

        findViewById<Button>(R.id.btnAbrir).setOnClickListener {
            abrirPdf.launch(arrayOf("application/pdf"))
        }
        findViewById<Button>(R.id.btnGuardar).setOnClickListener { guardarActual() }
        findViewById<Button>(R.id.btnImprimir).setOnClickListener { imprimirActual() }
        findViewById<Button>(R.id.btnAnterior).setOnClickListener {
            if (paginaActual > 0) mostrarPagina(paginaActual - 1)
        }
        findViewById<Button>(R.id.btnSiguiente).setOnClickListener {
            if (paginaActual + 1 < totalPaginas) mostrarPagina(paginaActual + 1)
        }

        listaGuardados.setOnItemClickListener { _, _, posicion, _ ->
            val doc = guardados[posicion]
            abrirArchivo(File(doc.ruta))
        }

        cargarGuardados()
    }

    override fun onDestroy() {
        cerrarRenderer()
        super.onDestroy()
    }

    private fun abrirUri(uri: Uri) {
        val nombre = nombreDeUri(uri) ?: "documento.pdf"
        val carpeta = File(filesDir, "pdfs").apply { mkdirs() }
        val destino = File(carpeta, nombre)
        try {
            contentResolver.openInputStream(uri)?.use { entrada ->
                FileOutputStream(destino).use { salida ->
                    entrada.copyTo(salida)
                }
            }
            // Al abrir, también se guarda en la BD propia de la app.
            guardarEnBd(destino)
            abrirArchivo(destino)
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo abrir el PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun abrirArchivo(archivo: File) {
        if (!archivo.exists()) {
            Toast.makeText(this, "El archivo ya no existe", Toast.LENGTH_SHORT).show()
            return
        }
        cerrarRenderer()
        try {
            descriptor = ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(descriptor!!)
            archivoActual = archivo
            totalPaginas = renderer!!.pageCount
            txtTitulo.text = archivo.name
            mostrarPagina(0)
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo leer el PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun mostrarPagina(indice: Int) {
        val r = renderer ?: return
        paginaActual = indice
        // No usar .use con PdfRenderer.Page: Page solo tiene close(),
        // no es Closeable, y .use no compila ("Compilation error"
        // en :app:compileDebugKotlin). Se cierra a mano en finally.
        val pagina = r.openPage(indice)
        try {
            val bitmap = Bitmap.createBitmap(
                pagina.width, pagina.height, Bitmap.Config.ARGB_8888
            )
            pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            imgPagina.setImageBitmap(bitmap)
        } finally {
            pagina.close()
        }
        txtPagina.text = "Página ${indice + 1} de $totalPaginas"
    }

    private fun guardarActual() {
        val archivo = archivoActual
        if (archivo == null) {
            Toast.makeText(this, "Primero abre un PDF", Toast.LENGTH_SHORT).show()
            return
        }
        guardarEnBd(archivo)
        Toast.makeText(this, "Guardado en la app", Toast.LENGTH_SHORT).show()
    }

    private fun guardarEnBd(archivo: File) {
        val dao = AppDatabase.obtener(this).pdfDao()
        if (dao.porRuta(archivo.absolutePath) == null) {
            dao.insertar(
                PdfDoc(
                    nombre = archivo.name,
                    ruta = archivo.absolutePath,
                    tamano = archivo.length(),
                    fecha = System.currentTimeMillis()
                )
            )
            cargarGuardados()
        }
    }

    private fun cargarGuardados() {
        guardados = AppDatabase.obtener(this).pdfDao().listar()
        val nombres = guardados.map { it.nombre }
        listaGuardados.adapter = ArrayAdapter(
            this, android.R.layout.simple_list_item_1, nombres
        )
    }

    private fun imprimirActual() {
        val archivo = archivoActual
        if (archivo == null) {
            Toast.makeText(this, "Primero abre un PDF", Toast.LENGTH_SHORT).show()
            return
        }
        val manager = getSystemService(PRINT_SERVICE) as PrintManager
        manager.print("PDF - ${archivo.name}", PdfPrintAdapter(this, archivo), null)
        Toast.makeText(this, "Enviado a imprimir", Toast.LENGTH_SHORT).show()
    }

    private fun nombreDeUri(uri: Uri): String? {
        var nombre: String? = null
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val indice = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && indice >= 0) {
                nombre = cursor.getString(indice)
            }
        }
        return nombre ?: uri.lastPathSegment
    }

    private fun cerrarRenderer() {
        try { renderer?.close() } catch (_: Exception) {}
        try { descriptor?.close() } catch (_: Exception) {}
        renderer = null
        descriptor = null
    }
}
