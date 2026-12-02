package com.example.simplepdf

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/** Base de datos: guarda nombre y ruta de cada PDF guardado. */
class Db(c: Context) : SQLiteOpenHelper(c, "pdfs.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE docs(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, path TEXT)")
    }
    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {}
    fun add(name: String, path: String) {
        writableDatabase.insert("docs", null, ContentValues().apply {
            put("name", name); put("path", path)
        })
    }
    fun all(): List<Triple<Long, String, String>> {
        val out = mutableListOf<Triple<Long, String, String>>()
        readableDatabase.rawQuery("SELECT id,name,path FROM docs ORDER BY id DESC", null).use {
            while (it.moveToNext()) out.add(Triple(it.getLong(0), it.getString(1), it.getString(2)))
        }
        return out
    }
    fun delete(id: Long) { writableDatabase.delete("docs", "id=?", arrayOf(id.toString())) }
}

class MainActivity : Activity() {
    private lateinit var db: Db
    private lateinit var list: ListView
    private var renderer: PdfRenderer? = null
    private var pfd: ParcelFileDescriptor? = null
    private val current by lazy { File(cacheDir, "current.pdf") }
    private var currentName = "documento.pdf"
    private var hasDoc = false

    private val REQ_OPEN = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Db(this)

        fun btn(t: String, a: () -> Unit) = Button(this).apply {
            text = t; textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { a() }
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(btn("Abrir") { openPicker() })
            addView(btn("Guardar") { save() })
            addView(btn("Imprimir") { print() })
            addView(btn("Guardados") { library() })
        }
        list = ListView(this).apply {
            divider = null
            setBackgroundColor(Color.LTGRAY)
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar)
            addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        })

        intent?.data?.let { loadUri(it) }
    }

    private fun openPicker() {
        startActivityForResult(
            android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(android.content.Intent.CATEGORY_OPENABLE)
                type = "application/pdf"
            }, REQ_OPEN
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_OPEN && resultCode == RESULT_OK) data?.data?.let { loadUri(it) }
    }

    private fun loadUri(uri: Uri) {
        try {
            contentResolver.query(uri, null, null, null, null)?.use {
                if (it.moveToFirst()) {
                    val i = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (i >= 0) currentName = it.getString(i)
                }
            }
            contentResolver.openInputStream(uri)!!.use { i ->
                FileOutputStream(current).use { o -> i.copyTo(o) }
            }
            show(current)
        } catch (e: Exception) {
            toast("No se pudo abrir: ${e.message}")
        }
    }

    private fun show(f: File) {
        try {
            renderer?.close(); pfd?.close()
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd!!)
            hasDoc = true
            val r = renderer!!
            val w = resources.displayMetrics.widthPixels
            list.adapter = object : BaseAdapter() {
                override fun getCount() = r.pageCount
                override fun getItem(p: Int) = p
                override fun getItemId(p: Int) = p.toLong()
                override fun getView(p: Int, v: View?, parent: ViewGroup): View {
                    val iv = (v as? ImageView) ?: ImageView(this@MainActivity).apply {
                        setBackgroundColor(Color.WHITE)
                        setPadding(0, 0, 0, 6)
                    }
                    synchronized(r) {
                        r.openPage(p).use { page ->
                            val h = w * page.height / page.width
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            iv.setImageBitmap(bmp)
                            iv.layoutParams = AbsListView.LayoutParams(w, h)
                        }
                    }
                    return iv
                }
            }
        } catch (e: Exception) {
            hasDoc = false
            toast("PDF no válido: ${e.message}")
        }
    }

    private fun save() {
        if (!hasDoc) return toast("Abre un PDF primero")
        val dir = File(filesDir, "pdfs").apply { mkdirs() }
        val dest = File(dir, "${System.currentTimeMillis()}.pdf")
        current.copyTo(dest, overwrite = true)
        db.add(currentName, dest.absolutePath)
        toast("Guardado en la base de datos")
    }

    private fun library() {
        val docs = db.all()
        if (docs.isEmpty()) return toast("No hay PDFs guardados")
        val d = AlertDialog.Builder(this)
            .setTitle("Guardados (mantén pulsado para borrar)")
            .setItems(docs.map { it.second }.toTypedArray()) { _, i ->
                currentName = docs[i].second
                File(docs[i].third).copyTo(current, overwrite = true)
                show(current)
            }.create()
        d.show()
        d.listView.setOnItemLongClickListener { _, _, i, _ ->
            File(docs[i].third).delete(); db.delete(docs[i].first)
            d.dismiss(); toast("Eliminado"); true
        }
    }

    private fun print() {
        if (!hasDoc) return toast("Abre un PDF primero")
        val pages = renderer!!.pageCount
        val file = current
        val name = currentName
        (getSystemService(PRINT_SERVICE) as PrintManager).print(name, object : PrintDocumentAdapter() {
            override fun onLayout(
                old: PrintAttributes?, new: PrintAttributes?, cancel: CancellationSignal?,
                cb: LayoutResultCallback, extras: Bundle?
            ) {
                if (cancel?.isCanceled == true) { cb.onLayoutCancelled(); return }
                cb.onLayoutFinished(
                    PrintDocumentInfo.Builder(name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(pages).build(), true
                )
            }
            override fun onWrite(
                p: Array<PageRange>, dest: ParcelFileDescriptor,
                cancel: CancellationSignal?, cb: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { i ->
                        FileOutputStream(dest.fileDescriptor).use { o -> i.copyTo(o) }
                    }
                    cb.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) { cb.onWriteFailed(e.message) }
            }
        }, null)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    override fun onDestroy() { renderer?.close(); pfd?.close(); super.onDestroy() }
}
