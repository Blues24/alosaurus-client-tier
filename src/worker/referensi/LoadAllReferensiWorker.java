package worker.referensi;

import java.awt.Component;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JProgressBar;

import api.ItemApiClient;
import api.ReferensiApiClient;
import api.SellerApiClient;
import model.GamePlatform;
import model.Item;
import model.JalurPenjualan;
import model.KategoriItem;
import model.RarityItem;
import model.Seller;
import worker.AbstractProgressWorker;

public class LoadAllReferensiWorker extends AbstractProgressWorker<LoadAllReferensiWorker.ReferensiBundle> {

    public static class ReferensiBundle {
        public List<KategoriItem> kategoriList;
        public List<GamePlatform> platformList;
        public List<RarityItem> rarityList;
        public List<JalurPenjualan> jalurList;
        public List<Seller> sellerLookup;
        public List<Item> itemLookup;
    }

    private final ReferensiApiClient refClient;
    private final SellerApiClient sellerClient;
    private final ItemApiClient itemClient;

    public LoadAllReferensiWorker(Component parent, JProgressBar progressBar,
                                  ReferensiApiClient refClient, SellerApiClient sellerClient,
                                  ItemApiClient itemClient, Consumer<ReferensiBundle> onSuccess) {
        this(parent, progressBar, refClient, sellerClient, itemClient, onSuccess, null);
    }

    public LoadAllReferensiWorker(Component parent, JProgressBar progressBar,
                                  ReferensiApiClient refClient, SellerApiClient sellerClient,
                                  ItemApiClient itemClient, Consumer<ReferensiBundle> onSuccess,
                                  Consumer<Throwable> onError) {
        super(parent, progressBar, "Memuat master referensi...", "Referensi dimuat", onSuccess, onError);
        this.refClient = refClient;
        this.sellerClient = sellerClient;
        this.itemClient = itemClient;
    }

    @Override
    protected ReferensiBundle doInBackground() throws Exception {
        ReferensiBundle bundle = new ReferensiBundle();
        bundle.kategoriList = refClient.getAllKategori();
        bundle.platformList = refClient.getAllPlatform();
        bundle.rarityList = refClient.getAllRarity();
        bundle.jalurList = refClient.getAllJalur();
        bundle.sellerLookup = sellerClient.findAllLookup();
        bundle.itemLookup = itemClient.findAllLookup();
        return bundle;
    }
}
