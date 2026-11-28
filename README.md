# CBT ASSISTANT — Starter Android Project

Proyek awal untuk pendamping **belajar dan simulasi**.

## Yang tersedia dalam kode
- Aplikasi Android native sederhana.
- Floating button yang bisa digeser (izin overlay Android diperlukan).
- Panel pop-up dengan tombol tutup.
- Pilihan mode **Otomatis** atau **Pilih Pelajaran**.
- 11 mata pelajaran: PAI, Bahasa Indonesia, Bahasa Inggris, PJOK, Matematika, Bahasa Cirebon, IPA, IPS, PPKn, Prakarya, Informatika.
- Input soal latihan secara manual.
- Contoh respons demo lokal untuk menunjukkan alur saran jawaban dan pembahasan.
- Mode senyap: tidak ada audio.
- Tombol sembunyikan floating button melalui aplikasi utama.

## Belum tersedia / belum diuji
- AI online sungguhan belum terhubung.
- Model AI offline belum disertakan.
- Riwayat permanen, KKM, tema gelap/terang, dan scan layar belum diimplementasikan.
- APK belum dikompilasi atau diuji di perangkat.

## Batasan keselamatan
Aplikasi ini tidak mengambil tangkapan layar, tidak membaca layar aplikasi CBT lain, tidak memakai Accessibility Service untuk mengambil soal, dan tidak mengklik atau mengisi jawaban otomatis. Gunakan input manual hanya untuk materi latihan/simulasi. Tidak dirancang untuk menyamarkan aktivitas atau membantu mengakali pengawasan ujian.

## Membuat APK lewat GitHub Actions
1. Buat repository baru di GitHub.
2. Unggah seluruh isi folder proyek ini, termasuk folder `.github`.
3. Buka tab **Actions**.
4. Jalankan workflow **Build Android APK**.
5. Setelah selesai, unduh artifact `cbt-assistant-debug-apk`.
6. Ekstrak artifact untuk memperoleh `app-debug.apk`.

Proyek ini adalah starter source, bukan APK jadi. Build pertama mungkin memerlukan penyesuaian versi Gradle/Android Gradle Plugin jika lingkungan GitHub berubah.
