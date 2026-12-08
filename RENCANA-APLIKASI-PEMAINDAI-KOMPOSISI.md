# Dokumen Rencana Pembuatan Aplikasi
## "FoodScan" — Pemindai Komposisi Bahan Makanan

> Aplikasi Android pemandu pemindai komposisi produk makanan berbasis kamera (OCR) + accelerometer, untuk mendeteksi alergen, bahan tambahan, dan bahan berisiko yang tercantum pada label kemasan.

---

## 1. Ringkasan Produk

| Item | Keterangan |
|---|---|
| Nama kerja | FoodScan |
| Platform | Android (minSdk 24, target/compileSdk 35) |
| Bahasa/Framework | Kotlin + Jetpack Compose |
| IDE | Android Studio |
| Sensor utama | Kamera (OCR + barcode), Accelerometer (kemiringan & stabilitas) |
| Data pembanding | Kamus lokal (alergen/aditif/zat berisiko) + Open Food Facts API |
| Strategi OCR | Hybrid — on-device default (ML Kit), cloud sebagai fallback |

### 1.1 Tujuan
Membantu pengguna membaca label komposisi dengan cepat dan otomatis, sehingga:
- Pengguna dengan alergi dapat mengetahui apakah produk aman bagi mereka.
- Pengguna dapat mengetahui aditif (E-number) yang terkandung dan tingkat risikonya.
- Hasil scan tersimpan sebagai riwayat.

### 1.2 Batasan & Disclaimer (WAJIB dipahami)
- Kamera **hanya membaca yang tertulis di label**. Bahan kimia berbahaya yang tidak dicantumkan (formalin, boraks, rhodamin B, dst.) tidak dapat dideteksi secara fisik — itu butuh uji laboratorium.
- Fitur "bahan berisiko" = mendeteksi **nama zat/aditif berisiko yang tercantum**, bukan menguji kandungan.
- Tidak memperhitungkan kontaminasi silang kecuali tertulis ("dapat mengandung…").
- Aplikasi **bukan alat medis**. Disclaimer wajib tampil di onboarding & layar hasil.

---

## 2. Keputusan Teknis (Final)

| Keputusan | Pilihan | Alasan |
|---|---|---|
| UI Toolkit | Jetpack Compose + Material3 + Navigation Compose | Modern, ringkas, cocok untuk overlay kamera & state reaktif |
| OCR | Hybrid: on-device default, cloud fallback | Offline & hemat biaya; cloud hanya saat kualitas rendah |
| Cloud OCR provider | Google Cloud Vision (`DOCUMENT_TEXT_DETECTION`) — alternatif: Gemini via Firebase AI Logic | Akurasi tinggi untuk teks kecil/berat |
| Barcode | ML Kit Barcode Scanning + Open Food Facts API | Data alergen/aditif terstruktur, melengkapi OCR |
| minSdk | 24 | Cakupan perangkat luas + dukungan library modern |
| Arsitektur | MVVM + layer domain (Clean-ish) | Teruji, mudah diuji |
| DI | Hilt | Standar ekosistem Android |
| Async | Coroutines + Flow (`StateFlow`) | State reaktif ke Compose |
| DB | Room | Riwayat scan, cache produk, kamus |

---

## 3. Fitur

### 3.1 MVP
1. Live camera preview + overlay bingkai + **indikator level (bubble) dari accelerometer**.
2. Panduan arah kamera: deteksi kemiringan & guncangan; auto-capture saat stabil.
3. OCR teks komposisi (on-device, offline).
4. Normalisasi & tokenisasi teks (ID/EN).
5. Pencocokan kamus: alergen + aditif + zat berisiko (exact + fuzzy).
6. Layar hasil: teks asli dengan **highlight warna per kategori**, kartu peringatan, tingkat risiko.
7. Riwayat scan (Room).
8. Profil alergi pengguna → peringatan dipersonalisasi.
9. Scan barcode → lookup Open Food Facts → merge dengan hasil OCR.

### 3.2 Lanjutan (Pasca-MVP)
10. Multi-foto (panel depan + tabel komposisi) lalu gabungkan hasil.
11. Deteksi blur/kualitas gambar; minta ulang jika buruk.
12. Text-to-Speech untuk aksesibilitas; dark mode; lokalisasi ID/EN.
13. Export/share hasil; update kamus via JSON versioned.
14. Input manual teks komposisi (fallback jika OCR gagal).
15. (Riset) klasifikasi produk via logo/nama.

---

## 4. Arsitektur Sistem

