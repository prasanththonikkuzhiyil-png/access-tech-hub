## Memulai {#getting-started}

Access Tech Screen Reader adalah pembaca layar untuk Android. Access Tech Screen Reader membacakan apa yang ada di layar dengan text-to-speech, memutar suara dan getaran, serta mengubah cara kerja gerakan sentuh agar Anda dapat menggunakan perangkat tanpa melihat layar. Access Tech Screen Reader juga dapat menampilkan layar di penampil braille serta menerima masukan dari keyboard braille di layar atau keyboard fisik.

### Perangkat dan versi Android {#getting-started-devices}

Access Tech Screen Reader berjalan di:

- Ponsel dan tablet dengan Android 8 atau yang lebih baru.
- Jam tangan Wear OS. Lihat [](#devices-watch).
- Android TV dan Google TV. Lihat [](#devices-tv).

Beberapa fitur memerlukan versi Android yang lebih baru, dan beberapa memerlukan Shizuku atau root, yang memberi Access Tech Screen Reader izin yang hanya diberikan Android melalui adb. Bagian yang menjelaskan fitur tersebut akan menyebutkannya. Lihat [](#updates-shizuku). SandFly Pro adalah langganan yang menambahkan fitur AI. Lihat [](#pro).

### Menginstal Access Tech Screen Reader {#getting-started-install}

Access Tech Screen Reader diterbitkan sebagai file APK di [halaman rilis Access Tech Screen Reader](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest). `AccessTechScreenReader.apk` untuk ponsel, tablet, dan TV, sedangkan `sandfly-wear.apk` untuk jam tangan.

Untuk menginstal Access Tech Screen Reader di ponsel atau tablet:

1. Di ponsel, buka [rilis terbaru](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases/latest) di browser.
2. Unduh `AccessTechScreenReader.apk`.
3. Buka file yang telah diunduh.
4. Jika Android meminta izin, izinkan browser atau pengelola file untuk menginstal aplikasi, lalu kembali dan buka file itu lagi.
5. Pilih **Instal**.

Access Tech Screen Reader terinstal sebagai aplikasi terpisah dengan setelannya sendiri, berdampingan dengan pembaca layar lain yang ada di perangkat. Setelah itu, Access Tech Screen Reader menginstal pembaruannya sendiri. Lihat [](#updates).

Catatan: Di Android 13 dan yang lebih baru, Android dapat memblokir layanan aksesibilitas yang diinstal dari browser atau pengelola file. Jika Access Tech Screen Reader tidak dapat diaktifkan di setelan aksesibilitas, buka info aplikasi untuk Access Tech Screen Reader di setelan Android, buka menu **Lainnya**, lalu pilih **Izinkan setelan yang dibatasi**. Nama item ini bisa berbeda di beberapa ponsel.

### Mengaktifkan Access Tech Screen Reader {#getting-started-turn-on}

Nonaktifkan pembaca layar lain sebelum Anda mengaktifkan Access Tech Screen Reader. Dua pembaca layar yang aktif bersamaan akan sama-sama membacakan layar dan sama-sama menangani gerakan.

1. Buka aplikasi **Setelan** Android.
2. Buka **Aksesibilitas**. Di beberapa ponsel, Access Tech Screen Reader berada di subbagian seperti **Aplikasi terinstal** atau **Aplikasi yang didownload**.
3. Pilih **Access Tech Screen Reader**.
4. Aktifkan tombol beralihnya, lalu konfirmasi.

Access Tech Screen Reader mengucapkan "Access Tech Screen Reader aktif". Pada saat pertama kali, Access Tech Screen Reader membuka dialog tata letak gerakan dan tutorial. Lihat [](#getting-started-first-start).

#### Mengaktifkan dan menonaktifkan Access Tech Screen Reader dengan pintasan aksesibilitas {#getting-started-shortcut}

Android dapat mengaktifkan dan menonaktifkan Access Tech Screen Reader dengan pintasan aksesibilitas, seperti menahan kedua tombol volume selama beberapa detik, atau tombol aksesibilitas. Untuk mengaturnya, buka **Setelan** > **Aksesibilitas** > **Access Tech Screen Reader** di setelan Android dan aktifkan pintasan untuk Access Tech Screen Reader. Pintasan yang tersedia bergantung pada versi Android dan ponsel.

### Yang terjadi pada saat pertama kali {#getting-started-first-start}

Saat pertama kali Access Tech Screen Reader diaktifkan, layar berikut terbuka secara berurutan:

1. Dialog **Pilih gerakan**, di perangkat dengan layar sentuh. Lihat [](#getting-started-gesture-layout).
2. Tutorial Access Tech Screen Reader. Lihat [](#getting-started-tutorial).

Jika Anda sebelumnya menggunakan versi Access Tech Screen Reader yang lebih lama, Access Tech Screen Reader akan membuka halaman tentang fitur baru dari pembaruan tersebut, bukan tutorial. Lihat [](#getting-started-new-features).

Jika Backtalk Aaron terinstal, Access Tech Screen Reader terlebih dahulu menyalin setelan dan label khususnya. Lihat [](#getting-started-backtalk).

#### Memilih tata letak gerakan {#getting-started-gesture-layout}

Dialog **Pilih gerakan** memiliki dua tombol:

- **Gerakan Access Tech Screen Reader**: gerakan default Access Tech Screen Reader. Geseran dua jari diteruskan ke aplikasi, yang menggunakannya untuk menggulir.
- **Gerakan VoiceOver**: gerakan yang menyerupai VoiceOver di iPhone. Geseran dua jari menjalankan perintah Access Tech Screen Reader, seperti membaca dari bagian atas layar.

Menutup dialog tanpa memilih akan memilih gerakan Access Tech Screen Reader. Jika Anda keluar dari dialog dengan Layar utama, dialog terbuka lagi saat Access Tech Screen Reader dimulai berikutnya. Setelah Anda memilih, tutorial terbuka dan mengajarkan gerakan dari tata letak pilihan Anda.

Untuk mengubah tata letak nanti, buka **Gerakan** > **Tata letak gerakan**. Lihat [](#gestures).

#### Tutorial Access Tech Screen Reader {#getting-started-tutorial}

Tutorial Access Tech Screen Reader mengajarkan gerakan dasar melalui pelajaran yang Anda praktikkan langsung di layar. Tutorial ini terbuka saat pertama kali Access Tech Screen Reader diaktifkan. Untuk membukanya lagi nanti, buka **Bantuan & masukan** > **Tutorial Access Tech Screen Reader**, atau gunakan perintah **Buka tutorial**.

Tutorial ini memiliki 16 pelajaran dalam lima bab:

- **Dasar-dasar**: Selamat datang, Jelajahi dengan sentuhan, Berpindah antar-item, Mengaktifkan item, Menjeda ucapan.
- **Membaca**: Kontrol pembacaan, Judul, Membaca terus-menerus.
- **Kontrol dan teks**: Menggulir daftar, Penggeser, Tindakan, Mengetik.
- **Berpindah-pindah**: Kembali, Layar utama, dan notifikasi, Menu Access Tech Screen Reader, Perintah yang berguna.
- **Latihan**: Latihan gerakan.

Setiap pelajaran memberikan satu instruksi, menunggu sampai Anda melakukannya dengan gerakan Anda sendiri, lalu memberikan instruksi berikutnya. Instruksi adalah item pertama setelah nama pelajaran. Access Tech Screen Reader mengucapkan setiap instruksi, juga saat audio lain sedang diputar. Jika tidak ada gerakan atau sentuhan selama 25 detik, Access Tech Screen Reader mengulanginya, paling banyak tiga kali. Instruksi menyebutkan gerakan yang ditetapkan untuk setiap tindakan di setelan gerakan Anda. Jika suatu tindakan tidak memiliki gerakan, langkah tersebut memberi tahu Anda, dan **Lewati langkah** melanjutkan tanpa langkah itu.

Saat suatu pelajaran selesai, Access Tech Screen Reader menyebutkan gerakan mana yang memulai pelajaran berikutnya dan memindahkan fokus ke **Pelajaran berikutnya**, diikuti nama pelajaran tersebut. Pelajaran terakhir memiliki **Selesaikan tutorial**.

Di dalam pelajaran, gerakan yang biasanya membuat Anda keluar dari tutorial, seperti Kembali, Layar utama, aplikasi terbaru, dan notifikasi, tidak keluar dari tutorial. Access Tech Screen Reader mengucapkan apa yang akan dilakukan gerakan tersebut. Menonaktifkan ucapan dan menjeda Access Tech Screen Reader bekerja dengan cara yang sama. Kembali tetap menutup keyboard dan menu. Untuk memilih pelajaran lain atau keluar dari tutorial, gunakan **Daftar isi**, yang mencantumkan semua pelajaran, menunjukkan mana yang sudah selesai, dan membuka pelajaran mana pun. **Tutup tutorial** di dalam **Daftar isi** menutup tutorial.

Tutorial terbuka kembali pada pelajaran yang sedang Anda ikuti, atau pada pelajaran berikutnya jika pelajaran tersebut sudah selesai.

Di **Latihan gerakan**, setiap gerakan mengucapkan nama gerakan dan perintah yang ditetapkan padanya, tanpa menjalankan perintah tersebut. Berpindah ke item berikutnya dan sebelumnya serta mengaktifkan tetap berfungsi agar Anda dapat mencapai **Akhiri latihan**. Untuk membuka pelajaran ini secara langsung, gunakan **Bantuan & masukan** > **Berlatih gerakan**, atau **Berlatih gerakan** di bagian atas layar **Gerakan**.

Catatan: Tutorial hanya menerima gerakan yang dikenali oleh Access Tech Screen Reader. Jika **Kelola gerakan di Access Tech Screen Reader** nonaktif di **Setelan developer**, Android yang mengenali gerakan, dan gerakan navigasi Android dapat keluar dari tutorial. Pelajaran tentang penggeser dan tindakan memerlukan **Kontrol pembacaan** > **Ubah kontrol pembacaan secara otomatis**, yang aktif secara default.

#### Tutorial keyboard {#getting-started-keyboard-tutorial}

Pada perangkat dengan keyboard fisik dan tanpa layar sentuh, Access Tech Screen Reader membuka **Tutorial keyboard Access Tech Screen Reader** saat pertama kali dimulai sebagai gantinya. Tutorial ini mengajarkan pintasan keyboard dari peta tombol Anda dalam 15 pelajaran, termasuk **Daftar pintasan keyboard**, **Mode penjelajahan** untuk halaman web, dan **Latihan keyboard**. Saat perangkat memiliki layar sentuh sekaligus keyboard fisik, **Tutorial Access Tech Screen Reader** membuka dialog berisi **Tutorial gerakan sentuh** dan **Tutorial keyboard**. Lihat [](#keyboards).

Jam tangan dan TV memiliki tutorialnya sendiri. Lihat [](#devices).

#### Halaman fitur baru {#getting-started-new-features}

Setelah pembaruan yang menambahkan fitur, Access Tech Screen Reader membuka halaman yang menjelaskan fitur-fitur tersebut pada saat berikutnya Access Tech Screen Reader dimulai. Untuk membacanya lagi, pilih **Fitur-fitur baru di Access Tech Screen Reader** di bagian atas layar utama setelan Access Tech Screen Reader.

### Gerakan dasar {#getting-started-basics}

Berikut adalah gerakan dari tata letak Access Tech Screen Reader. Tata letak VoiceOver menetapkan sebagian gerakan secara berbeda. Untuk melihat semua gerakan default, lihat [](#appendix-gestures). Untuk mengubah gerakan, lihat [](#gestures).

- **Jelajahi dengan sentuhan**: Gerakkan satu jari di layar. Access Tech Screen Reader membacakan item di bawah jari Anda.
- **Pindah ke item berikutnya atau sebelumnya**: Geser ke kanan atau geser ke kiri.
- **Aktifkan item**: Ketuk dua kali di mana saja di layar. Ketuk dua kali lalu tahan untuk menyentuh lama item tersebut.
- **Gulir**: Geser ke atas atau ke bawah dengan dua jari. Access Tech Screen Reader juga menggulir daftar saat Anda menggeser melewati item terakhir di layar.
- **Hentikan ucapan**: Ketuk dengan dua jari. Ketuk lagi dengan dua jari untuk melanjutkan. Ketuk dua kali dengan tiga jari untuk menonaktifkan atau mengaktifkan ucapan.
- **Kontrol pembacaan**: Geser ke bawah dengan tiga jari, atau putar dua jari searah jarum jam di layar, untuk memilih kontrol pembacaan berikutnya, seperti **Kata**, **Judul**, atau **Kecepatan bicara**. Geser ke atas dengan tiga jari, atau putar dua jari berlawanan arah jarum jam, untuk kontrol pembacaan sebelumnya. Lalu geser ke bawah atau ke atas untuk berpindah menurut item yang dipilih atau mengubah setelan yang dipilih. Lihat [](#reading).
- **Menu Access Tech Screen Reader**: Ketuk dengan tiga jari, geser ke atas lalu ke kanan, atau geser ke bawah lalu ke kanan. Lihat [](#commands).
- **Kembali**: Geser ke bawah lalu ke kiri, atau usap bolak-balik dengan dua jari.
- **Layar utama**: Geser ke atas lalu ke kiri, atau geser ke atas dari tepi bawah.
- **Aplikasi terbaru**: Geser ke kiri lalu ke atas.
- **Notifikasi**: Geser ke kanan lalu ke bawah.
- **Telusuri layar**: Geser ke kiri lalu ke bawah.

Untuk cara Access Tech Screen Reader membaca dan cara berpindah melalui teks, daftar, dan halaman web, lihat [](#reading) dan [](#web).

### Membuka setelan Access Tech Screen Reader {#getting-started-settings}

Untuk membuka setelan Access Tech Screen Reader, lakukan salah satu langkah berikut:

- Buka **Access Tech Screen Reader** di daftar aplikasi perangkat. Ikon aplikasi membuka setelan baik saat Access Tech Screen Reader aktif maupun nonaktif, sehingga Anda dapat mengubah setelan sebelum mengaktifkan Access Tech Screen Reader.
- Pilih **Setelan Access Tech Screen Reader** di menu Access Tech Screen Reader.
- Di setelan Android, buka **Aksesibilitas** > **Access Tech Screen Reader** > **Setelan**.

Layar setelan utama mencantumkan layar setelan berikut: Ucapan, Panjang respons, Suara dan getaran, Output audio, Sentuhan, Gerakan, Pintasan keyboard, Tombol volume, Perintah, Kontrol pembacaan, Menu Access Tech Screen Reader, Menu kustom, Makro, Perintah suara, Navigasi, Mengetik, Braille, Tampilan, Notifikasi, Terjemahan, Deskripsi gambar dan layar, Layanan AI, SandFly Pro, Skrip, Label khusus, Setelan cepat, Ringkasan, Jeda dan nonaktifkan, Profil setelan, Cadangkan dan pulihkan, Update dan penginstalan, Shizuku dan root, Bantuan & masukan, dan Setelan developer. Beberapa layar tidak ditampilkan di jam tangan dan TV, atau di perangkat yang tidak memiliki perangkat keras yang diperlukan fitur tersebut.

**Setelan aksesibilitas Android**, setelah **Shizuku dan root**, membuka **Aksesibilitas** di setelan Android. Kembali akan membawa Anda ke setelan Access Tech Screen Reader.

#### Menelusuri setelan {#getting-started-search}

**Telusuri**, di bagian atas layar setelan utama, mencari setelan dan perintah di setiap layar setelan.

1. Pilih **Telusuri**.
2. Ketik satu kata atau lebih, lalu cari.
3. Pilih salah satu hasil.

Setiap hasil memuat semua kata yang Anda ketik di judul atau deskripsinya, termasuk di dalam sebuah kata. Huruf besar/kecil dan aksen diabaikan. Setiap hasil menampilkan judulnya serta layar dan kategori yang mengarah ke sana, seperti **Ucapan** > **Menghentikan ucapan**. Memilih suatu setelan akan membuka layarnya dengan setelan tersebut difokuskan. Memilih suatu perintah akan membukanya di **Perintah**.

Layar **Gerakan** dan **Pintasan keyboard** memiliki **Telusuri** sendiri, yang mencari gerakan atau pintasan berdasarkan namanya atau perintah yang ditetapkan padanya.

### Panduan pengguna {#getting-started-user-guide}

Panduan ini dibuka dari **Bantuan & masukan** > **Panduan pengguna** di setelan Access Tech Screen Reader. Panduan diawali daftar isi, dan tautan di dalam teks mengarah ke bagian yang disebutkannya. Panduan ditampilkan dalam bahasa Access Tech Screen Reader. Bab yang belum diterjemahkan ke bahasa tersebut ditampilkan dalam bahasa Inggris.

Sebagian besar layar setelan Access Tech Screen Reader memiliki **Bantuan** di bilah aplikasi, setelah judul layar. **Bantuan** membuka bagian panduan ini tentang layar tersebut. Tautan di bagian itu ke bagian lain membuka bagian tersebut, dan **Kembali ke daftar isi** membuka seluruh panduan.

### Pindah dari Backtalk Aaron {#getting-started-backtalk}

Access Tech Screen Reader menggantikan Backtalk Aaron, yang tidak lagi menerima pembaruan. Build terakhir Backtalk Aaron menawarkan Access Tech Screen Reader sebagai pembaruan, dengan notifikasi atau dialog **Backtalk Aaron sekarang menjadi Access Tech Screen Reader**.

1. Di Backtalk Aaron, ketuk notifikasi pembaruan, atau pilih **Periksa pembaruan**, lalu **Instal**.
2. Access Tech Screen Reader terinstal berdampingan dengan Backtalk Aaron, dan setelan aksesibilitas Android terbuka.
3. Aktifkan Access Tech Screen Reader. Access Tech Screen Reader menyalin setelan dan label khusus dari Backtalk Aaron, lalu Backtalk Aaron menonaktifkan dirinya sendiri.
4. Ketuk notifikasi **Setelan disalin dari Backtalk Aaron** untuk menghapus instalan Backtalk Aaron.

Access Tech Screen Reader menerima rilis stabil. Untuk mendapatkan build pengembangan juga, aktifkan **Update dan penginstalan** > **Build pengembangan**. Lihat [](#updates-channels).

Model AI di perangkat tidak ikut disalin. Unduh kembali model tersebut di Access Tech Screen Reader. Lihat [](#descriptions). Jika Anda menggunakan keyboard braille, aktifkan kembali untuk Access Tech Screen Reader. Lihat [](#braille).

Jika Anda menggunakan pintasan aksesibilitas, berikan Access Tech Screen Reader izin untuk mengubah setelan aman sebelum Anda mengaktifkannya. Access Tech Screen Reader kemudian memindahkan pintasan aksesibilitas dan keyboard braille dari Backtalk Aaron ke dirinya sendiri. Dari komputer, jalankan:

```
adb shell pm grant io.github.aaron_gh.sandfly android.permission.WRITE_SECURE_SETTINGS
```

Tanpa izin ini, atur kembali pintasan untuk Access Tech Screen Reader di setelan aksesibilitas Android.

Untuk menggunakan file setelan yang diekspor dari Backtalk, lihat [](#profiles).
