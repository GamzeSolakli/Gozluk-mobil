package com.example.sanalgozluk.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.sanalgozluk.data.KayitliDeneme
import com.example.sanalgozluk.utils.GorselDepolama
import com.example.sanalgozluk.utils.YuzAnalizci
import java.io.File
import java.util.Locale

@Composable
fun AnaUygulamaEkrani(viewModel: GozlukViewModel = viewModel()) {
    val uiDurumu by viewModel.uiDurumu.collectAsState()
    val favoriler by viewModel.favoriler.collectAsState()
    var aktifSekme by remember { mutableIntStateOf(0) }
    val snackbarDurumu = remember { SnackbarHostState() }

    LaunchedEffect(uiDurumu.bildirimMesaji) {
        uiDurumu.bildirimMesaji?.let { snackbarDurumu.showSnackbar(it); viewModel.bildirimTemizle() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(shadowElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp)) }
                    }
                    Column {
                        Text("Sanal Gözlük Stüdyosu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text("Yapay Zeka Yüz Analizi & Deneme", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarDurumu) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
                NavigationBarItem(aktifSekme == 0, { aktifSekme = 0 }, { Icon(Icons.Default.FaceRetouchingNatural, "Stüdyo") }, label = { Text("Stüdyo", fontWeight = FontWeight.SemiBold) })
                NavigationBarItem(
                    selected = aktifSekme == 1,
                    onClick = { aktifSekme = 1 },
                    icon = { BadgedBox(badge = { if (favoriler.isNotEmpty()) Badge { Text("${favoriler.size}") } }) { Icon(Icons.Default.Favorite, "Favorilerim") } },
                    label = { Text("Favorilerim", fontWeight = FontWeight.SemiBold) }
                )
            }
        }
    ) { icBosluk ->
        Box(modifier = Modifier.fillMaxSize().padding(icBosluk)) {
            if (aktifSekme == 0) StudyoEkrani(uiDurumu, viewModel)
            else FavorilerEkrani(favoriler, onSil = { viewModel.favoriSil(it) })
        }
    }
}

