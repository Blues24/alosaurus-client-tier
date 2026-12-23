package service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import model.Bidder;

/**
 * Pengelola state sesi autentikasi aktif (token JWT/HMAC & profil Bidder) untuk Modul 3 & 4.
 * Memisahkan manajemen state sesi dari transport HTTP sehingga controller dan API client
 * sama-sama dapat mengamati perubahan login/logout/401 secara thread-safe.
 */
public class AuthSessionService {
    private static final AuthSessionService SHARED = new AuthSessionService();

    private volatile String bearerToken;
    private volatile Bidder activeBidder;
    private final List<Consumer<Bidder>> listeners = new CopyOnWriteArrayList<>();

    /** Sesi bersama lintas role/frame selama aplikasi berjalan. */
    public static AuthSessionService getShared() {
        return SHARED;
    }

    public String getBearerToken() {
        return bearerToken;
    }

    public Bidder getActiveBidder() {
        return activeBidder;
    }

    public boolean isAuthenticated() {
        String token = bearerToken;
        return token != null && !token.isBlank();
    }

    public boolean isOperatorOrAdmin() {
        Bidder bidder = activeBidder;
        return bidder != null && bidder.isOperatorOrAdmin();
    }

    public void setSession(String token, Bidder bidder) {
        this.bearerToken = token;
        this.activeBidder = bidder;
        notifyListeners(bidder);
    }

    public void updateActiveBidder(Bidder bidder) {
        this.activeBidder = bidder;
        notifyListeners(bidder);
    }

    public void clearSession() {
        this.bearerToken = null;
        this.activeBidder = null;
        notifyListeners(null);
    }

    public void addSessionListener(Consumer<Bidder> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeSessionListener(Consumer<Bidder> listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    private void notifyListeners(Bidder bidder) {
        for (Consumer<Bidder> listener : listeners) {
            listener.accept(bidder);
        }
    }
}
