package api;

import java.lang.reflect.Type;
import java.net.http.HttpRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.reflect.TypeToken;

import model.PageResult;
import model.Seller;

public class SellerApiClient extends ApiClient {

    public PageResult<Seller> findPaginated(String search, String status, int page, int limit) throws Exception {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", String.valueOf(page));
        params.put("limit", String.valueOf(limit));
        if (search != null && !search.isBlank()) {
            params.put("search", search.trim());
        }
        if (status != null && !status.isBlank() && !"ALL".equals(status)) {
            params.put("status_verifikasi", status);
        }

        Type type = new TypeToken<ApiResponse<PageResult<Seller>>>() {}.getType();
        return sendAndParse(requestBuilder("/seller" + buildQueryString(params)).GET().build(), type);
    }

    public List<Seller> findAllLookup() throws Exception {
        Type type = new TypeToken<ApiResponse<List<Seller>>>() {}.getType();
        return sendAndParse(requestBuilder("/seller?all=true").GET().build(), type);
    }

    public Seller create(Seller seller) throws Exception {
        String json = gson.toJson(toPayload(seller));
        HttpRequest req = requestBuilder("/seller")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<Seller>>() {}.getType());
    }

    public Seller update(Seller seller) throws Exception {
        String json = gson.toJson(toPayload(seller));
        HttpRequest req = requestBuilder("/seller/" + seller.getIdSeller())
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<Seller>>() {}.getType());
    }

    public void delete(int id) throws Exception {
        HttpRequest req = requestBuilder("/seller/" + id).DELETE().build();
        sendAndParse(req, new TypeToken<ApiResponse<Object>>() {}.getType());
    }

    private Map<String, Object> toPayload(Seller s) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nama_seller", s.getNamaSeller());
        body.put("kontak", s.getKontak());
        body.put("status_verifikasi", s.getStatusVerifikasi());
        body.put("rating", s.getRating());
        return body;
    }
}
