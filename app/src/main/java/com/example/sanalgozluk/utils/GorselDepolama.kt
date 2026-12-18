package com.example.sanalgozluk.utils

import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object GorselDepolama {

    fun bitmapKaydet(context: Context, bitmap: Bitmap): String {
        val klasor = File(context.filesDir, "kayitli_denemeler").apply { if (!exists()) mkdirs() }
        val dosya = File(klasor, "deneme_${System.currentTimeMillis()}.png")
        FileOutputStream(dosya).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return dosya.absolutePath
    }

    fun dosyaSil(gorselYolu: String) {
        File(gorselYolu).takeIf { it.exists() }?.delete()
    }

    fun kameraUriOlustur(context: Context): Uri {
        val dosya = File(context.cacheDir, "kamera_cekim_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dosya)
    }

    fun uriDenBitmapYukle(context: Context, uri: Uri): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val kaynak = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(kaynak) { cozumleyici, bilgi, _ ->
                cozumleyici.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val enBuyuk = max(bilgi.size.width, bilgi.size.height)
                if (enBuyuk > 1800) {
                    val olcek = 1800f / enBuyuk.toFloat()
                    cozumleyici.setTargetSize(
                        (bilgi.size.width * olcek).toInt().coerceAtLeast(1),
                        (bilgi.size.height * olcek).toInt().coerceAtLeast(1)
                    )
                }
            }.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            context.contentResolver.openInputStream(uri)?.use { akis ->
                BitmapFactory.decodeStream(akis)?.copy(Bitmap.Config.ARGB_8888, false)
            }
        }
    } catch (_: Exception) {
        null
    }
}
