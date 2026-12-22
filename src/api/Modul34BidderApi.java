package api;

import java.util.concurrent.CompletableFuture;

import api.Modul34ApiClient.PagedList;
import model.Bidder;

/**
 * Kontrak sempit (ISP) untuk operasi CRUD & paginasi tabel bidder (500k rows).
 */
public interface Modul34BidderApi {
    CompletableFuture<PagedList<Bidder>> listBiddersAsync(int page, int limit, String search,
                                                          String statusAkun, String role);
    CompletableFuture<Bidder> createBidderAsync(Bidder bidder, String password);
    CompletableFuture<Bidder> updateBidderAsync(Bidder bidder);
    CompletableFuture<Void> deleteBidderAsync(long idBidder);
}
