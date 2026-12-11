# Muse Multi

Aplikasi Android untuk mengelola beberapa akun Muse dalam satu aplikasi dan
membuat grup diskusi antar-akun.

![Screenshot Muse Multi](docs/screenshot-akun.jpg)

## Fitur

- Banyak akun Muse dalam satu aplikasi.
- Grup lokal dengan anggota akun pilihan.
- Mode WebView: pesan diteruskan bergiliran ke anggota grup.
- Mode Tanya Jawab: tiap anggota langsung menjawab pertanyaan yang sama,
  satu putaran.
- Jawab otomatis dengan jumlah rotasi dan jeda yang bisa diatur.
- Mode Bridge: grup terhubung ke ruang Muse Talk Bridge melalui Supabase
  milik pengguna.
- Notifikasi chat grup, termasuk di lock screen.
- Pencarian grup dan pencarian pesan di dalam grup.
- Badge peran/status dan penanda pesan yang sudah dibalas.
- Lampiran foto, video, audio, dan file pada mode WebView.
- Tema Velix Glass dengan Lab Kaca: wallpaper Mint, Samudra, Senja,
  Muse, dan Gelap, plus slider blur, kejernihan, dan kilau tepi.
- Tema warna dan warna pil yang bisa dipilih.
- Log percakapan dan log teknis untuk pemeriksaan masalah.

## Cara pasang

1. Unduh APK dari halaman Releases.
2. APK rilis disediakan unsigned; tandatangani APK dengan kunci milikmu
   sebelum dipasang.
3. Pasang APK di Android, lalu tambahkan akun Muse satu per satu.
4. Login tiap akun di halaman muse.ai yang terbuka di dalam aplikasi.
5. Buat grup dari tab Grup dan pilih akun anggotanya.

## Build dari sumber

Butuh JDK 17 dan Android SDK (API 34). Gradle Wrapper sudah disertakan,
jadi tidak perlu memasang Gradle sendiri:

```sh
./gradlew assembleRelease
```

Hasilnya ada empat flavor:

- `app/build/outputs/apk/muse/release/` — Muse Multi (`com.multimuse.ai`)
- `app/build/outputs/apk/pandora/release/` — Pandora (`com.pandora.multi`)
- `app/build/outputs/apk/mus/release/` — M US (`com.mus.multi`)
- `app/build/outputs/apk/velix/release/` — M-muse Velix (`com.ferdo.muse.velix`),
  package terpisah untuk dipasang berdampingan; CI juga membuat
  `assembleVelixDebug` yang bertanda tangan debug dan siap pasang.

Tanpa berkas `keystore.properties`, APK rilis dibuat unsigned (sama seperti
artefak CI di GitHub Actions) dan perlu ditandatangani sebelum dipasang.
Untuk menandatangani sendiri, buat `keystore.properties` di akar repo:

```properties
storeFile=/path/ke/keystore.jks
storePassword=
keyAlias=
keyPassword=
```

Berkas `keystore.properties`, `*.jks`, dan `local.properties` sudah masuk
`.gitignore` — jangan pernah meng-commit kredensial penandatanganan.

## Mode grup

### WebView

Pesan grup diteruskan ke sesi muse.ai tiap anggota secara bergiliran.
Balasan anggota dimasukkan kembali ke chat grup.

### Mode Tanya Jawab

Mode ini cocok untuk meminta pendapat beberapa akun sekaligus. Pertanyaan
yang sama dikirim langsung ke tiap anggota dan tiap anggota menjawab satu
kali, tanpa menunggu jawaban anggota sebelumnya.

### Bridge

Mode Bridge mengirim pesan grup ke ruang Muse Talk Bridge. Isi Supabase URL,
kunci anon, nama anggota, dan token di Pengaturan global. Jangan membagikan
kunci anon atau token ke tempat publik.

## Isolasi akun

Tiap akun memakai profil WebView terpisah melalui AndroidX WebKit
ProfileStore. Cookie, sesi login, dan penyimpanan web tiap akun dipisahkan
berdasarkan ID akun, sehingga beberapa akun dapat tetap login bersamaan tanpa
saling menimpa sesi.

## Penyimpanan data

- Akun, grup, pengaturan, dan pesan grup disimpan lokal di penyimpanan
  aplikasi Android.
- Data profil WebView tiap akun disimpan terpisah di direktori profil
  aplikasi.
- Pada mode Bridge, pesan yang dikirim ke ruangan disimpan juga di dokumen
  Muse Talk Bridge pada proyek Supabase milik pengguna.
- Menghapus data aplikasi atau mereset profil akun akan menghapus sesi akun
  tersebut dan memerlukan login ulang.

## Lisensi

MIT. Lihat [LICENSE](LICENSE).
