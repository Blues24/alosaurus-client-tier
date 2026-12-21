-- =============================================================================
-- ALOSAURUS - Data-Tier Schema (Anggota 1: Modul 1 & Modul 2)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS alosaurus_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE alosaurus_db;

-- -----------------------------------------------------------------------------
-- Tabel Master & Referensi (Pendukung Modul 1 & Modul 2)
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS kategori_item (
    id_kategori INT AUTO_INCREMENT PRIMARY KEY,
    nama_kategori VARCHAR(80) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS game_platform (
    id_platform INT AUTO_INCREMENT PRIMARY KEY,
    nama_platform VARCHAR(80) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rarity_item (
    id_rarity INT AUTO_INCREMENT PRIMARY KEY,
    nama_rarity VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS jalur_penjualan (
    id_jalur_penjualan INT AUTO_INCREMENT PRIMARY KEY,
    nama_jalur VARCHAR(60) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- Modul 2.1: Data Seller
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS seller (
    id_seller INT AUTO_INCREMENT PRIMARY KEY,
    nama_seller VARCHAR(100) NOT NULL,
    kontak VARCHAR(120) NOT NULL,
    status_verifikasi ENUM('Terverifikasi', 'Belum Verifikasi', 'Ditolak') NOT NULL DEFAULT 'Belum Verifikasi',
    rating DECIMAL(3,1) NOT NULL DEFAULT 5.0,
    INDEX idx_seller_nama (nama_seller),
    INDEX idx_seller_status (status_verifikasi)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- Modul 1 (1.1 & 1.2): Master Item (Skalabilitas 500k Data)
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS items (
    id_item BIGINT AUTO_INCREMENT PRIMARY KEY,
    kode_item VARCHAR(30) NOT NULL UNIQUE,
    id_seller INT NOT NULL,
    id_kategori INT NOT NULL,
    id_platform INT NOT NULL,
    id_rarity INT NOT NULL,
    nama_item VARCHAR(150) NOT NULL,
    harga_dasar DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    stok INT NOT NULL DEFAULT 1,
    status ENUM('Tersedia', 'Habis', 'Nonaktif') NOT NULL DEFAULT 'Tersedia',

    CONSTRAINT fk_items_seller FOREIGN KEY (id_seller) REFERENCES seller(id_seller) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_items_kategori FOREIGN KEY (id_kategori) REFERENCES kategori_item(id_kategori) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_items_platform FOREIGN KEY (id_platform) REFERENCES game_platform(id_platform) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_items_rarity FOREIGN KEY (id_rarity) REFERENCES rarity_item(id_rarity) ON UPDATE CASCADE ON DELETE RESTRICT,

    INDEX idx_items_nama (nama_item),
    INDEX idx_items_seller (id_seller),
    INDEX idx_items_kategori (id_kategori),
    INDEX idx_items_platform (id_platform),
    INDEX idx_items_rarity (id_rarity),
    INDEX idx_items_status (status),
    INDEX idx_items_filter_combo (id_kategori, id_rarity, id_platform, status, id_item)
) ENGINE=InnoDB;

-- -----------------------------------------------------------------------------
-- Modul 2.2: Kurasi & Status Lot (Live Auction / Direct Flash Sale)
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS kurasi_lot (
    id_kurasi_lot BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_seller INT NOT NULL,
    id_item BIGINT NOT NULL,
    id_jalur_penjualan INT NOT NULL,
    status_kurasi ENUM('Menunggu', 'Disetujui', 'Ditolak') NOT NULL DEFAULT 'Menunggu',
    status_lot ENUM('Pending', 'Siap Tayang', 'Terjadwal', 'Berlangsung', 'Selesai', 'Batal') NOT NULL DEFAULT 'Pending',
    catatan_kurator VARCHAR(255) NULL,

    CONSTRAINT fk_kurasi_seller FOREIGN KEY (id_seller) REFERENCES seller(id_seller) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_kurasi_item FOREIGN KEY (id_item) REFERENCES items(id_item) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_kurasi_jalur FOREIGN KEY (id_jalur_penjualan) REFERENCES jalur_penjualan(id_jalur_penjualan) ON UPDATE CASCADE ON DELETE RESTRICT,

    INDEX idx_kurasi_item (id_item),
    INDEX idx_kurasi_jalur (id_jalur_penjualan),
    INDEX idx_kurasi_status (status_kurasi, status_lot)
) ENGINE=InnoDB;
