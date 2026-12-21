package controller;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URI;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import api.ItemApiClient;
import api.KurasiApiClient;
import api.RealtimeEventListener;
import api.ReferensiApiClient;
import api.SellerApiClient;
import api.WebSocketClientHandler;
import view.MainFrame;

public class MainController {
    private static final String WS_URI = "ws://localhost:3000";

    private final MainFrame mainFrame;
    private final ReferensiController referensiController;
    private final SellerController sellerController;
    private final ItemController itemController;
    private final KurasiLotController kurasiLotController;

    private final List<RealtimeEventListener> realtimeListeners = new ArrayList<>();
    private final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");
    private WebSocketClientHandler wsClient;

    public MainController(MainFrame mainFrame) {
        this(mainFrame, null);
    }

    public MainController(MainFrame mainFrame, Runnable onLogoutRole) {
        this.mainFrame = mainFrame;

        ReferensiApiClient refClient = new ReferensiApiClient();
        SellerApiClient sellerClient = new SellerApiClient();
        ItemApiClient itemClient = new ItemApiClient();
        KurasiApiClient kurasiClient = new KurasiApiClient();

        this.referensiController = new ReferensiController(mainFrame, refClient, sellerClient, itemClient);
        this.sellerController = new SellerController(mainFrame, sellerClient);
        this.itemController = new ItemController(mainFrame, itemClient);
        this.kurasiLotController = new KurasiLotController(mainFrame, kurasiClient);

        if (onLogoutRole != null) {
            mainFrame.getLogoutRoleButton().addActionListener(e -> {
                if (wsClient != null) wsClient.shutdown();
                onLogoutRole.run();
            });
        }

        wireModules();
        registerRealtimeListeners();
        setupWebSocket();
        initialLoad();
    }

    private void wireModules() {
        referensiController.setOnBundleLoaded(bundle -> {
            itemController.updateMasterData(
                    bundle.kategoriList,
                    bundle.platformList,
                    bundle.rarityList,
                    bundle.sellerLookup);
            kurasiLotController.updateLookupData(
                    bundle.jalurList,
                    bundle.sellerLookup,
                    bundle.itemLookup);
        });

        sellerController.setOnSellersChanged(() -> referensiController.loadAll());
        itemController.setOnItemMutated(() -> {
            referensiController.loadAll();
            kurasiLotController.loadQueue();
        });

        mainFrame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (wsClient != null) {
                    wsClient.shutdown();
                }
            }
        });
    }

    private void registerRealtimeListeners() {
        realtimeListeners.add(referensiController);
        realtimeListeners.add(sellerController);
        realtimeListeners.add(itemController);
        realtimeListeners.add(kurasiLotController);
    }

    private void setupWebSocket() {
        try {
            wsClient = new WebSocketClientHandler(
                    new URI(WS_URI),
                    this::handleIncomingWebSocketMessage,
                    connected -> SwingUtilities.invokeLater(() -> mainFrame.setWebSocketConnected(connected))
            );
            wsClient.connect();
        } catch (Exception e) {
            mainFrame.setWebSocketConnected(false);
        }
    }

    private void handleIncomingWebSocketMessage(String rawMessage) {
        String eventName = "unknown";
        try {
            JsonObject obj = JsonParser.parseString(rawMessage).getAsJsonObject();
            if (obj.has("event") && !obj.get("event").isJsonNull()) {
                eventName = obj.get("event").getAsString();
            }
        } catch (Exception ignored) {
        }

        final String finalEvent = eventName;
        SwingUtilities.invokeLater(() -> {
            mainFrame.setLastRealtimeEvent("Sync [" + LocalTime.now().format(timeFmt) + "]: " + finalEvent);
            for (RealtimeEventListener listener : realtimeListeners) {
                listener.onRealtimeEvent(finalEvent, rawMessage);
            }
        });
    }

    private void initialLoad() {
        referensiController.loadAll();
        sellerController.loadSellers();
        itemController.loadItems();
        kurasiLotController.loadQueue();
    }
}
