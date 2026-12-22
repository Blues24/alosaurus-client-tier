package api;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import api.Modul34ApiClient.PagedList;
import model.JenisPajak;
import model.MetodePembayaran;
import model.TransaksiEscrow;

/**
 * Kontrak sempit (ISP) untuk operasi Modul 4: settlement, escrow (500k rows), pajak, dan metode pembayaran.
 */
public interface Modul34TransaksiApi {
    CompletableFuture<TransaksiEscrow> settleAuctionAsync(long sesiId, Long idMetodePembayaran,
                                                          Long idJenisPajak, String catatan);
    CompletableFuture<TransaksiEscrow> getEscrowByIdAsync(long escrowId);
    CompletableFuture<PagedList<TransaksiEscrow>> listEscrowAsync(int page, int limit,
                                                                  String search, String status);

    CompletableFuture<List<JenisPajak>> listJenisPajakAsync();
    CompletableFuture<JenisPajak> createJenisPajakAsync(JenisPajak pajak);
    CompletableFuture<JenisPajak> updateJenisPajakAsync(JenisPajak pajak);
    CompletableFuture<Void> deleteJenisPajakAsync(long id);

    CompletableFuture<List<MetodePembayaran>> listMetodePembayaranAsync();
    CompletableFuture<MetodePembayaran> createMetodePembayaranAsync(MetodePembayaran metode);
    CompletableFuture<MetodePembayaran> updateMetodePembayaranAsync(MetodePembayaran metode);
    CompletableFuture<Void> deleteMetodePembayaranAsync(long id);
}
