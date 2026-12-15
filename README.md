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
JAKIM e-Solat KDH02; Android mengambil data bulan semasa terus melalui HTTPS dan menyimpan cache dalam SQLite. Jadual dan jam berfungsi tanpa internet; waktu solat hanya muncul jika data tarikh semasa tersedia dalam cache atau berjaya diambil. Web preview cuba fetch terus; CORS mungkin menyekat, lalu memaparkan — tanpa mereka angka. Sahkan zon sebelum penggunaan rasmi. Android TV fizikal belum diuji.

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
