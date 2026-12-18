package com.example.printing

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.DiscoveredPrinter
import com.example.data.PrintOrder
import com.example.data.Shop
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

object QrAndPrintHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.parseColor("#050B16") else Color.WHITE)
            }
        }
        return bitmap
    }

    suspend fun exportQrPosterPng(context: Context, shop: Shop): Result<File> = withContext(Dispatchers.IO) {
        try {
            val width = 1080
            val height = 1480
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#050B16"))

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B1C30")
            }
            canvas.drawRoundRect(84f, 110f, width - 84f, height - 110f, 64f, 64f, cardPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38BDF8")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawRoundRect(84f, 110f, width - 84f, height - 110f, 64f, 64f, borderPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F8FAFC")
                textSize = 58f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(shop.name, width / 2f, 245f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38BDF8")
                textSize = 35f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("امسح الباركود لرفع ملفك والطباعة فوراً", width / 2f, 325f, subPaint)

            val qrBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
            canvas.drawRoundRect((width - 740f) / 2f, 370f, (width + 740f) / 2f, 1110f, 44f, 44f, qrBgPaint)

            val qr = generateQrBitmap(shop.customerPortalUrl(), 680)
            canvas.drawBitmap(qr, (width - 680f) / 2f, 400f, null)

            val urlPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2DD4BF")
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(shop.customerPortalUrl(), width / 2f, 1185f, urlPaint)
            urlPaint.color = Color.parseColor("#CBD5E1")
            canvas.drawText("نظام مكتبتي للطباعة الذكية • بدون تثبيت تطبيق", width / 2f, 1255f, urlPaint)

            val outDir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(outDir, "qr_${shop.slug}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportQrPosterPdf(context: Context, shop: Shop): Result<File> = withContext(Dispatchers.IO) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawColor(Color.WHITE)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0284C7")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawRoundRect(36f, 36f, 559f, 806f, 24f, 24f, borderPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#050B16")
                textSize = 30f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(shop.name, 297.5f, 110f, titlePaint)

            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0284C7")
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("امسح رمز QR بكاميرا هاتفك لإرسال ملفك للطباعة", 297.5f, 155f, subtitlePaint)

            val qr = generateQrBitmap(shop.customerPortalUrl(), 360)
            canvas.drawBitmap(qr, (595f - 360f) / 2f, 200f, null)

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 13f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(shop.customerPortalUrl(), 297.5f, 610f, footerPaint)
            canvas.drawText("الموقع: ${shop.location} • الهاتف: ${shop.phone}", 297.5f, 650f, footerPaint)
            canvas.drawText("مدعوم بنظام مكتبتي للطباعة الجامعية", 297.5f, 740f, footerPaint)

            doc.finishPage(page)

            val outDir = File(context.filesDir, "exports").apply { mkdirs() }
            val outFile = File(outDir, "qr_poster_${shop.slug}.pdf")
            FileOutputStream(outFile).use { fos ->
                doc.writeTo(fos)
            }
            doc.close()
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printQrPoster(context: Context, shop: Shop) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val qrBitmap = generateQrBitmap(shop.customerPortalUrl(), 520)
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("QR_${shop.slug}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 28f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(shop.name, 297.5f, 120f, titlePaint)
                canvas.drawBitmap(qrBitmap, (595f - 360f) / 2f, 180f, null)
                val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.DKGRAY
                    textSize = 14f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(shop.customerPortalUrl(), 297.5f, 590f, subPaint)
                pdf.finishPage(page)
                try {
                    FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print("باركود ${shop.name}", adapter, PrintAttributes.Builder().build())
    }

    fun printTestPage(context: Context, shopName: String, printerLabel: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val info = PrintDocumentInfo.Builder("TestPrint_Mktbaa.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = PdfDocument()
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                val c = page.canvas
                c.drawColor(Color.WHITE)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = 24f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                c.drawText("صفحة اختبار الطباعة - نظام مكتبتي", 297.5f, 160f, p)
                val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.DKGRAY
                    textSize = 16f
                    textAlign = Paint.Align.CENTER
                }
                c.drawText("المكتبة: $shopName", 297.5f, 220f, body)
                c.drawText("الطابعة المختارة: $printerLabel", 297.5f, 260f, body)
                c.drawText("الحالة: جاهزة للطباعة بنجاح", 297.5f, 300f, body)
                pdf.finishPage(page)
                try {
                    FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print("طباعة تجريبية - $shopName", adapter, PrintAttributes.Builder().build())
    }

    suspend fun printOrderDocument(context: Context, order: PrintOrder, shopName: String) {
        val remoteFile = if (order.fileUrl.startsWith("http", ignoreCase = true)) {
            downloadToTemp(context, order.fileUrl, order.fileName)
        } else null

        withContext(Dispatchers.Main) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return@withContext
            val attrsBuilder = PrintAttributes.Builder()
                .setColorMode(
                    if (order.isColor) PrintAttributes.COLOR_MODE_COLOR
                    else PrintAttributes.COLOR_MODE_MONOCHROME
                )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                attrsBuilder.setDuplexMode(
                    if (order.isDuplex) PrintAttributes.DUPLEX_MODE_LONG_EDGE
                    else PrintAttributes.DUPLEX_MODE_NONE
                )
            }

            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val count = if (remoteFile != null && order.fileType == "pdf") {
                        try {
                            ParcelFileDescriptor.open(remoteFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                PdfRenderer(pfd).use { it.pageCount.coerceAtLeast(1) }
                            }
                        } catch (_: Exception) {
                            1
                        }
                    } else 1

                    val info = PrintDocumentInfo.Builder(order.fileName)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(count)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    try {
                        if (remoteFile != null && order.fileType == "pdf") {
                            remoteFile.inputStream().use { input ->
                                FileOutputStream(destination.fileDescriptor).use { output ->
                                    input.copyTo(output)
                                }
                            }
                        } else {
                            val pdf = PdfDocument()
                            val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                            val c = page.canvas
                            c.drawColor(Color.WHITE)
                            val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.BLACK
                                textSize = 24f
                                typeface = Typeface.DEFAULT_BOLD
                                textAlign = Paint.Align.CENTER
                            }
                            c.drawText("$shopName - طلب رقم #${order.orderNumber}", 297.5f, 110f, title)
                            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.DKGRAY
                                textSize = 15f
                                textAlign = Paint.Align.CENTER
                            }
                            c.drawText("الملف: ${order.fileName}", 297.5f, 170f, p)
                            c.drawText("الزبون: ${order.customerName} (${order.customerPhone})", 297.5f, 205f, p)
                            c.drawText(
                                "الصفحات: ${order.pageCount} | النسخ: ${order.copies} | ${if (order.isColor) "ملون" else "أبيض وأسود"} | ${if (order.isDuplex) "وجهين" else "وجه واحد"}",
                                297.5f,
                                240f,
                                p
                            )
                            c.drawText("التجليد: ${if (order.binding) "نعم" else "لا"} | المبلغ: ${order.totalPrice.toInt()} د.ع", 297.5f, 275f, p)
                            if (!order.notes.isNullOrBlank()) {
                                c.drawText("ملاحظات: ${order.notes}", 297.5f, 315f, p)
                            }
                            pdf.finishPage(page)
                            FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                            pdf.close()
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    }
                }
            }

            printManager.print("طلب #${order.orderNumber} - ${order.fileName}", adapter, attrsBuilder.build())
        }
    }

    private suspend fun downloadToTemp(context: Context, url: String, fileName: String): File? =
        withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val body = resp.body ?: return@withContext null
                    val target = File(context.cacheDir, "print_${fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}")
                    FileOutputStream(target).use { fos -> body.byteStream().copyTo(fos) }
                    target
                }
            } catch (_: Exception) {
                null
            }
        }

    fun observeNearbyPrinters(context: Context): Flow<List<DiscoveredPrinter>> = callbackFlow {
        val discovered = linkedMapOf<String, DiscoveredPrinter>()

        // 1. Scan attached USB-OTG printers (USB Class 7)
        try {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
            usbManager?.deviceList?.values?.forEach { dev ->
                val isPrinter = (0 until dev.interfaceCount).any { idx ->
                    dev.getInterface(idx).interfaceClass == UsbConstants.USB_CLASS_PRINTER
                }
                if (isPrinter) {
                    val key = "usb_${dev.deviceId}"
                    discovered[key] = DiscoveredPrinter(
                        id = key,
                        name = dev.productName ?: dev.deviceName,
                        connectionType = "USB-OTG",
                        address = dev.deviceName
                    )
                }
            }
        } catch (_: Exception) {
        }
        trySend(discovered.values.toList())

        // 2. Discover local Wi-Fi IPP printers via mDNS (NsdManager)
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String?) {}
            override fun onServiceFound(service: NsdServiceInfo?) {
                val name = service?.serviceName ?: return
                discovered["wifi_$name"] = DiscoveredPrinter(
                    id = "wifi_$name",
                    name = name,
                    connectionType = "Wi-Fi (IPP)",
                    address = service.serviceType ?: "_ipp._tcp."
                )
                trySend(discovered.values.toList())
            }
            override fun onServiceLost(service: NsdServiceInfo?) {
                val name = service?.serviceName ?: return
                discovered.remove("wifi_$name")
                trySend(discovered.values.toList())
            }
            override fun onDiscoveryStopped(serviceType: String?) {}
            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {}
        }

        val started = try {
            nsdManager?.discoverServices("_ipp._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
            true
        } catch (_: Exception) {
            false
        }

        awaitClose {
            if (started) {
                try {
                    nsdManager?.stopServiceDiscovery(listener)
                } catch (_: Exception) {
                }
            }
        }
    }
}
