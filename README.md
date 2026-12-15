# Warden Madjiwa v3.0 — standalone + LAN
Android TV untuk SM Sains Sultan Mohamad Jiwa. Tiada PHP, hosting web, akaun cloud atau database luaran. Server HTTP LAN pilihan berjalan dalam aplikasi TV. UI HTML/CSS/JS dibundel dalam APK; SQLite dalaman TV menyimpan nama, jadual, PIN dan cache waktu solat. Web preview menggunakan UI yang sama dengan localStorage berasingan.

## Preview web
GitHub Pages: https://farshoffs.github.io/wardenmadjiwa/
Jika belum aktif: Settings → Pages → Deploy from a branch → main → /docs → Save.
Atau clone/download repo dan jalankan `python -m http.server 8080 --directory docs`, buka http://localhost:8080.
Klik Admin dan Isi contoh preview untuk melihat contoh tiga warden hari ini. Preview tidak menyegerakkan data dengan TV. Eksport JSON daripada browser dan import pada TV jika pemilih fail Android tersedia.

## Android TV
Actions → Build Android TV APK → pilih run yang berjaya → artifact WardenMadjiwa-AndroidTV. Ekstrak APK dan pasang. Tiada URL diminta. Tekan BACK pada remote atau pilih Admin untuk membuka panel pentadbir; cipta PIN 4–12 digit pada penggunaan pertama. Tambah nama, pilih tarikh, tandakan seorang atau lebih, simpan. BACK kembali ke dashboard. Data kekal apabila app ditutup atau dikemas kini dengan tandatangan sama, tetapi uninstall/clear data akan memadamnya. Sandarkan JSON.
APK debug untuk sideload, bukan Play Store. Admin boleh diakses melalui TV atau LAN. Semua peranti LAN menggunakan SQLite TV yang sama; GitHub Pages tetap preview berasingan.

## Waktu solat
Versi 3.3 menggunakan import manual JSON JAKIM KDH02. Tiada auto-fetch. Waktu dan Hijri dibaca daripada takwim tersimpan dalam SQLite (preview localStorage), dengan data yang tiada dipaparkan sebagai tidak tersedia.

## Build
Android Studio / Java 17 / Gradle 8.9 / SDK 35. Folder docs juga menjadi sumber aset Android; perubahan UI satu tempat. 

## Ujian LAN (v3)
1. Sambungkan TV dan telefon/laptop ke Wi-Fi atau LAN dipercayai. Buka app dan panel admin pada TV (BACK), cipta PIN jika belum ada.
2. Klik Hidupkan server LAN. Alamat IPv4 persendirian TV dengan port 8080 dipaparkan. Klik Jana kod sambungan (12 aksara heksadesimal, satu penggunaan, 10 minit).
3. Buka alamat /admin.html pada browser telefon/laptop. Masukkan kod tersebut, bukan PIN TV. Simpan jadual; dashboard TV membaca SQLite terus dan dikemas kini automatik. Eksport/import JSON dan segar semula dashboard tersedia dalam panel LAN.
4. Kod baharu membatalkan sesi lama; sesi tamat selepas 30 minit tidak aktif atau maksimum 8 jam. Matikan server pada TV untuk menutup akses. Server bermula secara manual selepas app dilancarkan; berhenti jika app dimusnahkan atau IP berubah. Tiada auto-start selepas reboot pada versi ini.
5. HTTP tidak disulitkan: gunakan LAN terkawal sahaja, jangan port-forward ke internet atau gunakan Wi-Fi awam. Akses memerlukan rangkaian tanpa client isolation. IP boleh dirizabkan di router. Server hanya bind IPv4 persendirian Wi-Fi/Ethernet, menolak Host/Origin lain, token diperlukan bagi data, simpanan menggunakan semakan versi supaya suntingan bertindih tidak menimpa data. Tiada QR atau HTTPS pada percubaan ini.
6. GitHub Pages tidak boleh menguji server Android sebenar; preview tetap menggunakan localStorage. APK dan TV fizikal perlu diuji.

## Slideshow (v3.1)
Dashboard minimal dengan gambar bulat. Admin tempatan, admin LAN dan preview web mempunyai Pengurusan Slideshow: tambah/padam, aktif/nonaktif, naik/turun susunan, tempoh 3–60 saat. Maksimum 6 gambar, dimampatkan JPEG sehingga 720px, disimpan dalam rekod SQLite berasingan (preview: localStorage). Fail asli tidak disimpan. TV menyemak perubahan setiap 5 saat. Logo sekolah ialah fallback apabila slideshow dimatikan/tiada gambar. Admin LAN memerlukan pairing seperti biasa. Eksport/import jadual JSON sedia ada tidak termasuk gambar. Gunakan browser telefon/laptop untuk upload jika TV tiada pemilih fail. Preview tidak berkongsi gambar dengan TV.

