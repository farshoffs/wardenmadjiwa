# Warden Madjiwa
Dashboard Android TV untuk SM Sains Sultan Mohamad Jiwa. Paparan 16:9, jam/tarikh Malaysia, senarai warden hari ini (lebih daripada seorang disokong), waktu solat e-Solat JAKIM KDH02, kemas kini setiap 20 saat dan cache tempatan untuk tarikh semasa. Panel pentadbir mengurus nama dan jadual tarikh.

## Deploy
1. Hos folder **server/** sahaja pada pelayan HTTPS dengan PHP 8.1+, PDO SQLite dan akses HTTPS keluar ke e-solat.gov.my (allow_url_fopen).
2. Sediakan direktori peribadi yang boleh ditulis oleh proses PHP di luar document root, contoh /var/lib/wardenmadjiwa. Tetapkan environment WARDEN_DB=/var/lib/wardenmadjiwa/data.sqlite. Jangan letakkan database dalam folder public.
3. Tetapkan WARDEN_PASSWORD_HASH kepada hash daripada PHP password_hash($password, PASSWORD_DEFAULT). Jana secara tempatan menggunakan PHP interaktif; jangan commit password atau hash ke GitHub. Pastikan pemboleh ubah ini disampaikan kepada PHP-FPM/Apache.
4. Buka index.html untuk dashboard dan admin.html untuk log masuk. Tambah nama warden, pilih tarikh, tandakan nama dan simpan. Jadual boleh dikosongkan dengan membuang semua tanda. Padam warden turut memadam semua tugasnya.
5. Hadkan akses dashboard ke rangkaian sekolah atau gunakan kawalan akses rangkaian yang sesuai; nama warden hari ini ialah data yang dipaparkan oleh API tanpa log masuk. Admin memerlukan HTTPS, sesi dan CSRF. Sandarkan SQLite secara berkala.

## Android TV
Buka tab Actions > Build Android TV APK > Run workflow atau gunakan build daripada push. Muat turun artifact WardenMadjiwa-AndroidTV, ekstrak app-debug.apk dan sideload ke TV. Pada pelancaran pertama masukkan URL HTTPS penuh bagi index.html di server anda. Tekan BACK pada remote untuk mengubah URL. APK debug ialah untuk ujian/sideload, bukan keluaran Play Store.

Alternatif: buka android/ dalam Android Studio dan build APK debug. Java 17, Gradle 8.9, AGP 8.7.3, Android SDK 35.

## Nota
GitHub Pages tidak menjalankan PHP. Perlu hosting PHP berasingan; repo menyimpan kod sahaja. Tiada nama sebenar atau kata laluan dimasukkan. Waktu solat akan menunjukkan tanda — jika JAKIM belum boleh dicapai dan tiada cache hari berkenaan. Zon KDH02 digunakan sebagai andaian untuk Kuala Muda; sahkan dengan pihak sekolah sebelum penggunaan rasmi. Aplikasi belum diuji pada TV fizikal.
