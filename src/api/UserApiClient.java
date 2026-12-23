package api;

import java.lang.reflect.Type;
import java.net.http.HttpRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.reflect.TypeToken;

import model.BidEntry;
import model.Bidder;
import model.EscrowMutation;
import model.PageResult;
import model.UserLotItem;
import model.UserTransaction;

public class UserApiClient extends ApiClient {

    public static class BidActionResult {
        public Bidder bidder;
        public long id_kurasi_lot;
        public String nama_item;
        public long harga_saat_ini;
        public String pemenang_sementara;
        public List<BidEntry> bids;
    }

    public static class FlashSaleResult {
        public String kode_transaksi;
        public String nama_item;
        public int stok_tersisa;
        public long total_bayar;
        public Bidder bidder;
    }

    public List<Bidder> getBidders() throws Exception {
        Type type = new TypeToken<ApiResponse<List<Bidder>>>() {}.getType();
        List<Bidder> bidders = sendAndParse(requestBuilder("/user/bidders").GET().build(), type);
        return bidders != null ? bidders : List.of();
    }

    public Bidder getProfile(int idBidder) throws Exception {
        Type type = new TypeToken<ApiResponse<Bidder>>() {}.getType();
        return sendAndParse(requestBuilder("/user/profile/" + idBidder).GET().build(), type);
    }

    public PageResult<UserLotItem> findCatalog(String search, String jalur, int page, int limit) throws Exception {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", String.valueOf(page));
        params.put("limit", String.valueOf(limit));
        if (search != null && !search.isBlank()) {
            params.put("search", search.trim());
        }
        if (jalur != null && !jalur.isBlank() && !"ALL".equals(jalur)) {
            params.put("jalur", jalur);
        }

        Type type = new TypeToken<ApiResponse<PageResult<UserLotItem>>>() {}.getType();
        return sendAndParse(requestBuilder("/user/catalog" + buildQueryString(params)).GET().build(), type);
    }

    public List<BidEntry> getBidHistory(long lotId) throws Exception {
        Type type = new TypeToken<ApiResponse<List<BidEntry>>>() {}.getType();
        return sendAndParse(requestBuilder("/user/bids/" + lotId).GET().build(), type);
    }

    public List<EscrowMutation> getMutasi(int bidderId) throws Exception {
        Type type = new TypeToken<ApiResponse<List<EscrowMutation>>>() {}.getType();
        return sendAndParse(requestBuilder("/user/mutasi/" + bidderId).GET().build(), type);
    }

    public List<UserTransaction> getTransaksi(int bidderId) throws Exception {
        Type type = new TypeToken<ApiResponse<List<UserTransaction>>>() {}.getType();
        return sendAndParse(requestBuilder("/user/transaksi/" + bidderId).GET().build(), type);
    }

    public Bidder topUp(int idBidder, long nominal, String metode) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id_bidder", idBidder);
        body.put("nominal", nominal);
        body.put("metode", metode);
        HttpRequest req = requestBuilder("/user/topup")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<Bidder>>() {}.getType());
    }

    public BidActionResult placeBid(long lotId, int idBidder, long nominalBid) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id_kurasi_lot", lotId);
        body.put("id_bidder", idBidder);
        body.put("nominal_bid", nominalBid);
        HttpRequest req = requestBuilder("/user/bid")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<BidActionResult>>() {}.getType());
    }

    public FlashSaleResult buyFlashSale(long lotId, int idBidder, int qty) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id_kurasi_lot", lotId);
        body.put("id_bidder", idBidder);
        body.put("qty", qty);
        HttpRequest req = requestBuilder("/user/flashsale")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<FlashSaleResult>>() {}.getType());
    }
}