## Design v3.2 — Royal Blue & Gold
Dashboard tiga kolum seperti rujukan: slideshow berbingkai lengkung emas di kiri, senarai warden di tengah, waktu solat di kanan. Jam 12 jam, tarikh Hijri menggunakan data JAKIM jika tersedia. Syuruk dikekalkan; jika tiada gambar, lencana sekolah digunakan. Upload foto sekolah sendiri melalui admin LAN atau preview. Nama, masa dan gambar tidak dihardcode.

## Takwim offline (v3.3)
Buka https://www.e-solat.gov.my/index.php?r=esolatApi/takwimsolat&period=year&zone=KDH02 pada peranti berinternet. Simpan respons JSON ke fail, kemudian import di Pentadbir > Takwim Waktu Solat & Hijri. Format mesti mengandungi zone KDH02 dan prayerTime dengan date, hijri, fajr, syuruk, dhuhr, asr, maghrib, isha. Tarikh asal JAKIM DD-Mmm-YYYY ditukar ke ISO; waktu dan Hijri daripada fail sahaja. Import bulanan atau tahunan boleh digabungkan; tarikh bertindih diganti, maksimum 3,660 rekod. Eksport berasingan tersedia. Tiada sokongan XLSX pada versi ini. Jika link API berubah, dapatkan JSON daripada portal rasmi; jangan gunakan data rekaan. GitHub Pages preview menyimpan takwim di browser sendiri, LAN admin menyimpan pada TV. Takwim lama yang di-cache automatik tidak digunakan lagi; import diperlukan selepas naik taraf. Muat turun tahun seterusnya apabila dikeluarkan.

## QR Admin LAN (v3.4)
Klik ikon gear atau BACK dari dashboard TV. Masukkan/cipta PIN tempatan, pilih Papar QR; server LAN dimulakan automatik pada IP Wi-Fi/Ethernet persendirian. Imbas QR dan buka pautan pada telefon dalam rangkaian sama; browser menukar kod sekali guna kepada sesi admin secara automatik. Kod QR mengandungi URL dengan kod sambungan dalam fragment, bukan PIN; fragment dibuang daripada address bar sebelum pairing. Kod tamat 10 minit dan hanya boleh digunakan sekali. Jana QR baharu membatalkan sesi LAN sebelumnya. Tutup dialog untuk kembali ke dashboard; server kekal aktif sehingga dimatikan/app ditutup/IP berubah. Admin pada TV masih tersedia. QR dijana secara offline dengan ZXing. GitHub Pages tidak boleh menjana QR sebenar TV; ikon membuka admin preview biasa. HTTP LAN tidak disulitkan, jangan port-forward atau gunakan Wi-Fi awam.

## Pembetulan takwim v3.4.1
Import menerima nama bulan Melayu dan Inggeris termasuk Mac, Mei, Ogos, Okt dan Dis. Untuk TV v3.4 tanpa pemasangan semula, gunakan https://farshoffs.github.io/wardenmadjiwa/takwim-converter.html untuk menukar tarikh kepada ISO; kemudian import JSON hasil penukaran. Data diproses secara tempatan pada browser.


## Tema Madjiwa & Hebahan (v3.5)
Tema maroon/emas/hijau berdasarkan logo sekolah. Marquee HEBAHAN di bawah dashboard, tetapan teks (2,000 aksara), kelajuan dan aktif/nonaktif dalam Pentadbir LAN atau TV. Default ialah ucapan selamat datang; teks kosong atau nyahaktif menyembunyikan bar. Data disimpan dalam rekod SQLite berasingan, dikemas kini pada dashboard setiap 3 saat. Preview web menggunakan localStorage. Backup jadual JSON tidak merangkumi hebahan.


## Media Edition v3.6
Paparan media besar 60% kiri (object-fit contain), warden hari ini/esok di kanan atas, 6 waktu solat dalam grid 3x2 di kanan bawah. Sehingga 20 media aktif/tidak aktif gabungan. Gambar JPG/PNG/WebP hingga 15 MiB; video MP4/WebM hingga 25 MiB, autoplay mute hingga tamat sebelum slaid seterusnya; jika video rosak atau tersangkut melebihi 30 saat, skip. MP4 H.264 disyorkan. Media dalam storan dalaman fail TV, metadata SQLite. Gambar v3.5 dimigrasi secara automatik tanpa memadam rekod asal. Upload LAN menggunakan multipart dan sesi admin sedia ada, atau picker TV. Preview GitHub Pages menggunakan IndexedDB, tidak disegerakkan dengan TV. Backup jadual JSON tidak termasuk media. Ruang bebas minimum 64 MiB selain ruang upload; codec bergantung pada TV.