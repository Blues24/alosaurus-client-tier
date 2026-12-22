package service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Service domain murni untuk kalkulasi biaya aplikasi, objek pajak, nominal pajak,
 * total bayar bidder, dan dana bersih seller.
 * Bebas ketergantungan Swing/HTTP agar mudah di-unit-test secara terisolasi.
 */
public final class FeeCalculationService {
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    public static final String DASAR_BIAYA_APLIKASI = "biaya_aplikasi";
    public static final String DASAR_HARGA_TERBENTUK = "harga_terbentuk";

    /** Hasil kalkulasi biaya & pajak menggunakan aritmetika long murni. */
    public static final class FeeBreakdown {
        public final long hargaTerbentuk;
        public final long biayaAplikasi;
        public final String dasarPengenaan;
        public final long objekPajak;
        public final long nominalPajak;
        public final long biayaLayananTetap;
        public final long totalBayarBidder;
        public final long danaBersihSeller;

        public FeeBreakdown(long hargaTerbentuk, long biayaAplikasi, String dasarPengenaan,
                            long objekPajak, long nominalPajak, long biayaLayananTetap,
                            long totalBayarBidder, long danaBersihSeller) {
            this.hargaTerbentuk = hargaTerbentuk;
            this.biayaAplikasi = biayaAplikasi;
            this.dasarPengenaan = dasarPengenaan;
            this.objekPajak = objekPajak;
            this.nominalPajak = nominalPajak;
            this.biayaLayananTetap = biayaLayananTetap;
            this.totalBayarBidder = totalBayarBidder;
            this.danaBersihSeller = danaBersihSeller;
        }
    }

    private FeeCalculationService() {}

    /**
     * Mereplikasi logika ComputeFees backend Go secara presisi menggunakan BigDecimal sementara
     * dan hasil akhir long eksak (mencegah kehilangan presisi > 2^53 maupun overflow wrap-around):
     * - biaya_aplikasi = round(harga_terbentuk * platformFeePct)
     * - objek_pajak = dasar_pengenaan.equalsIgnoreCase("biaya_aplikasi") ? biaya_aplikasi : harga_terbentuk
     * - nominal_pajak = round(objek_pajak * (persentase_tarif / 100))
     * - total_bayar_bidder = harga_terbentuk + nominal_pajak + biaya_layanan_tetap
     * - dana_bersih_seller = harga_terbentuk - biaya_aplikasi
     */
    public static FeeBreakdown computeFees(long hargaTerbentuk, double platformFeePct,
                                           String dasarPengenaan, double persentaseTarif,
                                           long biayaLayananTetap) {
        if (hargaTerbentuk < 0) {
            throw new IllegalArgumentException("Harga terbentuk tidak boleh negatif.");
        }
        if (biayaLayananTetap < 0) {
            throw new IllegalArgumentException("Biaya layanan tetap tidak boleh negatif.");
        }
        if (Double.isNaN(platformFeePct) || Double.isInfinite(platformFeePct)
                || platformFeePct < 0.0 || platformFeePct > 1.0) {
            throw new IllegalArgumentException("Platform fee harus berada di antara 0% dan 100%.");
        }
        if (Double.isNaN(persentaseTarif) || Double.isInfinite(persentaseTarif)
                || persentaseTarif < 0.0 || persentaseTarif > 100.0) {
            throw new IllegalArgumentException("Tarif pajak harus berada di antara 0% dan 100%.");
        }

        String dasar = (dasarPengenaan != null && !dasarPengenaan.isBlank())
                ? dasarPengenaan.trim().toLowerCase()
                : DASAR_HARGA_TERBENTUK;

        BigDecimal hargaBd = BigDecimal.valueOf(hargaTerbentuk);
        long biayaAplikasi = hargaBd
                .multiply(BigDecimal.valueOf(platformFeePct))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();

        long objekPajak = DASAR_BIAYA_APLIKASI.equals(dasar) ? biayaAplikasi : hargaTerbentuk;
        long nominalPajak = BigDecimal.valueOf(objekPajak)
                .multiply(BigDecimal.valueOf(persentaseTarif))
                .divide(ONE_HUNDRED, 0, RoundingMode.HALF_UP)
                .longValueExact();

        long totalBayarBidder = Math.addExact(Math.addExact(hargaTerbentuk, nominalPajak), biayaLayananTetap);
        long danaBersihSeller = Math.subtractExact(hargaTerbentuk, biayaAplikasi);

        return new FeeBreakdown(hargaTerbentuk, biayaAplikasi, dasar, objekPajak, nominalPajak,
                biayaLayananTetap, totalBayarBidder, danaBersihSeller);
    }
}
