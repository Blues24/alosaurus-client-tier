package api;

import java.lang.reflect.Type;
import java.net.http.HttpRequest;
import java.util.List;
import java.util.Map;

import com.google.gson.reflect.TypeToken;

import model.GamePlatform;
import model.JalurPenjualan;
import model.KategoriItem;
import model.RarityItem;

public class ReferensiApiClient extends ApiClient {

    public List<KategoriItem> getAllKategori() throws Exception {
        Type type = new TypeToken<ApiResponse<List<KategoriItem>>>() {}.getType();
        return sendAndParse(requestBuilder("/kategori").GET().build(), type);
    }

    public List<GamePlatform> getAllPlatform() throws Exception {
        Type type = new TypeToken<ApiResponse<List<GamePlatform>>>() {}.getType();
        return sendAndParse(requestBuilder("/platform").GET().build(), type);
    }

    public List<RarityItem> getAllRarity() throws Exception {
        Type type = new TypeToken<ApiResponse<List<RarityItem>>>() {}.getType();
        return sendAndParse(requestBuilder("/rarity").GET().build(), type);
    }

    public List<JalurPenjualan> getAllJalur() throws Exception {
        Type type = new TypeToken<ApiResponse<List<JalurPenjualan>>>() {}.getType();
        return sendAndParse(requestBuilder("/jalur").GET().build(), type);
    }

    public void createReferensi(String endpointType, Map<String, Object> payload) throws Exception {
        String json = gson.toJson(payload);
        HttpRequest req = requestBuilder("/" + endpointType)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        sendAndParse(req, new TypeToken<ApiResponse<Object>>() {}.getType());
    }

    public void updateReferensi(String endpointType, int id, Map<String, Object> payload) throws Exception {
        String json = gson.toJson(payload);
        HttpRequest req = requestBuilder("/" + endpointType + "/" + id)
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        sendAndParse(req, new TypeToken<ApiResponse<Object>>() {}.getType());
    }

    public void deleteReferensi(String endpointType, int id) throws Exception {
        HttpRequest req = requestBuilder("/" + endpointType + "/" + id).DELETE().build();
        sendAndParse(req, new TypeToken<ApiResponse<Object>>() {}.getType());
    }
}
