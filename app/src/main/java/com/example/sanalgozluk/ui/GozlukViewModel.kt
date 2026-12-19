package com.example.sanalgozluk.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sanalgozluk.data.GozlukDb
import com.example.sanalgozluk.data.KayitliDeneme
import com.example.sanalgozluk.utils.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.text.SimpleDateFormat
import java.util.*

data class StudyoUiDurumu(
    val kaynakBitmap: Bitmap? = null,
    val onizlemeBitmap: Bitmap? = null,
    val analizSonucu: YuzAnalizSonucu? = null,
    val seciliGozluk: GozlukSecenegi = YuzAnalizci.gozlukSecenekleri[1],
    val boyutCarpani: Float = 1.0f,
    val dikeyKaydirma: Float = 0.0f,
    val yatayKaydirma: Float = 0.0f,
    val yukleniyor: Boolean = false,
    val uyariMesaji: String? = null,
    val bildirimMesaji: String? = null
)

class GozlukViewModel(application: Application) : AndroidViewModel(application) {
    private val denemeDao = GozlukDb.veritabaniGetir(application).denemeDao()
    private val _uiDurumu = MutableStateFlow(StudyoUiDurumu())
    val uiDurumu: StateFlow<StudyoUiDurumu> = _uiDurumu.asStateFlow()
    val favoriler: StateFlow<List<KayitliDeneme>> = denemeDao.tumDenemeleriGetir()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun uriDenGorselYukle(uri: Uri) {
        viewModelScope.launch {
            _uiDurumu.update { it.copy(yukleniyor = true, uyariMesaji = null) }
            val yuklenen = withContext(Dispatchers.IO) { GorselDepolama.uriDenBitmapYukle(getApplication(), uri) }
            if (yuklenen == null) _uiDurumu.update { it.copy(yukleniyor = false, uyariMesaji = "Görsel okunamadı, lütfen başka bir fotoğraf seçin.") }
            else yuzTespitiYap(yuklenen)
        }
    }

    private suspend fun yuzTespitiYap(bitmap: Bitmap) {
        val analiz = withContext(Dispatchers.Default) { YuzAnalizci.yuzAnalizEt(bitmap) }
        if (analiz == null) {
            val mesaj = "Yüz tespit edilemedi, lütfen net bir portre fotoğrafı seçin"
            _uiDurumu.update { it.copy(kaynakBitmap = bitmap, onizlemeBitmap = bitmap, analizSonucu = null, yukleniyor = false, uyariMesaji = mesaj) }
            return
        }
        val secilecek = varsayilanGozlukBul(analiz.yuzTipi)
        val giydirilmis = withContext(Dispatchers.Default) { YuzAnalizci.gozlukBindir(getApplication(), bitmap, analiz, secilecek.kaynakId) }
        _uiDurumu.update {
            it.copy(
                kaynakBitmap = bitmap,
                onizlemeBitmap = giydirilmis,
                analizSonucu = analiz,
                seciliGozluk = secilecek,
                boyutCarpani = 1.0f,
                dikeyKaydirma = 0.0f,
                yatayKaydirma = 0.0f,
                yukleniyor = false,
                uyariMesaji = null
            )
        }
    }

    fun gozlukSec(secenek: GozlukSecenegi) = guncelleVeYenile { it.copy(seciliGozluk = secenek) }
    fun boyutGuncelle(yeniBoyut: Float) = guncelleVeYenile { it.copy(boyutCarpani = yeniBoyut) }
    fun dikeyKonumGuncelle(yeniKonum: Float) = guncelleVeYenile { it.copy(dikeyKaydirma = yeniKonum) }
    fun yatayKonumGuncelle(yeniKonum: Float) = guncelleVeYenile { it.copy(yatayKaydirma = yeniKonum) }
    fun ayarlariSifirla() = guncelleVeYenile { it.copy(boyutCarpani = 1.0f, dikeyKaydirma = 0.0f, yatayKaydirma = 0.0f) }
    fun bildirimTemizle() = _uiDurumu.update { it.copy(bildirimMesaji = null) }

    private fun guncelleVeYenile(degistir: (StudyoUiDurumu) -> StudyoUiDurumu) {
        _uiDurumu.update(degistir)
        val durum = _uiDurumu.value
        val kaynak = durum.kaynakBitmap ?: return
        val analiz = durum.analizSonucu ?: return
        viewModelScope.launch {
            val guncel = withContext(Dispatchers.Default) {
                YuzAnalizci.gozlukBindir(
                    getApplication(),
                    kaynak,
                    analiz,
                    durum.seciliGozluk.kaynakId,
                    durum.boyutCarpani,
                    durum.dikeyKaydirma,
                    durum.yatayKaydirma
                )
            }
            _uiDurumu.update { it.copy(onizlemeBitmap = guncel) }
        }
    }

    fun favorilereKaydet() {
        val durum = _uiDurumu.value
        val bitmap = durum.onizlemeBitmap ?: return
        val analiz = durum.analizSonucu ?: return
        viewModelScope.launch {
            val yol = withContext(Dispatchers.IO) { GorselDepolama.bitmapKaydet(getApplication(), bitmap) }
            val tarih = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
            denemeDao.denemeEkle(KayitliDeneme(yuzTipi = analiz.yuzTipi, gozlukAdi = durum.seciliGozluk.ad, gorselYolu = yol, tarih = tarih))
            _uiDurumu.update { it.copy(bildirimMesaji = "Deneme favorilere kaydedildi.") }
        }
    }

    fun favoriSil(deneme: KayitliDeneme) {
        viewModelScope.launch(Dispatchers.IO) {
            denemeDao.denemeSil(deneme)
            GorselDepolama.dosyaSil(deneme.gorselYolu)
            _uiDurumu.update { it.copy(bildirimMesaji = "Kayıt favorilerden silindi.") }
        }
    }

    private fun varsayilanGozlukBul(yuzTipi: String): GozlukSecenegi = when (yuzTipi) {
        "Kalp" -> YuzAnalizci.gozlukSecenekleri[5]
        "Kare" -> YuzAnalizci.gozlukSecenekleri[1]
        "Yuvarlak" -> YuzAnalizci.gozlukSecenekleri[3]
        else -> YuzAnalizci.gozlukSecenekleri[2]
    }
}
