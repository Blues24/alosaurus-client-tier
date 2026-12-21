"""
ALOSAURUS - Generator 500.000 Data Sintetis (Modul 1 & Modul 2)
Menghasilkan `alosaurus_data_500k.sql` berisi:
- 200 seller tambahan (id_seller 5..204)
- 500.000 items (id_item 9..500008)
- 500.000 kurasi_lot (id_kurasi_lot 9..500008)
"""

import os
import random

NUM_EXTRA_SELLERS = 200
NUM_ITEMS = 500_000
BATCH_SIZE = 5_000
OUTPUT_FILE = os.path.join(os.path.dirname(__file__), "alosaurus_data_500k.sql")

PREFIXES = [
    "Akun MLBB", "Akun Valorant", "Akun Genshin", "AWP", "Karambit",
    "Butterfly Knife", "Voucher VP", "Robux Bundle", "Diamond Pass",
    "Heirloom", "Arcana", "Dominus", "Skin Collector", "Relic"
]
TIERS = [
    "Mythical Immortal", "Radiant Peak", "AR60 C6", "Factory New",
    "Phase 2", "Limited Edition", "Full Skin", "Champions Bundle",
    "Collector Pack", "Prime Vault", "OG Email", "Tournament Drop"
]
STORE_WORDS_A = [
    "Arka", "Raka", "Nanda", "Bima", "Dino", "Apex", "Mythic",
    "Nova", "Obsidian", "Pixel", "Vanguard", "Chrono", "Aether", "Valiant"
]
STORE_WORDS_B = [
    "Gaming Store", "Digital Vault", "Rare Items", "Pro Accounts",
    "Market", "Armory", "Exchange", "Hub", "Corner", "Depot"
]
NOTES_APPROVED = [
    "Lolos verifikasi kurator",
    "Bind bersih & stok tervalidasi",
    "Float & screenshot sudah dicek",
    "Siap masuk jadwal tayang"
]


def main():
    rng = random.Random(2026)
    print(f"Generating {OUTPUT_FILE} ({NUM_EXTRA_SELLERS} sellers, {NUM_ITEMS:,} items + kurasi_lot)...")

    with open(OUTPUT_FILE, "w", encoding="utf-8") as f:
        f.write("USE alosaurus_db;\n")
        f.write("SET FOREIGN_KEY_CHECKS = 0;\n")
        f.write("SET UNIQUE_CHECKS = 0;\n")
        f.write("SET AUTOCOMMIT = 0;\n\n")

        f.write("INSERT IGNORE INTO seller (id_seller, nama_seller, kontak, status_verifikasi, rating) VALUES\n")
        s_rows = []
        for idx in range(5, 5 + NUM_EXTRA_SELLERS):
            nama = f"{rng.choice(STORE_WORDS_A)} {rng.choice(STORE_WORDS_B)} #{idx}"
            kontak = f"seller{idx}@alosaurus.id"
            status = "Terverifikasi" if idx % 6 != 0 else ("Belum Verifikasi" if idx % 12 != 0 else "Ditolak")
            rating = round(rng.uniform(4.0, 5.0), 1)
            s_rows.append(f"({idx}, '{nama}', '{kontak}', '{status}', {rating:.1f})")
        f.write(",\n".join(s_rows) + ";\nCOMMIT;\n\n")

        max_seller_id = 4 + NUM_EXTRA_SELLERS

        for start in range(9, 9 + NUM_ITEMS, BATCH_SIZE):
            end = min(start + BATCH_SIZE - 1, 9 + NUM_ITEMS - 1)
            item_rows = []
            kurasi_rows = []

            for item_id in range(start, end + 1):
                kode = f"ALO-ITM-{item_id:06d}"
                id_seller = rng.randint(1, max_seller_id)
                id_kategori = rng.randint(1, 3)
                id_platform = rng.randint(1, 5)
                id_rarity = rng.choices([1, 2, 3, 4, 5], weights=[25, 30, 22, 15, 8])[0]
                nama = f"{rng.choice(PREFIXES)} {rng.choice(TIERS)} #{item_id}"
                harga = id_rarity * rng.randint(100, 3500) * 1000
                stok = 0 if item_id % 25 == 0 else (1 if id_kategori == 1 else rng.randint(1, 50))
                status = "Habis" if stok == 0 else "Tersedia"

                item_rows.append(
                    f"({item_id}, '{kode}', {id_seller}, {id_kategori}, {id_platform}, {id_rarity}, "
                    f"'{nama}', {harga}.00, {stok}, '{status}')"
                )

                id_jalur = rng.choices([1, 2], weights=[60, 40])[0]
                if status == "Habis":
                    status_kurasi, status_lot, catatan = "Ditolak", "Batal", "Stok kosong, tidak dapat ditayangkan"
                else:
                    roll = item_id % 10
                    if roll < 7:
                        status_kurasi = "Disetujui"
                        status_lot = rng.choice(["Siap Tayang", "Terjadwal", "Berlangsung", "Selesai"])
                        catatan = rng.choice(NOTES_APPROVED)
                    elif roll < 9:
                        status_kurasi, status_lot, catatan = "Menunggu", "Pending", "Menunggu review kurator"
                    else:
                        status_kurasi, status_lot, catatan = "Ditolak", "Batal", "Data item belum lengkap"

                kurasi_rows.append(
                    f"({item_id}, {id_seller}, {item_id}, {id_jalur}, '{status_kurasi}', '{status_lot}', '{catatan}')"
                )

            f.write(
                "INSERT IGNORE INTO items "
                "(id_item, kode_item, id_seller, id_kategori, id_platform, id_rarity, nama_item, harga_dasar, stok, status) VALUES\n"
            )
            f.write(",\n".join(item_rows) + ";\nCOMMIT;\n")

            f.write(
                "INSERT IGNORE INTO kurasi_lot "
                "(id_kurasi_lot, id_seller, id_item, id_jalur_penjualan, status_kurasi, status_lot, catatan_kurator) VALUES\n"
            )
            f.write(",\n".join(kurasi_rows) + ";\nCOMMIT;\n\n")

        f.write("SET AUTOCOMMIT = 1;\n")
        f.write("SET UNIQUE_CHECKS = 1;\n")
        f.write("SET FOREIGN_KEY_CHECKS = 1;\n")

    print(f"Selesai! File siap diimport: {OUTPUT_FILE}")


if __name__ == "__main__":
    main()
