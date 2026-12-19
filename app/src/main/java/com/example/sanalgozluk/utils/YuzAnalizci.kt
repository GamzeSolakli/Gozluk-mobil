package com.example.sanalgozluk.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PointF
import androidx.core.content.ContextCompat
import com.example.sanalgozluk.R
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.*
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.hypot
import kotlin.math.roundToInt

data class GozlukSecenegi(val ad: String, val kategori: String, val kaynakId: Int?)

data class YuzAnalizSonucu(
    val yuzTipi: String,
    val oneri: String,
    val boyEnOrani: Float,
    val egimAcisi: Float,
    val solGoz: PointF,
    val sagGoz: PointF,
    val gozMerkezi: PointF,
    val gozMesafesi: Float
)

object YuzAnalizci {

    val gozlukSecenekleri = listOf(
        GozlukSecenegi("Yok", "Doğal", null),
        GozlukSecenegi("Metal Oval", "Optik", R.drawable.gozluk_metal_oval),
        GozlukSecenegi("Klasik Kare", "Optik", R.drawable.gozluk_klasik_kare),
        GozlukSecenegi("Pembe Kedi", "Optik", R.drawable.gozluk_pembe_kedi),
        GozlukSecenegi("Siyah Pilot", "Güneş", R.drawable.gozluk_siyah_pilot),
        GozlukSecenegi("Gün Batımı", "Güneş", R.drawable.gozluk_gun_batimi),
        GozlukSecenegi("Yuvarlak", "Stüdyo", R.drawable.gozluk_yuvarlak),
        GozlukSecenegi("Kare", "Stüdyo", R.drawable.gozluk_kare),
        GozlukSecenegi("Kedi Gözü", "Stüdyo", R.drawable.gozluk_kedi),
        GozlukSecenegi("Aviator", "Stüdyo", R.drawable.gozluk_aviator)
    )

    private val ayarlar = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
        .build()

    suspend fun yuzAnalizEt(bitmap: Bitmap): YuzAnalizSonucu? {
        val algilayici = FaceDetection.getClient(ayarlar)
        val yuzler = suspendCancellableCoroutine { devam ->
            algilayici.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { if (devam.isActive) devam.resume(it) }
                .addOnFailureListener { if (devam.isActive) devam.resume(emptyList()) }
                .addOnCompleteListener { algilayici.close() }
        }
        val anaYuz = yuzler.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return null
        val solGoz = gozNoktasiBul(anaYuz, FaceLandmark.LEFT_EYE, FaceContour.LEFT_EYE) ?: return null
        val sagGoz = gozNoktasiBul(anaYuz, FaceLandmark.RIGHT_EYE, FaceContour.RIGHT_EYE) ?: return null
        val gozMesafesi = uzaklik(solGoz, sagGoz)
        if (gozMesafesi <= 1f) return null

        val merkez = PointF((solGoz.x + sagGoz.x) / 2f, (solGoz.y + sagGoz.y) / 2f)
        val (yuzTipi, oneri, boyEnOrani) = yuzSekliniBelirle(anaYuz)
        return YuzAnalizSonucu(yuzTipi, oneri, boyEnOrani, anaYuz.headEulerAngleZ, solGoz, sagGoz, merkez, gozMesafesi)
    }

    fun gozlukBindir(
        context: Context,
        kaynakBitmap: Bitmap,
        analiz: YuzAnalizSonucu,
        gozlukKaynakId: Int?,
        boyutCarpani: Float = 1.0f,
        dikeyKaydirma: Float = 0.0f,
        yatayKaydirma: Float = 0.0f
    ): Bitmap {
        val birlesik = kaynakBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val kaynakId = gozlukKaynakId ?: return birlesik
        val cizim = ContextCompat.getDrawable(context, kaynakId)?.mutate() ?: return birlesik
        cizim.isFilterBitmap = true

        val genislik = (analiz.gozMesafesi * 2.22f * boyutCarpani).roundToInt().coerceAtLeast(24)
        val oran = cizim.intrinsicHeight.toFloat() / cizim.intrinsicWidth.toFloat().coerceAtLeast(1f)
        val yukseklik = (genislik * oran).roundToInt().coerceAtLeast(12)
        val sol = (analiz.gozMerkezi.x - genislik / 2f + yatayKaydirma * analiz.gozMesafesi).roundToInt()
        val ust = (analiz.gozMerkezi.y - yukseklik / 2f + dikeyKaydirma * analiz.gozMesafesi).roundToInt()

        Canvas(birlesik).apply {
            save()
            rotate(-analiz.egimAcisi, analiz.gozMerkezi.x, analiz.gozMerkezi.y)
            cizim.setBounds(sol, ust, sol + genislik, ust + yukseklik)
            cizim.draw(this)
            restore()
        }
        return birlesik
    }

    private fun gozNoktasiBul(yuz: Face, isaretTipi: Int, konturTipi: Int): PointF? {
        yuz.getLandmark(isaretTipi)?.position?.let { return it }
        val noktalar = yuz.getContour(konturTipi)?.points?.takeIf { it.isNotEmpty() } ?: return null
        return PointF(noktalar.map { it.x }.average().toFloat(), noktalar.map { it.y }.average().toFloat())
    }

    private fun yuzSekliniBelirle(yuz: Face): Triple<String, String, Float> {
        val kontur = yuz.getContour(FaceContour.FACE)?.points
        val boyEnOrani: Float
        val alinCeneOrani: Float
        val ceneElmacikOrani: Float

        if (kontur != null && kontur.size >= 36) {
            val yuzBoyu = uzaklik(kontur[0], kontur[18])
            val alinGenisligi = uzaklik(kontur[4], kontur[32])
            val elmacikGenisligi = uzaklik(kontur[8], kontur[28]).coerceAtLeast(1f)
            val ceneGenisligi = uzaklik(kontur[11], kontur[25]).coerceAtLeast(1f)
            boyEnOrani = yuzBoyu / elmacikGenisligi
            alinCeneOrani = alinGenisligi / ceneGenisligi
            ceneElmacikOrani = ceneGenisligi / elmacikGenisligi
        } else {
            val kutu = yuz.boundingBox
            val genislik = kutu.width().toFloat().coerceAtLeast(1f)
            boyEnOrani = kutu.height().toFloat() / genislik
            alinCeneOrani = 1.0f
            ceneElmacikOrani = 0.85f
        }

        val (yuzTipi, temelOneri) = when {
            alinCeneOrani > 1.18f && ceneElmacikOrani < 0.80f ->
                "Kalp" to "Yuvarlak veya Aviator modeller çene hattını dengeler."
            boyEnOrani < 1.26f && ceneElmacikOrani >= 0.86f ->
                "Kare" to "Yuvarlak veya Oval çerçeveler keskin hatları yumuşatır."
            boyEnOrani < 1.26f ->
                "Yuvarlak" to "Kare veya Kedi Gözü çerçeveler yüzü daha ince gösterir."
            else ->
                "Oval" to "Dengeli yüz hatlarına sahipsin; tüm çerçeve modelleri yakışır."
        }
        val oranMetni = String.format(
            Locale.forLanguageTag("tr-TR"),
            " (B/E: %.2f, A/Ç: %.2f, Ç/E: %.2f)",
            boyEnOrani,
            alinCeneOrani,
            ceneElmacikOrani
        )
        return Triple(yuzTipi, "$temelOneri$oranMetni", boyEnOrani)
    }

    private fun uzaklik(a: PointF, b: PointF): Float = hypot(b.x - a.x, b.y - a.y)
}