### 4.1 Alur Data
```
CameraX ImageCapture ──► Bitmap ──► ML Kit TextRecognizer ──► blocks/lines/elements
                                                                    │
                                                          Normalizer ─► Tokenizer
                                                                    │
                        Kamus (Room/assets JSON) ──► IngredientMatcher ──► ScanResult
                                                                    │
                                          ScanViewModel (StateFlow) ──► Compose UI
Accelerometer/RotationVector ──► OrientationSensor ──► Level UI + gate auto-capture
Barcode (opsional) ──► OpenFoodFactsRepository ──► merge ke ScanResult
Cloud OCR (fallback) ──► CloudOcrEngine ──► hasil digabung bila QualityGate terpicu
```

### 4.2 State UI
`ScanUiState`: `Idle → Capturing → Recognizing → Result | Error`

---

## 5. Detail Implementasi Per Komponen

### 5.1 Kamera (CameraX)
- `Preview` + `ImageCapture` (bukan `ImageAnalysis` kontinu) untuk kualitas OCR terbaik.
- `CAPTURE_MODE_MAXIMIZE_QUALITY` untuk teks kecil; rotasi sesuai `ImageProxy.imageInfo.rotationDegrees`.
- Overlay bingkai + tombol capture; auto-capture dipicu saat level stabil ±5° selama ±600 ms.

### 5.2 Accelerometer / Kemiringan
- Utamakan `Sensor.TYPE_ROTATION_VECTOR` (fused) → `getRotationMatrixFromVector` → pitch/roll; fallback `TYPE_ACCELEROMETER` + low-pass filter:

```kotlin
val pitch = Math.toDegrees(atan2(-gx, sqrt(gy * gy + gz * gz)))
val roll  = Math.toDegrees(atan2(gy, gz))
```

- Deteksi guncangan: `TYPE_LINEAR_ACCELERATION` (magnitude ≈ 0 = stabil) atau varians accelerometer jendela 300–500 ms.
- Ekspos `StateFlow<DeviceOrientation(pitch, roll, isLevel)>`; **unregister di `onPause`** (hemat baterai).
- Catatan: accelerometer mengukur kemiringan terhadap gravitasi, bukan terhadap bidang label. Asumsi label vertikal (produk berdiri) → targetkan sumbu optik kamera mendekati horizontal; threshold dibuat longgar.

### 5.3 OCR Hybrid
**Abstraksi:**
```kotlin
interface OcrEngine {
    suspend fun recognize(bitmap: Bitmap, rotation: Int): OcrResult
}
class OnDeviceOcrEngine : OcrEngine      // com.google.mlkit:text-recognition (bundled, offline)
class CloudOcrEngine : OcrEngine         // Cloud Vision DOCUMENT_TEXT_DETECTION
class HybridOcrEngine(
    private val onDevice: OcrEngine,
    private val cloud: OcrEngine
) : OcrEngine
```

**On-device (ML Kit):**
```kotlin
val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
recognizer.process(InputImage.fromBitmap(bitmap, rotation))
    .addOnSuccessListener { text -> /* blocks → lines → elements + boundingBox */ }
```
- Simpan `Text.Element` + `boundingBox` untuk highlight di UI.
- ML Kit Latin tidak mengekspos confidence → kualitas dinilai via heuristik.
- Preprocess opsional: downscale sisi terpanjang ~1600 px, grayscale/contrast, crop area bingkai.

**QualityGate — kapan fallback ke cloud:**
- Hasil OCR < ~25 karakter, atau kata kunci "komposisi/bahan/ingredients" tidak ditemukan.
- Deteksi blur (varians Laplacian rendah) atau jumlah `Text.Element` sangat sedikit.
- Bahasa di luar cakupan Latin.
- Pengguna menekan "Akurasi lebih tinggi".
- **Syarat:** ada koneksi internet **dan** pengguna menyetujui dialog privasi (gambar diunggah). Jika tidak, tetap on-device.

**Keamanan API key:**
- Jangan commit key. Simpan di `local.properties` → `buildConfigField` (`buildFeatures.buildConfig = true`).
- Ideal: proxy lewat backend (Cloud Functions) agar key tidak ada di APK.
- Batasi key (restrict ke API Vision + kuota), rate-limit di app, kirim hanya area crop.

**Privasi:** dialog eksplisit sebelum upload; OCR on-device tetap default & offline.

### 5.4 Normalisasi & Tokenisasi
- Lowercase, buang karakter aneh, buang kata pemicu: "komposisi", "bahan", "mengandung", "ingredients".
- Split pada `, ; : / ( ) [ ]` dan kata "dan"/"and".
- Normalisasi sinonim ID/EN; buang `%` dan angka kadar.
- Simpan `originalSpan` agar highlight akurat.

