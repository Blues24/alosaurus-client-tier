package api;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import api.Modul34ApiClient.BidPlacedResult;
import api.Modul34ApiClient.PagedList;
import model.RiwayatBid;
import model.SesiDetail;
import model.SesiLelang;

/**
 * Kontrak sempit (ISP) untuk operasi live & CRUD terpaginasi tabel sesi_lelang (50k rows).
 */
public interface Modul34SesiApi {
    CompletableFuture<List<SesiLelang>> getActiveAuctionsAsync();
    CompletableFuture<SesiDetail> getAuctionDetailAsync(long sesiId);
    CompletableFuture<BidPlacedResult> placeBidAsync(long sesiId, long amount);
    CompletableFuture<List<RiwayatBid>> getAuctionBidsAsync(long sesiId);
    CompletableFuture<PagedList<SesiLelang>> listSesiLelangAsync(int page, int limit, String search, String status);
    CompletableFuture<SesiLelang> createSesiLelangAsync(SesiLelang sesi);
    CompletableFuture<SesiLelang> updateSesiLelangAsync(SesiLelang sesi);
    CompletableFuture<Void> deleteSesiLelangAsync(long sesiId);
}
