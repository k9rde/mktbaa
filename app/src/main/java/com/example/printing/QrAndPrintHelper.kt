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
import com.example.data.findActivity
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
import java.util.UUID
import java.util.concurrent.TimeUnit

object QrAndPrintHelper {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val darkColor = Color.parseColor("#050B16")
        val lightColor = Color.WHITE
        val pixels = IntArray(sizePx * sizePx)
        var offset = 0
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) darkColor else lightColor
            }
            offset += sizePx
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        return bitmap
    }

    suspend fun exportQrPosterPng(context: Context, shop: Shop): Result<File> = withContext(Dispatchers.IO) {
        var bmp: Bitmap? = null
        var qr: Bitmap? = null
        try {
            val width = 1080
            val height = 1480
            bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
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

            qr = generateQrBitmap(shop.customerPortalUrl(), 680)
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
        } finally {
            if (qr != null && !qr.isRecycled) qr.recycle()
            if (bmp != null && !bmp.isRecycled) bmp.recycle()
        }
    }

    suspend fun exportQrPosterPdf(context: Context, shop: Shop): Result<File> = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        var qr: Bitmap? = null
        try {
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

            qr = generateQrBitmap(shop.customerPortalUrl(), 360)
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
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            if (qr != null && !qr.isRecycled) qr.recycle()
            try {
                doc.close()
            } catch (_: Exception) {
            }
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun sanitizeFileName(raw: String, fallback: String): String {
        val cleaned = raw
            .replace(Regex("[/\\\\:*?\"<>|\\r\\n\\t]+"), "_")
            .trim()
            .trim('.')
            .take(64)
        return cleaned.ifBlank { fallback }
    }

    private fun pruneStalePrintCache(dir: File) {
        try {
            val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
            dir.listFiles { f -> f.isFile && f.lastModified() < cutoff }?.forEach { it.delete() }
        } catch (_: Exception) {
        }
    }

    private fun printCacheDir(context: Context): File {
        val dir = File(context.cacheDir, "print_jobs").apply { mkdirs() }
        pruneStalePrintCache(dir)
        return dir
    }

    private fun openOrSharePdfFallback(
        context: Context,
        pdfFile: File,
        title: String,
        onError: (String) -> Unit
    ) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", pdfFile)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(Intent.createChooser(viewIntent, title))
                return
            } catch (_: Exception) {
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, title))
        } catch (_: Throwable) {
            onError("خدمة الطباعة غير متوفرة أو معطلة على هذا الجهاز. يرجى تفعيل «خدمة الطباعة» من إعدادات الهاتف.")
        }
    }

    private fun launchFilePrintJob(
        activity: android.app.Activity?,
        appContext: Context,
        pdfFile: File,
        jobName: String,
        docName: String,
        pageCount: Int,
        attrs: PrintAttributes?,
        onError: (String) -> Unit
    ) {
        val safeJob = sanitizeFileName(jobName, "Mktbaa_Print")
        val safeDoc = sanitizeFileName(docName, "document.pdf")
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onError("تعذر فتح نافذة الطباعة الآن، يرجى المحاولة مرة أخرى")
            return
        }
        val printManager = try {
            activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        } catch (_: Throwable) {
            null
        }
        if (printManager == null) {
            onError("خدمة الطباعة غير مفعّلة، تم فتح الملف كـ PDF")
            openOrSharePdfFallback(activity, pdfFile, safeJob, onError)
            return
        }

        val resolvedPageCount = if (pageCount > 0) pageCount else PrintDocumentInfo.PAGE_COUNT_UNKNOWN
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                try {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(safeDoc)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(resolvedPageCount)
                        .build()
                    callback.onLayoutFinished(info, true)
                } catch (t: Throwable) {
                    try {
                        callback.onLayoutFailed(t.localizedMessage ?: "فشل تجهيز المستند للطباعة")
                    } catch (_: Throwable) {
                    }
                }
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    if (!pdfFile.exists() || pdfFile.length() <= 0L) {
                        callback.onWriteFailed("ملف الطباعة غير جاهز")
                        return
                    }
                    pdfFile.inputStream().buffered().use { input ->
                        ParcelFileDescriptor.AutoCloseOutputStream(destination).buffered().use { output ->
                            val buf = ByteArray(16 * 1024)
                            var read: Int
                            while (input.read(buf).also { read = it } != -1) {
                                if (cancellationSignal?.isCanceled == true) {
                                    callback.onWriteCancelled()
                                    return
                                }
                                output.write(buf, 0, read)
                            }
                            output.flush()
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (t: Throwable) {
                    try {
                        callback.onWriteFailed(t.localizedMessage ?: "فشل إرسال الملف للطابعة")
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        // First try with preferred PrintAttributes; if OEM spooler rejects them, retry with system default.
        try {
            printManager.print(safeJob, adapter, attrs)
            return
        } catch (_: Throwable) {
        }
        try {
            printManager.print(safeJob, adapter, null)
            return
        } catch (_: Throwable) {
        }
        // Final graceful fallback: open/share the ready PDF so the app never crashes or hangs.
        onError("تعذر فتح طابعة النظام مباشرة — يمكنك الطباعة من عارض PDF")
        openOrSharePdfFallback(activity, pdfFile, safeJob, onError)
    }

    suspend fun printQrPoster(
        context: Context,
        shop: Shop,
        onError: (String) -> Unit = {}
    ) {
        val activityRef = java.lang.ref.WeakReference(context.findActivity())
        val appContext = context.applicationContext
        val pdfFile = exportQrPosterPdf(appContext, shop).getOrElse {
            withContext(Dispatchers.Main) {
                onError("تعذر تجهيز ملصق الباركود للطباعة")
            }
            return
        }
        withContext(Dispatchers.Main) {
            launchFilePrintJob(
                activity = activityRef.get(),
                appContext = appContext,
                pdfFile = pdfFile,
                jobName = "QR_${shop.slug}",
                docName = "QR_${shop.slug}.pdf",
                pageCount = 1,
                attrs = null,
                onError = onError
            )
        }
    }

    private suspend fun renderTestPagePdf(
        context: Context,
        shopName: String,
        printerLabel: String
    ): Result<File> = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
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
            c.drawText("المكتبة: ${shopName.take(60)}", 297.5f, 220f, body)
            c.drawText("الطابعة المختارة: ${printerLabel.take(60)}", 297.5f, 260f, body)
            c.drawText("الحالة: جاهزة للطباعة بنجاح", 297.5f, 300f, body)
            doc.finishPage(page)

            val outFile = File(printCacheDir(context), "test_${UUID.randomUUID().toString().take(8)}.pdf")
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            Result.success(outFile)
        } catch (t: Throwable) {
            Result.failure(Exception(t.localizedMessage ?: "فشل إنشاء الصفحة التجريبية", t))
        } finally {
            try {
                doc.close()
            } catch (_: Throwable) {
            }
        }
    }

    suspend fun printTestPage(
        context: Context,
        shopName: String,
        printerLabel: String,
        onError: (String) -> Unit = {}
    ) {
        val activityRef = java.lang.ref.WeakReference(context.findActivity())
        val appContext = context.applicationContext
        val pdfFile = renderTestPagePdf(appContext, shopName, printerLabel).getOrElse {
            withContext(Dispatchers.Main) {
                onError("تعذر تجهيز صفحة الاختبار للطباعة")
            }
            return
        }
        withContext(Dispatchers.Main) {
            launchFilePrintJob(
                activity = activityRef.get(),
                appContext = appContext,
                pdfFile = pdfFile,
                jobName = "TestPrint_Mktbaa",
                docName = "TestPrint_Mktbaa.pdf",
                pageCount = 1,
                attrs = null,
                onError = onError
            )
        }
    }

    private suspend fun renderOrderSummaryPdf(
        context: Context,
        order: PrintOrder,
        shopName: String,
        currency: String
    ): Result<File> = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
            val c = page.canvas
            c.drawColor(Color.WHITE)
            val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 24f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            c.drawText("${shopName.take(40)} - طلب رقم #${order.orderNumber}", 297.5f, 110f, title)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 15f
                textAlign = Paint.Align.CENTER
            }
            c.drawText("الملف: ${order.fileName.take(65)}", 297.5f, 170f, p)
            c.drawText("الزبون: ${order.customerName.take(40)} (${order.customerPhone.take(20)})", 297.5f, 205f, p)
            c.drawText(
                "الصفحات: ${order.pageCount} | النسخ: ${order.copies} | ${if (order.isColor) "ملون" else "أبيض وأسود"} | ${if (order.isDuplex) "وجهين" else "وجه واحد"}",
                297.5f,
                240f,
                p
            )
            c.drawText("التجليد: ${if (order.binding) "نعم" else "لا"} | المبلغ: ${order.totalPrice.toInt()} $currency", 297.5f, 275f, p)
            if (!order.notes.isNullOrBlank()) {
                c.drawText("ملاحظات: ${order.notes.take(80)}", 297.5f, 315f, p)
            }
            doc.finishPage(page)

            val outFile = File(printCacheDir(context), "order_${order.orderNumber}_${UUID.randomUUID().toString().take(6)}.pdf")
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            Result.success(outFile)
        } catch (t: Throwable) {
            Result.failure(Exception(t.localizedMessage ?: "فشل تجهيز ملخص الطلب", t))
        } finally {
            try {
                doc.close()
            } catch (_: Throwable) {
            }
        }
    }

    suspend fun printOrderDocument(
        context: Context,
        order: PrintOrder,
        shopName: String,
        currency: String = "د.ع",
        onError: (String) -> Unit = {}
    ) {
        val activityRef = java.lang.ref.WeakReference(context.findActivity())
        val appContext = context.applicationContext

        val prepared: Pair<File, Int> = withContext(Dispatchers.IO) {
            val remoteFile = if (order.fileUrl.startsWith("http", ignoreCase = true)) {
                downloadToTemp(appContext, order.fileUrl, order.fileName)
            } else null

            val isValidPdfFile = remoteFile != null &&
                order.fileType.equals("pdf", ignoreCase = true) &&
                isPdfMagicHeader(remoteFile)

            if (isValidPdfFile && remoteFile != null) {
                val pages = try {
                    ParcelFileDescriptor.open(remoteFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { it.pageCount.coerceAtLeast(1) }
                    }
                } catch (_: Throwable) {
                    PrintDocumentInfo.PAGE_COUNT_UNKNOWN
                }
                remoteFile to pages
            } else {
                val summary = renderOrderSummaryPdf(appContext, order, shopName, currency).getOrNull()
                    ?: return@withContext (File("") to 0)
                summary to 1
            }
        }

        val pdfFile = prepared.first
        val pageCount = prepared.second
        if (!pdfFile.exists() || pdfFile.length() <= 0L) {
            withContext(Dispatchers.Main) {
                onError("تعذر تجهيز ملف الطلب للطباعة")
            }
            return
        }

        val attrs = try {
            val builder = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setColorMode(
                    if (order.isColor) PrintAttributes.COLOR_MODE_COLOR
                    else PrintAttributes.COLOR_MODE_MONOCHROME
                )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                builder.setDuplexMode(
                    if (order.isDuplex) PrintAttributes.DUPLEX_MODE_LONG_EDGE
                    else PrintAttributes.DUPLEX_MODE_NONE
                )
            }
            builder.build()
        } catch (_: Throwable) {
            null
        }

        val docBase = order.fileName.ifBlank { "order_${order.orderNumber}.pdf" }
        val docName = if (docBase.endsWith(".pdf", ignoreCase = true)) docBase else "${docBase.substringBeforeLast('.')}.pdf"

        withContext(Dispatchers.Main) {
            launchFilePrintJob(
                activity = activityRef.get(),
                appContext = appContext,
                pdfFile = pdfFile,
                jobName = "Order_${order.orderNumber}",
                docName = docName,
                pageCount = pageCount,
                attrs = attrs,
                onError = onError
            )
        }
    }

    private fun isPdfMagicHeader(file: File): Boolean = try {
        if (!file.exists() || file.length() < 5) false
        else file.inputStream().use { input ->
            val header = ByteArray(4)
            input.read(header) == 4 &&
                header[0] == '%'.code.toByte() &&
                header[1] == 'P'.code.toByte() &&
                header[2] == 'D'.code.toByte() &&
                header[3] == 'F'.code.toByte()
        }
    } catch (_: Throwable) {
        false
    }

    private suspend fun downloadToTemp(context: Context, url: String, fileName: String): File? =
        withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val body = resp.body ?: return@withContext null
                    val safeExt = fileName.substringAfterLast('.', "pdf")
                        .lowercase()
                        .filter { it.isLetterOrDigit() }
                        .take(8)
                        .ifBlank { "pdf" }
                    val target = File(printCacheDir(context), "dl_${UUID.randomUUID().toString().take(12)}.$safeExt")
                    FileOutputStream(target).use { fos ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        val input = body.byteStream()
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > 52_428_800L) {
                                target.delete()
                                return@withContext null
                            }
                            fos.write(buffer, 0, read)
                        }
                    }
                    target
                }
            } catch (_: Throwable) {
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
