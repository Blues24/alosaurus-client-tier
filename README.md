# ALOSAURUS — Client-Tier (Java Swing Desktop)
**Auction Live Online System for Accounts, Unique Rare-items, and User Synchronization**

Repository ini khusus berisi **Client-Tier (Java Swing MVC + SwingWorker + WebSocket Client)**.

### Repository Terpisah (Arsitektur 3-Tier + WebSocket)
1. **Client-Tier (Java Swing)** — https://github.com/Blues24/alosaurus-client-tier
2. **Application-Tier (Go REST API)** — https://github.com/Blues24/alosaurus-application-tier
3. **Realtime WebSocket Server (Node.js + WS)** — https://github.com/Blues24/alosaurus-wss
4. **Data-Tier (MySQL + 500k Generator)** — https://github.com/Blues24/alosaurus-db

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
1. Nyalakan **MySQL** lalu jalankan Application-Tier (`https://github.com/Blues24/alosaurus-application-tier`):
   ```powershell
   cd alosaurus-application-tier
   go run ./cmd/api
   ```
   *(Endpoint aktif pada `http://127.0.0.1:8081`)*
2. Jalankan WebSocket Server (`https://github.com/Blues24/alosaurus-wss`):
   ```powershell
   cd alosaurus-wss
   node server.js
   ```
   *(Endpoint aktif pada `ws://127.0.0.1:8080/ws`)*
3. Compile & jalankan Client-Tier di folder ini (`https://github.com/Blues24/alosaurus-client-tier`):
   Tidak memerlukan argumen CLI. URL default sudah mengarah ke `http://127.0.0.1:8081` dan `ws://127.0.0.1:8080/ws`.
   - **Linux/macOS (build fat JAR lalu jalankan):**
     ```bash
     ./run.sh
     java -jar dist/alosaurus-client.jar
     ```
   - **Windows (PowerShell):**
     ```powershell
     cd alosaurus-client-tier
     $sources = Get-ChildItem -Recurse src -Filter *.java | Select-Object -ExpandProperty FullName
     javac -encoding UTF-8 -cp "lib/*" -d bin $sources
     java -cp "bin;lib/*" AlosaurusApp
     ```
   - *(Opsional)* Override URL lewat `-Dalosaurus.api.baseUrl=...` / `ALOSAURUS_API_BASE_URL` dan `-Dalosaurus.ws.url=...` / `ALOSAURUS_WS_URL`.
