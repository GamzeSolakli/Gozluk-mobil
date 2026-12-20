# Sanal Gözlük ve Yüz Analizi Stüdyosu

Mobil Programlama dersi final projesi kapsamında geliştirilmiş; galeriden seçilen veya kamerayla çekilen portre fotoğraflarında **Google ML Kit** ile yüz şeklini analiz eden, baş eğim açısına ve göz mesafesine göre şeffaf gözlük çerçevelerini yüze yerleştiren ve beğenilen denemeleri **Room** veritabanında saklayan Kotlin Android uygulamasıdır.

## Temel Özellikler

- **Yüz Şekli Analizi (Google ML Kit Face Detection):**
  - `PERFORMANCE_MODE_ACCURATE`, `LANDMARK_MODE_ALL` ve `CONTOUR_MODE_ALL` modlarıyla yüz hatlarını, göz koordinatlarını (`LEFT_EYE`, `RIGHT_EYE`) ve baş eğim açısını (`headEulerAngleZ`) tespit eder.
  - Yüz konturu ve çerçeve oranlarına göre yüz tipini **Oval**, **Kare**, **Yuvarlak** veya **Kalp** olarak sınıflandırır ve yüz tipine özel Türkçe çerçeve önerisi sunar.
- **Dinamik Gözlük Yerleştirme ve İnce Ayar:**
  - Şeffaf arka planlı 4 farklı vektör gözlük modelini (**Yuvarlak**, **Kare**, **Kedi Gözü**, **Aviator**) iki göz arasındaki mesafeye göre ölçekler, başın eğim açısına göre döndürür ve iki gözün merkezine yerleştirir.
  - **Gözlük Boyutu** ve **Dikey Konum** kaydırıcıları (Slider) ile gerçek zamanlı ince ayar yapılabilir.
- **Kalıcı Kayıt ve Favorilerim:**
  - Gözlük giydirilmiş birleşik fotoğraf `filesDir/kayitli_denemeler/deneme_<timestamp>.png` konumuna PNG olarak kaydedilir.
  - Yüz tipi, gözlük modeli adı, görsel yolu ve tarih bilgisi **Room** veritabanındaki `KayitliDeneme` tablosunda saklanır.
  - **Favorilerim** sekmesinde geçmiş denemeler **Coil** ile 2 sütunlu ızgara (`LazyVerticalGrid`) görünümünde listelenir ve istenildiğinde silinebilir.

## Kullanılan Teknolojiler

- **Dil & Arayüz:** Kotlin, Jetpack Compose, Material 3
- **Yapay Zeka / Görüntü İşleme:** Google ML Kit Face Detection (`com.google.mlkit:face-detection:16.1.7`), Android `Canvas` & `Bitmap`
- **Yerel Veritabanı:** Jetpack Room (`KSP`)
- **Görsel Yükleme:** Coil (`coil-compose`)

## Proje Dosya Yapısı

```text
app/src/main/java/com/example/sanalgozluk/
  ├── data/
  │     └── GozlukDb.kt
  ├── utils/
  │     ├── YuzAnalizci.kt
  │     └── GorselDepolama.kt
  ├── ui/
  │     ├── GozlukViewModel.kt
  │     └── Ekranlar.kt
  └── MainActivity.kt
```

## Kurulum ve Çalıştırma

1. Projeyi **Android Studio** (JDK 17+) ile açın.
2. Gradle senkronizasyonunun tamamlanmasını bekleyin.
3. Minimum **Android 7.0 (API 24)** veya üzeri bir emülatör ya da fiziksel cihaz seçerek **Run (`Shift + F10`)** tuşuna basın.
4. **Stüdyo** ekranında **Galeriden Seç** veya **Kamerayla Çek** butonlarıyla net bir portre fotoğrafı yükleyin, çerçeve modellerini deneyin ve **Favorilere Kaydet** butonuyla kaydedin.