@Composable
private fun StudyoEkrani(durum: StudyoUiDurumu, viewModel: GozlukViewModel) {
    val baglam = LocalContext.current
    val gorselTipi = remember { "image/" + "*" }
    var geciciKameraUri by remember { mutableStateOf<Uri?>(null) }
    var tamEkranAcik by remember { mutableStateOf(false) }

    val galeriSecici = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) viewModel.uriDenGorselYukle(it) }
    val kameraCekici = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { basarili ->
        val uri = geciciKameraUri
        if (basarili && uri != null) viewModel.uriDenGorselYukle(uri)
    }

    if (tamEkranAcik && durum.onizlemeBitmap != null) {
        TamEkranBuyutmePenceresi(durum = durum, viewModel = viewModel, onKapat = { tamEkranAcik = false })
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { galeriSecici.launch(gorselTipi) }, modifier = Modifier.weight(1f).height(46.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.PhotoLibrary, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Galeriden Seç", fontWeight = FontWeight.SemiBold)
            }
            FilledTonalButton(
                onClick = {
                    val yeniUri = GorselDepolama.kameraUriOlustur(baglam)
                    geciciKameraUri = yeniUri
                    kameraCekici.launch(yeniUri)
                },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PhotoCamera, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Kamerayla Çek", fontWeight = FontWeight.SemiBold)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().height(300.dp),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    durum.yukleniyor -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        Text("Yüz hatları analiz ediliyor...", style = MaterialTheme.typography.labelMedium)
                    }
                    durum.onizlemeBitmap != null -> {
                        Image(durum.onizlemeBitmap.asImageBitmap(), "Gözlüklü Önizleme", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        Surface(color = Color(0xCC111827), shape = RoundedCornerShape(50), modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                            Text(durum.seciliGozluk.ad, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                        Surface(
                            onClick = { tamEkranAcik = true },
                            color = Color(0xE6FFFFFF),
                            shape = RoundedCornerShape(50),
                            shadowElevation = 3.dp,
                            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.ZoomOutMap, "Büyüt", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Büyüt", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(28.dp)) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(58.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Face, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp)) }
                        }
                        Text("Portre Fotoğrafı Yükleyin", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Yüz şeklinizi analiz etmek ve gözlük modellerini denemek için fotoğraf seçin veya kamerayla çekin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        durum.uyariMesaji?.let { uyari ->
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.error)
                    Text(uyari, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }
        }

        durum.analizSonucu?.let { analiz ->
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                            Text("Yüz Tipi: ${analiz.yuzTipi}", color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)) {
                                Text(String.format(Locale.forLanguageTag("tr-TR"), "Oran: %.2f", analiz.boyEnOrani), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50)) {
                                Text(String.format(Locale.forLanguageTag("tr-TR"), "Eğim: %.1f°", analiz.egimAcisi), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                    Text(analiz.oneri, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Gözlük Koleksiyonu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${YuzAnalizci.gozlukSecenekleri.size - 1} Model", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            GozlukSecimSeridi(durum = durum, onSec = { viewModel.gozlukSec(it) })
        }

        val ayarAcik = durum.analizSonucu != null && durum.seciliGozluk.kaynakId != null
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Çerçeve Konum ve Boyut Ayarı", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { viewModel.ayarlariSifirla() }, enabled = ayarAcik, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                        Text("Sıfırla", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gözlük Boyutu", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text("%${(durum.boyutCarpani * 100).toInt()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Slider(value = durum.boyutCarpani, onValueChange = { viewModel.boyutGuncelle(it) }, valueRange = 0.65f..1.55f, enabled = ayarAcik)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Yatay Konum (Sol ↔ Sağ)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text("${(durum.yatayKaydirma * 100).toInt()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Slider(value = durum.yatayKaydirma, onValueChange = { viewModel.yatayKonumGuncelle(it) }, valueRange = -0.50f..0.50f, enabled = ayarAcik)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Dikey Konum (Yukarı ↕ Aşağı)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text("${(durum.dikeyKaydirma * 100).toInt()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                Slider(value = durum.dikeyKaydirma, onValueChange = { viewModel.dikeyKonumGuncelle(it) }, valueRange = -0.50f..0.50f, enabled = ayarAcik)
            }
        }

        Button(
            onClick = { viewModel.favorilereKaydet() },
            enabled = durum.analizSonucu != null && !durum.yukleniyor,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.BookmarkAdd, null); Spacer(Modifier.width(8.dp)); Text("Favorilere Kaydet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun GozlukSecimSeridi(durum: StudyoUiDurumu, onSec: (com.example.sanalgozluk.utils.GozlukSecenegi) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(YuzAnalizci.gozlukSecenekleri) { secenek ->
            val secili = durum.seciliGozluk.ad == secenek.ad
            Surface(
                onClick = { onSec(secenek) },
                shape = RoundedCornerShape(16.dp),
                color = if (secili) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (secili) 2.dp else 1.dp, if (secili) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = if (secili) 3.dp else 0.dp,
                modifier = Modifier.width(102.dp).height(84.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                    Box(modifier = Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                        if (secenek.kaynakId != null) Image(painterResource(secenek.kaynakId), secenek.ad, Modifier.fillMaxSize().padding(horizontal = 4.dp), contentScale = ContentScale.Fit)
                        else Icon(Icons.Default.VisibilityOff, "Yok", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(secenek.ad, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(secenek.kategori, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun TamEkranBuyutmePenceresi(durum: StudyoUiDurumu, viewModel: GozlukViewModel, onKapat: () -> Unit) {
    val gorsel = durum.onizlemeBitmap ?: return
    var yakinlastirma by remember { mutableFloatStateOf(1.25f) }
    var kaydirma by remember { mutableStateOf(Offset.Zero) }

    Dialog(onDismissRequest = onKapat, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xF20F172A)) {
            Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { yakinlastirma = (yakinlastirma - 0.35f).coerceAtLeast(1f); if (yakinlastirma == 1f) kaydirma = Offset.Zero }) {
                            Icon(Icons.Default.ZoomOut, "Uzaklaştır", tint = Color.White)
                        }
                        Text(String.format(Locale.forLanguageTag("tr-TR"), "%.1fx", yakinlastirma), color = Color.White, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { yakinlastirma = (yakinlastirma + 0.35f).coerceAtMost(4f) }) {
                            Icon(Icons.Default.ZoomIn, "Yakınlaştır", tint = Color.White)
                        }
                    }
                    Surface(onClick = onKapat, shape = RoundedCornerShape(50), color = Color(0x33FFFFFF)) {
                        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Close, "Kapat", tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Küçült", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val yeniZoom = (yakinlastirma * zoom).coerceIn(1f, 4f)
                            yakinlastirma = yeniZoom
                            kaydirma = if (yeniZoom > 1f) kaydirma + pan else Offset.Zero
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = gorsel.asImageBitmap(),
                        contentDescription = "Büyük Önizleme",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = yakinlastirma, scaleY = yakinlastirma, translationX = kaydirma.x, translationY = kaydirma.y)
                    )
                }

                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Büyük Ekranda Gözlük Dene", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        GozlukSecimSeridi(durum = durum, onSec = { viewModel.gozlukSec(it) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FavorilerEkrani(favoriler: List<KayitliDeneme>, onSil: (KayitliDeneme) -> Unit) {
    if (favoriler.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(64.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.FavoriteBorder, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp)) }
            }
            Spacer(Modifier.height(12.dp))
            Text("Henüz Kayıtlı Deneme Yok", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Stüdyoda beğendiğiniz gözlük denemelerini kaydettiğinizde burada listelenir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        return
    }
    LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        items(favoriler, key = { it.id }) { kayit ->
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                        AsyncImage(File(kayit.gorselYolu), kayit.gozlukAdi, Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)), contentScale = ContentScale.Crop)
                        Surface(color = Color(0xD91E293B), shape = RoundedCornerShape(50), modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                            Text(kayit.yuzTipi, color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                        Surface(onClick = { onSil(kayit) }, shape = CircleShape, color = Color(0xE6FFFFFF), modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(32.dp)) {
                            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.DeleteOutline, "Sil", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(kayit.gozlukAdi, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(kayit.tarih, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
