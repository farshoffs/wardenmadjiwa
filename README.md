# Warden Madjiwa v2.0 — standalone
Android TV untuk SM Sains Sultan Mohamad Jiwa. Tiada PHP, web server, akaun cloud atau database luaran. UI HTML/CSS/JS dibundel dalam APK; SQLite dalaman TV menyimpan nama, jadual, PIN dan cache waktu solat. Web preview menggunakan UI yang sama dengan localStorage berasingan.

## Preview web
GitHub Pages: https://farshoffs.github.io/wardenmadjiwa/
Jika belum aktif: Settings → Pages → Deploy from a branch → main → /docs → Save.
Atau clone/download repo dan jalankan `python -m http.server 8080 --directory docs`, buka http://localhost:8080.
Klik Admin dan Isi contoh preview untuk melihat contoh tiga warden hari ini. Preview tidak menyegerakkan data dengan TV. Eksport JSON daripada browser dan import pada TV jika pemilih fail Android tersedia.

## Android TV
Actions → Build Android TV APK → pilih run yang berjaya → artifact WardenMadjiwa-AndroidTV. Ekstrak APK dan pasang. Tiada URL diminta. Tekan BACK pada remote atau pilih Admin untuk membuka panel pentadbir; cipta PIN 4–12 digit pada penggunaan pertama. Tambah nama, pilih tarikh, tandakan seorang atau lebih, simpan. BACK kembali ke dashboard. Data kekal apabila app ditutup atau dikemas kini dengan tandatangan sama, tetapi uninstall/clear data akan memadamnya. Sandarkan JSON.
APK debug untuk sideload, bukan Play Store. Tiada penyegerakan antara peranti. Admin di TV, bukan panel remote melalui telefon.

## Waktu solat
JAKIM e-Solat KDH02; Android mengambil data bulan semasa terus melalui HTTPS dan menyimpan cache dalam SQLite. Jadual dan jam berfungsi tanpa internet; waktu solat hanya muncul jika data tarikh semasa tersedia dalam cache atau berjaya diambil. Web preview cuba fetch terus; CORS mungkin menyekat, lalu memaparkan — tanpa mereka angka. Sahkan zon sebelum penggunaan rasmi. Android TV fizikal belum diuji.

## Build
Android Studio / Java 17 / Gradle 8.9 / SDK 35. Folder docs juga menjadi sumber aset Android; perubahan UI satu tempat. 
