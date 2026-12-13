## Jam tangan dan TV {#devices}

Access Tech Screen Reader berjalan di jam tangan Wear OS serta di Android TV dan Google TV. Bab ini menjelaskan perbedaan Access Tech Screen Reader pada perangkat-perangkat tersebut dibandingkan di ponsel. Semua hal lain di panduan ini juga berlaku di sana, kecuali fitur yang memerlukan layar sentuh, ponsel, atau perangkat keras yang tidak dimiliki perangkat tersebut.

### Jam tangan Wear OS {#devices-watch}

Jam tangan memiliki build Access Tech Screen Reader tersendiri, yaitu `sandfly-wear.apk`. Build ini memiliki setelan yang sama seperti di ponsel, kecuali setelan untuk fitur yang tidak didukung jam tangan.

#### Menginstal Access Tech Screen Reader di jam tangan {#devices-watch-install}

Anda menginstal `sandfly-wear.apk` dari komputer menggunakan adb.

1. Unduh `sandfly-wear.apk` dari [rilis terbaru](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) ke komputer.
2. Di jam tangan, aktifkan opsi developer, lalu aktifkan **ADB debugging** dan debugging nirkabel. Langkahnya bergantung pada jam tangan. Pada sebagian besar jam tangan, ketuk nomor build di setelan **Tentang** tujuh kali untuk memunculkan opsi developer.
3. Di komputer, hubungkan ke jam tangan dengan `adb connect` diikuti alamat yang ditampilkan setelan debugging nirkabel jam tangan. Beberapa jam tangan perlu dipasangkan terlebih dahulu dengan `adb pair`.
4. Jalankan:

   ```
   adb install sandfly-wear.apk
   ```

5. Di jam tangan, aktifkan Access Tech Screen Reader di setelan aksesibilitas.

Untuk membuka setelan Access Tech Screen Reader di jam tangan, buka **Access Tech Screen Reader** di daftar aplikasi jam tangan. Saat pertama kali Access Tech Screen Reader diaktifkan, tutorial jam tangan akan terbuka.

#### Gerakan di jam tangan {#devices-watch-gestures}

Layar jam tangan hanya melacak maksimal dua jari, sehingga gerakan tiga atau empat jari tidak tersedia. Geseran dua jari diteruskan ke aplikasi untuk menggulir.

Jam tangan menggunakan gerakan default ponsel, kecuali:

| Gerakan | Perintah di jam tangan |
| --- | --- |
| Ketuk dua kali lalu tahan dengan 2 jari | Buka menu Access Tech Screen Reader |
| Ketuk tiga kali lalu tahan dengan 2 jari | Aktifkan atau nonaktifkan ucapan |
| Geser kiri lalu atas | Ulangi frasa terakhir yang diucapkan |
| Geser kanan lalu atas | Naikkan volume |
| Geser kanan lalu bawah | Turunkan volume |
| Geser kiri lalu bawah | Tidak ditetapkan |

