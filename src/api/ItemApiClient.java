package api;

import java.lang.reflect.Type;
import java.net.http.HttpRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.reflect.TypeToken;

import model.Item;
import model.ItemFilter;
import model.PageResult;

public class ItemApiClient extends ApiClient {

    public PageResult<Item> findPaginated(ItemFilter filter) throws Exception {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("page", String.valueOf(filter.getPage()));
        params.put("limit", String.valueOf(filter.getLimit()));
        if (!filter.getSearch().isBlank()) {
            params.put("search", filter.getSearch());
        }
        if (filter.getIdKategori() != null) {
            params.put("id_kategori", String.valueOf(filter.getIdKategori()));
        }
        if (filter.getIdPlatform() != null) {
            params.put("id_platform", String.valueOf(filter.getIdPlatform()));
        }
        if (filter.getIdRarity() != null) {
            params.put("id_rarity", String.valueOf(filter.getIdRarity()));
        }
        if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
            params.put("status", filter.getStatus());
        }

        Type type = new TypeToken<ApiResponse<PageResult<Item>>>() {}.getType();
        return sendAndParse(requestBuilder("/item" + buildQueryString(params)).GET().build(), type);
    }

    public List<Item> findAllLookup() throws Exception {
        Type type = new TypeToken<ApiResponse<List<Item>>>() {}.getType();
        return sendAndParse(requestBuilder("/item?all=true").GET().build(), type);
    }

    public Item create(Item item) throws Exception {
        String json = gson.toJson(toPayload(item));
        HttpRequest req = requestBuilder("/item")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<Item>>() {}.getType());
    }

    public Item update(Item item) throws Exception {
        String json = gson.toJson(toPayload(item));
        HttpRequest req = requestBuilder("/item/" + item.getIdItem())
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return sendAndParse(req, new TypeToken<ApiResponse<Item>>() {}.getType());
    }

    public void delete(long id) throws Exception {
        HttpRequest req = requestBuilder("/item/" + id).DELETE().build();
        sendAndParse(req, new TypeToken<ApiResponse<Object>>() {}.getType());
    }

    private Map<String, Object> toPayload(Item item) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("kode_item", item.getKodeItem());
        body.put("id_seller", item.getIdSeller());
        body.put("id_kategori", item.getIdKategori());
        body.put("id_platform", item.getIdPlatform());
        body.put("id_rarity", item.getIdRarity());
        body.put("nama_item", item.getNamaItem());
        body.put("harga_dasar", item.getHargaDasar());
        body.put("stok", item.getStok());
        body.put("status", item.getStatus());
        return body;
    }
}
