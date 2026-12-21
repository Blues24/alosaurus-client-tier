package api;

import java.lang.reflect.Type;
import java.net.http.HttpRequest;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.reflect.TypeToken;

import model.KurasiFilter;
import model.KurasiLot;
import model.PageResult;

public class KurasiApiClient extends ApiClient {

    public PageResult<KurasiLot> findPaginated(KurasiFilter filter) throws Exception {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", String.valueOf(filter.getPage()));
        params.put("limit", String.valueOf(filter.getLimit()));
        if (!filter.getSearch().isBlank()) {
            params.put("search", filter.getSearch());
        }
        if (filter.getIdJalurPenjualan() != null) {
            params.put("id_jalur_penjualan", String.valueOf(filter.getIdJalurPenjualan()));
        }
        if (filter.getStatusKurasi() != null && !filter.getStatusKurasi().isBlank()) {
            params.put("status_kurasi", filter.getStatusKurasi());
        }
        if (filter.getStatusLot() != null && !filter.getStatusLot().isBlank()) {
            params.put("status_lot", filter.getStatusLot());
        }

        Type type = new TypeToken<ApiResponse<PageResult<KurasiLot>>>() {}.getType();
        return sendAndParse(requestBuilder("/kurasi" + buildQueryString(params)).GET().build(), type);
    }

    public KurasiLot create(KurasiLot kl) throws Exception {
        String json = gson.toJson(toPayload(kl));
        HttpRequest req = requestBuilder("/kurasi")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<KurasiLot>>() {}.getType());
    }

    public KurasiLot update(KurasiLot kl) throws Exception {
        String json = gson.toJson(toPayload(kl));
        HttpRequest req = requestBuilder("/kurasi/" + kl.getIdKurasiLot())
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<KurasiLot>>() {}.getType());
    }

    public void delete(long id) throws Exception {
        HttpRequest req = requestBuilder("/kurasi/" + id).DELETE().build();
        sendAndParse(req, new TypeToken<ApiResponse<Object>>() {}.getType());
    }

    private Map<String, Object> toPayload(KurasiLot kl) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id_seller", kl.getIdSeller());
        body.put("id_item", kl.getIdItem());
        body.put("id_jalur_penjualan", kl.getIdJalurPenjualan());
        body.put("status_kurasi", kl.getStatusKurasi());
        body.put("status_lot", kl.getStatusLot());
        body.put("catatan_kurator", kl.getCatatanKurator());
        return body;
    }
}
