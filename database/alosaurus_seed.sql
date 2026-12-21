-- =============================================================================
-- ALOSAURUS - Seed Data Modul 1 & Modul 2 (Sesuai Data Spreadsheet)
-- =============================================================================

USE alosaurus_db;

INSERT IGNORE INTO kategori_item (id_kategori, nama_kategori) VALUES
(1, 'Akun Game'),
(2, 'Utilitas'),
(3, 'Item Langka');

INSERT IGNORE INTO game_platform (id_platform, nama_platform) VALUES
(1, 'Mobile Legends'),
(2, 'Valorant'),
(3, 'Genshin Impact'),
(4, 'Steam (CS2 / Dota 2)'),
(5, 'Roblox');

INSERT IGNORE INTO rarity_item (id_rarity, nama_rarity) VALUES
(1, 'Common'),
(2, 'Rare'),
(3, 'Epic'),
(4, 'Legendary'),
(5, 'Mythic');

INSERT IGNORE INTO jalur_penjualan (id_jalur_penjualan, nama_jalur) VALUES
(1, 'Live Auction'),
(2, 'Direct Flash Sale');

INSERT IGNORE INTO seller (id_seller, nama_seller, kontak, status_verifikasi, rating) VALUES
(1, 'Arka Gaming Store', 'arka.store@mail.com', 'Terverifikasi', 4.9),
(2, 'Raka Digital Vault', 'raka.vault@mail.com', 'Terverifikasi', 4.7),
(3, 'Nanda Rare Items', 'nanda.items@mail.com', 'Belum Verifikasi', 4.2),
(4, 'Bima Pro Accounts', 'bima.acc@mail.com', 'Terverifikasi', 4.8);

INSERT IGNORE INTO items (id_item, kode_item, id_seller, id_kategori, id_platform, id_rarity, nama_item, harga_dasar, stok, status) VALUES
(1, 'ALO-ITM-001', 1, 1, 1, 5, 'Akun MLBB Mythical Immortal Full Skin Collector', 2500000.00, 1, 'Tersedia'),
(2, 'ALO-ITM-002', 1, 2, 2, 3, 'Valorant Points 5350 VP Voucher', 520000.00, 25, 'Tersedia'),
(3, 'ALO-ITM-003', 2, 3, 4, 5, 'AWP Dragon Lore Factory New', 18500000.00, 1, 'Tersedia'),
(4, 'ALO-ITM-004', 2, 1, 3, 4, 'Akun Genshin AR60 C6 Neuvillette + Furina', 3200000.00, 1, 'Tersedia'),
(5, 'ALO-ITM-005', 3, 2, 5, 2, 'Gift Card Robux 4500', 650000.00, 15, 'Tersedia'),
(6, 'ALO-ITM-006', 4, 3, 4, 4, 'Karambit Doppler Phase 2', 9400000.00, 2, 'Tersedia'),
(7, 'ALO-ITM-007', 4, 2, 1, 1, 'Weekly Diamond Pass Bundle x5', 135000.00, 50, 'Tersedia'),
(8, 'ALO-ITM-008', 1, 1, 2, 4, 'Akun Valorant Radiant Peak + Champions Bundle', 4100000.00, 0, 'Habis');

INSERT IGNORE INTO kurasi_lot (id_kurasi_lot, id_seller, id_item, id_jalur_penjualan, status_kurasi, status_lot, catatan_kurator) VALUES
(1, 1, 1, 1, 'Disetujui', 'Siap Tayang', 'Akun lolos verifikasi bind & riwayat aman'),
(2, 1, 2, 2, 'Disetujui', 'Siap Tayang', 'Stok voucher tervalidasi untuk Flash Sale'),
(3, 2, 3, 1, 'Disetujui', 'Terjadwal', 'Item high-value masuk slot utama Live Auction'),
(4, 2, 4, 1, 'Disetujui', 'Siap Tayang', 'Screenshot karakter & UID sudah diverifikasi'),
(5, 3, 5, 2, 'Menunggu', 'Pending', 'Menunggu verifikasi identitas seller terlebih dahulu'),
(6, 4, 6, 1, 'Disetujui', 'Siap Tayang', 'Float & pattern sudah dicek kurator'),
(7, 4, 7, 2, 'Disetujui', 'Siap Tayang', 'Siap masuk sesi Flash Sale harian'),
(8, 1, 8, 1, 'Ditolak', 'Batal', 'Stok kosong, tidak bisa masuk jadwal lot');