### 5.5 Kamus & Pencocokan (inti logika)
Skema `assets/allergens.json`, `additives.json`, `hazardous.json`:
```json
{
  "allergens": [
    { "id": "milk", "name": "Susu", "aliases": ["susu","susu bubuk","kasein","whey","laktosa","mentega","keju","krim"] },
    { "id": "peanut", "name": "Kacang Tanah", "aliases": ["kacang tanah","peanut","arachis"] }
  ],
  "additives": [
    { "code": "E621", "name": "Monosodium Glutamat", "aliases": ["msg","monosodium glutamat","penyedap rasa"], "risk": "CAUTION" },
    { "code": "E102", "name": "Tartrazin", "aliases": ["tartrazin","ci 19140","yellow 5"], "risk": "CAUTION" }
  ],
  "hazardous": [
    { "name": "Rhodamin B", "aliases": ["rhodamin b","rodamin b","ci 45170"], "risk": "HIGH" }
  ]
}
```
- Exact match dulu (map O(1)), lalu fuzzy: **Jaro-Winkler ≥ 0.90** atau Levenshtein ≤ 2 (token > 5 karakter).
- E-number via regex `\bE\s?\d{3,4}[a-zA-Z]?\b`.
- Kategori: `ALLERGEN`, `ADDITIVE`, `HAZARDOUS`, `UNKNOWN`; `RiskLevel: LOW/CAUTION/HIGH`.
- Output: `IngredientMatch(token, category, matchedAlias, risk, span/bbox, source)`.
- Kamus di-seed ke Room saat first run agar bisa di-update.

### 5.6 Barcode + Open Food Facts
```kotlin
interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProduct(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String =
            "product_name,ingredients_text,allergens_tags,additives_tags,image_url"
    ): ProductResponse
}
```
- Wajib header `User-Agent` jelas, mis. `FoodScan/1.0 (email@domain)` — kebijakan OFF.
- **Strategi merge:** OCR = sumber teks label utama; OFF = penguat data terstruktur. Tandai sumber tiap temuan ("Label" vs "Database Produk").
- Cache di Room; tangani 404/offline/timeout; rate-limit.

### 5.7 UI
- `ScanScreen`: `AndroidView { PreviewView }` + overlay bingkai + `LevelIndicator` (Canvas bubble dari `StateFlow<DeviceOrientation>`) + tombol capture/auto-capture.
- `PermissionGate`: `rememberLauncherForActivityResult` untuk `CAMERA` + state ditolak.
- `ResultScreen`: `AnnotatedString` highlight — merah (alergen profil pengguna), oranye (aditif), ungu (risiko tinggi) + kartu ringkasan + disclaimer.
- `HistoryScreen`, `AllergyProfileScreen` (chip: susu, telur, gluten, kacang, seafood, kedelai, dst).

### 5.8 Permission & Manifest
- `CAMERA` (runtime), `INTERNET`, `ACCESS_NETWORK_STATE`.
- OCR on-device tanpa internet; internet hanya untuk barcode/OFF/cloud fallback.

---

## 6. Dependensi

```
androidx.camera:camera-core / camera-camera2 / camera-lifecycle / camera-view
com.google.mlkit:text-recognition:16.0.1
com.google.mlkit:barcode-scanning:17.3.0
androidx.compose:compose-bom (+ material3, activity-compose, navigation-compose)
com.google.dagger:hilt-android + androidx.hilt:hilt-navigation-compose (KSP)
androidx.room:room-runtime + room-ktx + room-compiler (KSP)
retrofit2 + okhttp + kotlinx-serialization-converter
io.coil-kt:coil-compose
org.jetbrains.kotlinx:kotlinx-coroutines-android
com.jakewharton.timber:timber
```
> Gunakan versi stable terbaru masing-masing (cek saat setup).

---

## 7. Struktur Package

```
com.example.foodscan
├── MainActivity.kt
├── di/            AppModule, DatabaseModule, SensorModule, NetworkModule
├── data/
│   ├── local/     AppDatabase, dao/, entity/, Converter
│   ├── remote/    OpenFoodFactsApi, CloudOcrService, dto/
│   ├── sensor/    OrientationSensor, SensorRepository
│   └── repository/ ScanRepository, DictionaryRepository, ProductRepository
├── domain/
│   ├── model/     ScanResult, IngredientMatch, MatchCategory, RiskLevel, DeviceOrientation
│   └── usecase/   AnalyzeIngredientsUseCase, ScanBarcodeUseCase
├── ml/
│   ├── OcrEngine.kt (interface)
│   ├── OnDeviceOcrEngine.kt / CloudOcrEngine.kt / HybridOcrEngine.kt
│   ├── QualityGate.kt
│   ├── IngredientNormalizer.kt
│   ├── IngredientMatcher.kt
│   └── BlurDetector.kt
└── ui/
    ├── scan/      ScanScreen, ScanViewModel, CameraPreview, LevelIndicator
    ├── result/    ResultScreen, ResultViewModel
    ├── history/   HistoryScreen
    ├── profile/   AllergyProfileScreen
    └── theme/
```