Untuk gerakan default ponsel, lihat [](#appendix-gestures). Untuk mengubah gerakan, buka **Gerakan**. Lihat [](#gestures).

#### Setelan dan fitur di jam tangan {#devices-watch-settings}

Di jam tangan:

- Kontrol pembacaan menyertakan **Gulir** dan **Volume aksesibilitas** secara default. Lihat [](#reading).
- Menu Access Tech Screen Reader dapat digulir agar setiap item dapat dijangkau. **Deskripsikan layar** tidak ada di menu secara default. Item untuk menonaktifkan Access Tech Screen Reader bernama **Nonaktifkan**. Lihat [](#commands).
- **Fitur-fitur baru di Access Tech Screen Reader** bernama **Yang baru**.
- Fitur menjeda Access Tech Screen Reader tidak tersedia, dan **Lanjutkan Access Tech Screen Reader** tidak ditampilkan. Lihat [](#pause).
- **Berlatih gerakan** tidak ada di **Bantuan & masukan**. Gunakan **Berlatih gerakan** di bagian atas **Gerakan**, yang membuka latihan gerakan dari tutorial jam tangan.
- **Uji ketepatan gerakan** dan **Latihan keyboard** tidak ada di **Bantuan & masukan**.
- **Riwayat versi** dan **Kebijakan privasi** menampilkan alamat halaman jika jam tangan tidak memiliki browser.

Fitur-fitur berikut tidak tersedia di jam tangan, dan setelannya tidak ditampilkan: skrip, makro, menu kustom, kontrol pembacaan kustom, perintah suara, sentuhan langsung, ketuk belakang, goyang, setelan gerakan tepi dan sudut, keyboard braille, keyboard tulisan tangan, keyboard Access Tech Screen Reader, AI di perangkat, **Gunakan Access Tech Screen Reader sebagai wallpaper**, **Speaker saat jauh dari telinga**, **Reset audio aksesibilitas setelah panggilan**, **Pintasan tombol volume saat layar mati**, dan **Tampilkan petunjuk untuk menonaktifkan Access Tech Screen Reader**.

Untuk notifikasi di jam tangan Samsung, lihat [](#notifications).

#### Pembaruan di jam tangan {#devices-watch-updates}

Jam tangan memperbarui ke build baru `sandfly-wear.apk`, seperti dijelaskan di [](#updates). Jam tangan mengunduh pembaruan melalui Wi-Fi-nya sendiri jika Wi-Fi tersedia, bukan melalui ponsel, dan menampilkan progresnya di notifikasi. Jika dialog penginstalan tidak terbuka, misalnya karena layar mati selama pengunduhan, ketuk notifikasi **Pembaruan Access Tech Screen Reader telah diunduh**.

### Android TV {#devices-tv}

File `AccessTechScreenReader.apk` yang sama dengan versi ponsel dapat diinstal di Android TV dan Google TV.

#### Menginstal Access Tech Screen Reader di TV {#devices-tv-install}

1. Di TV, aktifkan opsi developer dan debugging jaringan. Langkahnya bergantung pada TV.
2. Di komputer pada jaringan yang sama, hubungkan ke TV dengan `adb connect` diikuti alamat IP TV.
3. Unduh `AccessTechScreenReader.apk` dari [rilis terbaru](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) lalu jalankan:

   ```
   adb install sandfly.apk
   ```

4. Di TV, aktifkan Access Tech Screen Reader di setelan aksesibilitas. Pada sebagian besar TV, lokasinya di **Setelan** > **Preferensi Perangkat** > **Aksesibilitas**.

Pada banyak TV, menekan dan menahan tombol Kembali dan Bawah di remote secara bersamaan selama 3 detik akan mengaktifkan atau menonaktifkan Access Tech Screen Reader. Ini adalah pintasan aksesibilitas TV, yang juga dapat Anda atur di setelan TV.

Untuk membuka setelan Access Tech Screen Reader, pilih **Setelan Access Tech Screen Reader** di daftar aplikasi pada layar utama TV.

#### Menggunakan remote {#devices-tv-remote}

Di TV, remote digunakan untuk memindahkan fokus:

- Tombol panah memindahkan fokus ke item berikutnya di atas, bawah, kiri, atau kanan.
- Tombol Pilih mengaktifkan item yang difokuskan. Jika item yang difokuskan tidak dapat diaktifkan, tombol Pilih diteruskan ke aplikasi.
- Tekan dan tahan tombol Pilih untuk menyentuh lama item yang difokuskan.
- Pada penggeser, tombol Pilih memulai mode penggeser, dan Access Tech Screen Reader mengucapkan "Mode penggeser dimulai". Tombol panah kemudian mengubah nilainya. Tekan Pilih lagi untuk mengakhiri mode penggeser.
- Jika **Setelan developer** > **Aktifkan debug pohon node** aktif, tombol pencarian menuliskan pohon item di layar ke log sistem. Lihat [](#help-developer).

Access Tech Screen Reader tidak menangani tombol panah dan tombol Pilih saat keyboard di layar sedang ditampilkan. Untuk keyboard fisik, lihat [](#keyboards).

#### Setelan dan fitur di TV {#devices-tv-settings}

Di TV:

- Setelan untuk fitur yang memerlukan layar sentuh atau ponsel tidak ditampilkan. Contohnya **Gerakan**, **Uji ketepatan gerakan**, **Sentuhan langsung**, **Pembacaan status**, **Gunakan ringkasan Access Tech Screen Reader**, **Gunakan daftar notifikasi Access Tech Screen Reader**, **Speaker saat jauh dari telinga**, dan **Deskripsi gambar dan layar**. Layar setelan **Menu Access Tech Screen Reader** dan **Kontrol pembacaan** juga tidak ditampilkan.
- Fitur menjeda Access Tech Screen Reader tidak tersedia, dan **Lanjutkan Access Tech Screen Reader** tidak ditampilkan. Lihat [](#pause).
- Item pertama di **Bantuan & masukan** membuka tutorial TV jika TV memilikinya. Jika tidak, item tersebut bernama **Bantuan**.
- TV sering kali tidak menampilkan notifikasi, sehingga notifikasi pembaruan mungkin tidak muncul. Untuk memperbarui, buka **Update dan penginstalan** > **Periksa pembaruan**. Lihat [](#updates-check).
