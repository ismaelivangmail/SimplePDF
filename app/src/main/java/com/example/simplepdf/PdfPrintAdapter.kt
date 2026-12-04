package com.example.simplepdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import java.io.File
import java.io.FileOutputStream

/**
 * Adaptador simple para imprimir un PDF con el PrintManager de Android.
 * Dibuja cada página del PDF original en una página impresa.
 */
class PdfPrintAdapter(
    private val context: Context,
    private val archivoPdf: File
) : PrintDocumentAdapter() {

    private var totalPaginas = 0

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?
    ) {
        // No usar .use con PdfRenderer ni con Page: solo tienen
        // close(), y .use no compila en :app:compileDebugKotlin.
        val pfd = ParcelFileDescriptor.open(archivoPdf, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        try {
            totalPaginas = renderer.pageCount
        } finally {
            renderer.close()
        }
        val info = PrintDocumentInfo.Builder(archivoPdf.name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(totalPaginas)
            .build()
        callback?.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?
    ) {
        val documento = PdfDocument()
        var renderer: PdfRenderer? = null
        try {
            val pfd = ParcelFileDescriptor.open(archivoPdf, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            for (i in 0 until renderer.pageCount) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onWriteCancelled()
                    return
                }
                val pagina = renderer.openPage(i)
                try {
                    val ancho = pagina.width
                    val alto = pagina.height
                    val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
                    pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    val infoPagina = PdfDocument.PageInfo.Builder(ancho, alto, i).create()
                    val paginaPdf = documento.startPage(infoPagina)
                    paginaPdf.canvas.drawBitmap(bitmap, 0f, 0f, null)
                    documento.finishPage(paginaPdf)
                    bitmap.recycle()
                } finally {
                    pagina.close()
                }
            }
            destination?.fileDescriptor?.let { fd ->
                FileOutputStream(fd).use { salida ->
                    documento.writeTo(salida)
                }
            }
            callback?.onWriteFinished(PageRange.ALL_PAGES)
        } catch (e: Exception) {
            callback?.onWriteFailed(e.message)
        } finally {
            try { renderer?.close() } catch (_: Exception) {}
            documento.close()
        }
    }
}