---

## 8. Checklist Implementasi (Urutan Eksekusi)

### Fase 0 — Setup (1–2 hari)
- [ ] Buat project Compose, minSdk 24, aktifkan KSP, Hilt, BuildConfig.
- [ ] Tema Material3, struktur package sesuai rencana.
- [ ] Manifest permission + `PermissionGate` + handling state ditolak.

### Fase 1 — Kamera & Sensor (3–4 hari)
- [ ] CameraX `Preview` + `ImageCapture` via `PreviewView`.
- [ ] `OrientationSensor` (RotationVector → fallback accelerometer), unregister di `onPause`.
- [ ] `LevelIndicator` + auto-capture (level ±5°, stabil ±600 ms, deteksi guncangan).
- [ ] Capture → Bitmap + rotasi.

### Fase 2 — OCR Hybrid (3–5 hari)
- [ ] `OcrEngine` + `OnDeviceOcrEngine` (ML Kit), mapping `Text.Element` + bbox.
- [ ] `BlurDetector` + `QualityGate`.
- [ ] `CloudOcrEngine` (Vision API) + dialog consent + strategi key aman.
- [ ] `HybridOcrEngine` + pilihan engine di pengaturan.

### Fase 3 — Analisis (3–4 hari)
- [ ] `IngredientNormalizer` + tokenizer (ID/EN, "komposisi", "dan", %).
- [ ] `assets/allergens.json`, `additives.json`, `hazardous.json` + seeding Room.
- [ ] `IngredientMatcher`: exact map + Jaro-Winkler ≥ 0.90 + regex E-number.
- [ ] Unit test normalizer & matcher (dataset label nyata).

### Fase 4 — UI Hasil & Riwayat (4–5 hari)
- [ ] `ResultScreen` highlight AnnotatedString + kartu risiko + disclaimer.
- [ ] Room: `ScanEntity`, `ProductEntity`, DAO, `ScanRepository`.
- [ ] `HistoryScreen` + profil alergi → personalisasi peringatan.

### Fase 5 — Barcode & Open Food Facts (3–4 hari)
- [ ] Barcode Scanning pada `ImageAnalysis`, transisi ke lookup.
- [ ] Retrofit `OpenFoodFactsApi` + DTO + merge + cache + error handling.

### Fase 6 — Polish & QA (4–5 hari)
- [ ] Fallback input manual, TTS, dark mode, ID/EN.
- [ ] Instrumented test sensor/permission; UI test alur scan→hasil.
- [ ] Verifikasi build/lint (`./gradlew lint`, unit test).

**Total estimasi: ± 3–4 minggu (part-time).**

---

## 9. Testing

| Jenis | Cakupan |
|---|---|
| Unit test | `IngredientNormalizer`, `IngredientMatcher` (exact/fuzzy/E-number), merge OFF |
| Instrumented | sensor orientation (fake/emulator), permission flow |
| Manual | dataset label nyata: susu, snack, mie instan, minuman |
| UI test | alur scan → hasil (Compose) |

---

## 10. Risiko & Mitigasi

| Risiko | Mitigasi |
|---|---|
| Akurasi OCR pada kemasan melengkung/reflektif | Panduan capture, crop, multi-foto, fallback cloud |
| Kesalahan inferensi "berbahaya" | Hanya laporkan yang tertulis + disclaimer jelas |
| Pemeliharaan kamus & sinonim | JSON versioned + mekanisme update |
| Baterai dari sensor | Unregister di `onPause` |
| Keamanan API key | `local.properties`/proxy; tidak pernah di-commit |

---

## 11. Privasi & Etika
- OCR on-device; gambar tidak diunggah kecuali pengguna menyetujui fallback cloud.
- Open Food Facts hanya menerima kode barcode.
- Disclaimer "bukan alat medis" tampil di onboarding & layar hasil.
- Data riwayat tersimpan lokal (Room), tidak dikirim ke server.

---

## 12. Hal yang Diperlukan Sebelum Mulai
1. Email untuk `User-Agent` Open Food Facts.
2. Billing/API key Google Cloud Vision (atau project Firebase untuk Gemini) — bisa di-stub dulu; arsitektur `CloudOcrEngine` tetap siap.
3. Dataset kamus awal (alergen Kemenkes/BPOM/14 alergen besar Codex + daftar E-number).
