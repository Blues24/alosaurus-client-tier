package api;

import java.util.concurrent.CompletableFuture;

import api.Modul34ApiClient.LoginResult;
import model.Bidder;

/**
 * Kontrak sempit (ISP) untuk operasi autentikasi & profil aktif Modul 3–4.
 */
public interface Modul34AuthApi {
    CompletableFuture<Boolean> healthCheckAsync();
    CompletableFuture<LoginResult> loginAsync(long bidderId, String email, String password);
    CompletableFuture<Bidder> getBidderMeAsync();
    CompletableFuture<Bidder> getBidderMeWithTokenAsync(String explicitToken);
}
