# ALOSAURUS (Tugas Anggota 1 — Modul 1 & Modul 2)
**Auction Live Online System for Accounts, Unique Rare-items, and User Synchronization**

Proyek ini berfokus khusus pada tugas **Anggota 1 (Katalog, Item & Seller)** menggunakan arsitektur **3-Tier + WebSocket Server** serta pola **MVC**, **Service Layer**, dan **DAO**:

### Ruang Lingkup Fitur
1. **Modul 1: Katalog Akun, Utilitas & Item Langka**
   - **1.1 CRUD Master Item & Referensi**: Tambah, lihat, ubah, dan hapus `items`, `kategori_item`, `game_platform`, `rarity_item`, dan `jalur_penjualan`.
   - **1.2 Pencarian & Filter Data Besar**: Pencarian debounced + filter kategori, platform, rarity, dan status dengan server-side pagination untuk **500.000 data** melalui `SwingWorker` agar UI tetap responsif.
2. **Modul 2: Manajemen Seller & Kurasi Item**
   - **2.1 CRUD Data Seller**: Kelola profil penjual, kontak, status verifikasi, dan rating.
   - **2.2 Kurasi & Status Lot**: Menentukan status kurasi, jalur penjualan (**Live Auction** / **Direct Flash Sale**), status lot, serta catatan kurator pada `kurasi_lot`.
3. **Fitur Pendukung Penilaian**
   - **UI Responsif**: `MainFrame`, `ItemCatalogPanel`, dan `KurasiLotPanel` beradaptasi otomatis saat ukuran jendela diubah (mode sidebar desktop vs top-bar kompak dan grid filter 6 kolom vs 2 kolom).
   - **Realtime WebSocket (>2 fitur)**: Sinkronisasi otomatis antar client untuk event `item_updated`, `referensi_updated`, `seller_updated`, dan `lot_status_changed`.

---

## Struktur Direktori
- `client-swing/` — Client-Tier Java Swing (`FlatLaf`, `MigLayout`, `Gson`, `Java-WebSocket`)
- `d:\laragon\www\alosaurus-api-php` — Application-Tier PHP Native REST API
- `websocket-server/` — Realtime WebSocket Server Node.js (`ws` + `express` port `3000`)
- `database/` — Skema MySQL (`alosaurus_schema.sql`), seed spreadsheet (`alosaurus_seed.sql`), dan generator 500k data (`generate_alosaurus_500k.py`)

---

## Cara Menjalankan
1. **Database MySQL (Laragon)**:
   ```powershell
   mysql -u root < d:\pboproject2026\alosaurus\database\alosaurus_schema.sql
   mysql -u root < d:\pboproject2026\alosaurus\database\alosaurus_seed.sql
   ```
   *(Untuk uji beban 500.000 baris)*:
   ```powershell
   python d:\pboproject2026\alosaurus\database\generate_alosaurus_500k.py
   mysql -u root < d:\pboproject2026\alosaurus\database\alosaurus_data_500k.sql
   ```
2. **Application-Tier PHP**: Aktifkan Apache & MySQL di Laragon, lalu uji `http://localhost/alosaurus-api-php/public/health`.
3. **WebSocket Server**:
   ```powershell
   cd d:\pboproject2026\alosaurus\websocket-server
   node server.js
   ```
4. **Client-Tier Java Swing**:
   ```powershell
   cd d:\pboproject2026\alosaurus\client-swing
   $sources = Get-ChildItem -Recurse src -Filter *.java | Select-Object -ExpandProperty FullName
   javac -encoding UTF-8 -cp "lib\*" -d bin $sources
   java -cp "bin;lib\*" AlosaurusApp
   ```
