# FoodScan

Aplikasi Android untuk memindai label komposisi produk makanan lewat kamera (OCR), lalu mencocokkannya dengan kamus lokal alergen, aditif (E-number), dan zat berisiko.

Hasil scan menyorot bahan yang perlu diwaspadai, memberi tingkat risiko, dan disimpan sebagai riwayat. Produk ber-barcode juga bisa dicek langsung via [Open Food Facts](https://world.openfoodfacts.org).

> **Disclaimer:** aplikasi ini bukan alat medis. Kamera hanya membaca teks yang tercetak di label. Zat berbahaya yang tidak dicantumkan (formalin, boraks, rhodamin B, dll.) tidak dapat dideteksi tanpa uji laboratorium.

## Fitur

- Preview kamera dengan panduan level dari accelerometer, auto-capture saat posisi stabil.
- OCR on-device (ML Kit) — offline, tanpa upload gambar.
- Normalisasi & tokenisasi teks Indonesia/Inggris, pencocokan kamus exact + fuzzy.
- Daftar bahan mencurigakan bertanda: alergen, aditif, zat berisiko, plus peringatan personal dari profil alergi pengguna.
- Scan barcode → data produk & komposisi dari Open Food Facts (Nutri-Score, NOVA).
- Riwayat scan lokal, kamus bahan, pengaturan tema (system/light/dark).
- Splash screen bermerek dan ikon aplikasi dari logo FoodScan.
- Panduan penggunaan tersedia di Setelan dan sebagai dokumen markdown.

## Teknologi

| Bagian | Pakai |
|---|---|
| Bahasa / UI | Kotlin, Jetpack Compose, Material 3 |
| Kamera | CameraX, ML Kit Text Recognition, ML Kit Barcode Scanning |
| Data lokal | SQLite via `SQLiteOpenHelper` (`foodscan.db`) |
| Jaringan | Open Food Facts REST API |
| Sensor | Accelerometer (`SensorManager`) |
| Test | JUnit4 unit test |

Arsitektur: MVVM ringan dengan layer `domain` sebagai model murni. Min SDK 24, target SDK 36.

## Struktur

```
app/src/main/java/com/dinsy/foodscan/
├── MainActivity.kt            # navigasi + bottom bar
├── data/                      # settings, riwayat, sensor orientasi, API
│   ├── local/                 # SQLite: ScanDatabase, ScanCodec
│   └── remote/                # OpenFoodFacts client
├── domain/Models.kt           # ScanResult, IngredientMatch, enum risiko
├── ml/                        # OcrEngine, Dictionary, IngredientMatcher
└── ui/                        # scan, result, history, dictionary, profile, settings
```

Kamus bahan ada di `app/src/main/assets/dictionary.json`.

## Build

Butuh Android Studio (atau JDK 17 + Android SDK 36) dan perangkat/emulator dengan kamera.

```bash
git clone https://github.com/Dinsyyy/Foodscan.git
cd Foodscan
./gradlew assembleDebug          # APK: app/build/outputs/apk/debug/
./gradlew test                   # unit test
```

File `local.properties` berisi path SDK lokal dan tidak ikut di-commit — Android Studio membuatnya otomatis.

## Izin

`CAMERA`, `INTERNET`, `ACCESS_NETWORK_STATE`. OCR berjalan tanpa internet; internet hanya dipakai untuk lookup barcode.

## Dokumentasi rencana

- [Panduan penggunaan](docs/PANDUAN-PENGGUNAAN.md)
- [Rencana aplikasi](RENCANA-APLIKASI-PEMAINDAI-KOMPOSISI.md) — latar belakang, batasan, dan rencana fitur lengkap.
