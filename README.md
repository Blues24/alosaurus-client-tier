# ALOSAURUS — Client-Tier (Java Swing Desktop)
**Auction Live Online System for Accounts, Unique Rare-items, and User Synchronization**

Repository ini khusus berisi **Client-Tier (Java Swing MVC + SwingWorker + WebSocket Client)**.

### Repository Terpisah (Arsitektur 3-Tier + WebSocket)
1. **Client-Tier (Java Swing)** — `d:\pboproject2026\alosaurus` (`https://github.com/Blues24/alosaurus-client-tier`)
2. **Application-Tier (Go REST API)** — `d:\pboproject2026\alosaurus-go` (`https://github.com/Blues24/alosaurus-application-tier`)
3. **Realtime WebSocket Server (Node.js + WS)** — `d:\pboproject2026\alosaurus-websocket-server`
4. **Data-Tier (MySQL + 500k Generator)** — `d:\pboproject2026\alosaurus-data-tier`

---

## Fitur yang Tersedia
- **Role Switcher (`AlosaurusApp`)**: Memilih sesi **Admin (Operator Modul 1 & 2)** atau **User / Bidder Portal** (dapat berpindah kapan saja melalui tombol **Logout / Ganti Role**).
- **Admin — Modul 1 & Modul 2**:
  - CRUD Master & Referensi (`kategori`, `platform`, `rarity`, `jalur_penjualan`)
  - CRUD Master Item + Pencarian & Filter 500k Data (`SwingWorker` asinkron + responsif kartu/tabel)
  - CRUD Data Seller + Kurasi & Status Lot (`Live Auction` / `Direct Flash Sale`)
- **User / Bidder Portal**:
  - Katalog & Cari Item, Live Auction Room (Realtime Bidding + Live Activity Ticker), Direct Flash Sale (`Beli Sekarang`), Top-Up Saldo, Mutasi Escrow, dan Riwayat Transaksi.

---

## Cara Menjalankan
1. Nyalakan **MySQL (Laragon)** lalu jalankan Application-Tier (`alosaurus-go`):
   ```powershell
   cd d:\pboproject2026\alosaurus-go
   go run ./cmd/api
   ```
   *(Endpoint aktif pada `http://localhost:8081`)*
2. Jalankan WebSocket Server di folder `alosaurus-websocket-server`:
   ```powershell
   cd d:\pboproject2026\alosaurus-websocket-server
   node server.js
   ```
3. Compile & jalankan Client-Tier di folder ini (`alosaurus`):
   ```powershell
   cd d:\pboproject2026\alosaurus
   $sources = Get-ChildItem -Recurse src -Filter *.java | Select-Object -ExpandProperty FullName
   javac -encoding UTF-8 -cp "lib\*" -d bin $sources
   java -cp "bin;lib\*" AlosaurusApp
   ```
