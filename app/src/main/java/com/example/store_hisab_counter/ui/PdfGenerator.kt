package com.example.store_hisab_counter.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.example.store_hisab_counter.data.Customer
import com.example.store_hisab_counter.data.Transaction
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

// Improved wrapText function that handles long words and prevents overlapping
fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
    val lines = mutableListOf<String>()
    var remainingText = text
    if (remainingText.isEmpty()) return lines
    
    while (remainingText.isNotEmpty()) {
        val charsCount = paint.breakText(remainingText, true, maxWidth, null)
        if (charsCount <= 0) break
        
        var breakPos = charsCount
        if (breakPos < remainingText.length) {
            val lastSpace = remainingText.substring(0, breakPos).lastIndexOf(' ')
            if (lastSpace != -1) {
                breakPos = lastSpace + 1
            }
        }
        
        lines.add(remainingText.substring(0, breakPos).trim())
        remainingText = remainingText.substring(breakPos).trim()
    }
    return lines
}

fun generatePdf(context: Context, customer: Customer, transactions: List<Transaction>) {
    val pdfDocument = PdfDocument()
    val paint = Paint()
    val titlePaint = Paint()

    val pageWidth = 595
    val pageHeight = 842
    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
    var page = pdfDocument.startPage(pageInfo)
    var canvas: Canvas = page.canvas

    // Header Background
    val headerPaint = Paint()
    headerPaint.color = Color.parseColor("#0277BD")
    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 80f, headerPaint)

    titlePaint.textAlign = Paint.Align.CENTER
    titlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    titlePaint.textSize = 24f
    titlePaint.color = Color.WHITE
    canvas.drawText("লেনদেনের বিবরণ", 297f, 50f, titlePaint)

    // Customer Info
    val infoBgPaint = Paint()
    infoBgPaint.color = Color.parseColor("#F5F5F5")
    canvas.drawRect(40f, 90f, (pageWidth - 40).toFloat(), 160f, infoBgPaint)

    paint.textSize = 14f
    paint.color = Color.BLACK
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText("গ্রাহক: ${customer.name}", 60f, 115f, paint)
    
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    canvas.drawText("মোবাইল: ${customer.phone}", 60f, 135f, paint)
    
    val balanceText = if (customer.balance >= 0) "পাবো: ৳ ${formatBengali(customer.balance)}" 
                      else "দেবো: ৳ ${formatBengali(customer.balance)}"
    paint.color = if (customer.balance >= 0) Color.parseColor("#388E3C") else Color.parseColor("#D32F2F")
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText(balanceText, (pageWidth - 210).toFloat(), 125f, paint)

    var yPos = 180f
    
    // Table Header
    val tableHeaderPaint = Paint()
    tableHeaderPaint.color = Color.parseColor("#EEEEEE")
    canvas.drawRect(40f, yPos - 20f, 555f, yPos + 10f, tableHeaderPaint)

    val linePaint = Paint()
    linePaint.color = Color.BLACK
    linePaint.strokeWidth = 1f
    canvas.drawLine(40f, yPos - 20f, 555f, yPos - 20f, linePaint)
    canvas.drawLine(40f, yPos - 20f, 40f, yPos + 10f, linePaint)
    canvas.drawLine(135f, yPos - 20f, 135f, yPos + 10f, linePaint)
    canvas.drawLine(335f, yPos - 20f, 335f, yPos + 10f, linePaint)
    canvas.drawLine(445f, yPos - 20f, 445f, yPos + 10f, linePaint)
    canvas.drawLine(555f, yPos - 20f, 555f, yPos + 10f, linePaint)
    canvas.drawLine(40f, yPos + 10f, 555f, yPos + 10f, linePaint)

    paint.color = Color.BLACK
    paint.textSize = 13f
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    canvas.drawText("তারিখ", 45f, yPos, paint)
    canvas.drawText("বিবরণ ও ছবি", 140f, yPos, paint)
    canvas.drawText("দিলাম", 340f, yPos, paint)
    canvas.drawText("পেলাম", 450f, yPos, paint)
    
    yPos += 10f 
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    val dateFormat = SimpleDateFormat("dd/MM/yy", Locale("bn", "BD"))

    // Sort transactions so most recent ones are at the top
    val sortedTransactions = transactions.sortedByDescending { it.date }

    sortedTransactions.forEach { transaction ->
        val dateText = dateFormat.format(transaction.date)
        val gaveText = if (transaction.gave > 0) formatBengali(transaction.gave) else "০.০০"
        val gotText = if (transaction.got > 0) formatBengali(transaction.got) else "০.০০"
        
        val dateLines = wrapText(dateText, paint, 90f)
        val descLines = wrapText(transaction.description, paint, 195f)
        
        // Calculate row height considering image if present
        var imageBitmap: Bitmap? = null
        var imageRowExtra = 0f
        if (transaction.imagePath != null) {
            val file = File(transaction.imagePath)
            if (file.exists()) {
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                imageBitmap = BitmapFactory.decodeFile(transaction.imagePath, options)
                if (imageBitmap != null) {
                    imageRowExtra = 60f // Height for thumbnail
                }
            }
        }

        val textLinesHeight = maxOf(dateLines.size, descLines.size) * 18f
        val rowHeight = maxOf(textLinesHeight + imageRowExtra, 30f) + 20f
        
        // Check if we need a new page
        if (yPos + rowHeight > pageHeight - 60) {
            pdfDocument.finishPage(page)
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            yPos = 40f
        }

        val rowStartY = yPos
        val rowEndY = rowStartY + rowHeight

        // Draw Date
        paint.color = Color.DKGRAY
        var currentY = rowStartY + 15f
        dateLines.forEach { line ->
            canvas.drawText(line, 45f, currentY, paint)
            currentY += 18f
        }

        // Draw Description
        paint.color = Color.BLACK
        currentY = rowStartY + 15f
        descLines.forEach { line ->
            canvas.drawText(line, 140f, currentY, paint)
            currentY += 18f
        }

        // Draw Image Thumbnail if exists
        if (imageBitmap != null) {
            val scale = 50f / imageBitmap.height.toFloat()
            val imgWidth = imageBitmap.width * scale
            val imgDestRect = android.graphics.RectF(140f, currentY, 140f + imgWidth, currentY + 50f)
            canvas.drawBitmap(imageBitmap, null, imgDestRect, null)
        }

        // Draw Dilam
        paint.color = Color.parseColor("#388E3C")
        canvas.drawText(gaveText, 340f, rowStartY + 15f, paint)

        // Draw Pelam
        paint.color = Color.parseColor("#D32F2F")
        canvas.drawText(gotText, 450f, rowStartY + 15f, paint)

        // Draw Grid Lines
        linePaint.color = Color.BLACK
        canvas.drawLine(40f, rowEndY, 555f, rowEndY, linePaint)
        canvas.drawLine(40f, rowStartY, 40f, rowEndY, linePaint)
        canvas.drawLine(135f, rowStartY, 135f, rowEndY, linePaint)
        canvas.drawLine(335f, rowStartY, 335f, rowEndY, linePaint)
        canvas.drawLine(445f, rowStartY, 445f, rowEndY, linePaint)
        canvas.drawLine(555f, rowStartY, 555f, rowEndY, linePaint)
        
        yPos = rowEndY
    }

    // Totals
    if (yPos + 60 > pageHeight) {
        pdfDocument.finishPage(page)
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas
        yPos = 40f
    }

    val totalGave = transactions.sumOf { it.gave }
    val totalGot = transactions.sumOf { it.got }
    
    val footerBgPaint = Paint()
    footerBgPaint.color = Color.parseColor("#E3F2FD")
    canvas.drawRect(40f, yPos, 555f, yPos + 40f, footerBgPaint)
    
    canvas.drawLine(40f, yPos, 40f, yPos + 40f, linePaint)
    canvas.drawLine(135f, yPos, 135f, yPos + 40f, linePaint)
    canvas.drawLine(335f, yPos, 335f, yPos + 40f, linePaint)
    canvas.drawLine(445f, yPos, 445f, yPos + 40f, linePaint)
    canvas.drawLine(555f, yPos, 555f, yPos + 40f, linePaint)
    canvas.drawLine(40f, yPos + 40f, 555f, yPos + 40f, linePaint)

    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    paint.color = Color.BLACK
    canvas.drawText("মোট", 140f, yPos + 25f, paint)
    paint.color = Color.parseColor("#388E3C")
    canvas.drawText(formatBengali(totalGave), 340f, yPos + 25f, paint)
    paint.color = Color.parseColor("#D32F2F")
    canvas.drawText(formatBengali(totalGot), 450f, yPos + 25f, paint)

    pdfDocument.finishPage(page)

    val fileName = "Transaction_${customer.name}_${System.currentTimeMillis()}.pdf"
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri: Uri? = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri).use { os -> os?.let { pdfDocument.writeTo(it) } }
                Toast.makeText(context, "PDF ডাউনলোড ফোল্ডারে সেভ হয়েছে", Toast.LENGTH_LONG).show()
            }
        } else {
            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(context, "PDF ডাউনলোড ফোল্ডারে সেভ হয়েছে", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
    } finally {
        pdfDocument.close()
    }
}
