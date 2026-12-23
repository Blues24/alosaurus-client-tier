package view.dialog;

import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.UIManager;

import model.GamePlatform;
import model.Item;
import model.KategoriItem;
import model.RarityItem;
import model.Seller;
import net.miginfocom.swing.MigLayout;

public class ItemDialog extends JDialog {
    private final JTextField kodeField = new JTextField(24);
    private final JTextField namaField = new JTextField(24);
    private final JComboBox<Seller> sellerCombo = new JComboBox<>();
    private final JComboBox<KategoriItem> kategoriCombo = new JComboBox<>();
    private final JComboBox<GamePlatform> platformCombo = new JComboBox<>();
    private final JComboBox<RarityItem> rarityCombo = new JComboBox<>();
    private final JTextField hargaDasarField = new JTextField(16);
    private final JSpinner stokSpinner = new JSpinner(new SpinnerNumberModel(1, 0, 99999, 1));
    private final JComboBox<String> statusCombo = new JComboBox<>(
            new String[] { "Tersedia", "Habis", "Nonaktif" });

    private final JButton saveButton = new JButton("Simpan Item");
    private final JButton cancelButton = new JButton("Batal");

    private final Item item;

    public ItemDialog(
            JFrame owner,
            Item itemToEdit,
            List<Seller> sellers,
            List<KategoriItem> kategoriList,
            List<GamePlatform> platformList,
            List<RarityItem> rarityList) {
        super(owner, itemToEdit == null ? "Tambah Item Baru" : "Edit Item", true);
        this.item = itemToEdit != null ? itemToEdit : new Item();

        sellers.forEach(sellerCombo::addItem);
        kategoriList.forEach(kategoriCombo::addItem);
        platformList.forEach(platformCombo::addItem);
        rarityList.forEach(rarityCombo::addItem);

        setupUI();
        if (itemToEdit != null) {
            populateFields(itemToEdit);
        }
    }

    private void setupUI() {
        setLayout(new MigLayout("fill, insets 20", "[right]15[grow, fill]"));

        add(new JLabel("Kode Item *"));
        add(kodeField, "wrap");

        add(new JLabel("Nama Item *"));
        add(namaField, "wrap");

        add(new JLabel("Seller *"));
        add(sellerCombo, "wrap");

        add(new JLabel("Kategori *"));
        add(kategoriCombo, "wrap");

        add(new JLabel("Game Platform *"));
        add(platformCombo, "wrap");

        add(new JLabel("Rarity *"));
        add(rarityCombo, "wrap");

        add(new JLabel("Harga Dasar (Rp) *"));
        add(hargaDasarField, "wrap");

        add(new JLabel("Stok *"));
        add(stokSpinner, "wrap");

        add(new JLabel("Status"));
        add(statusCombo, "wrap");

        saveButton.setBackground(UIManager.getColor("Button.default.background"));
        saveButton.setForeground(UIManager.getColor("Button.default.foreground"));
        saveButton.setFont(saveButton.getFont().deriveFont(Font.BOLD));

        JPanel btnPanel = new JPanel(new MigLayout("right", "[]10[]"));
        cancelButton.addActionListener(e -> dispose());
        btnPanel.add(cancelButton);
        btnPanel.add(saveButton);
        add(btnPanel, "span, right, gaptop 10");

        pack();
        setMinimumSize(new Dimension(520, 420));
        setLocationRelativeTo(getOwner());
    }

    private void populateFields(Item it) {
        kodeField.setText(it.getKodeItem());
        namaField.setText(it.getNamaItem());
        hargaDasarField.setText(String.valueOf((long) it.getHargaDasar()));
        stokSpinner.setValue(Math.max(0, it.getStok()));
        statusCombo.setSelectedItem(it.getStatus());

        selectById(sellerCombo, it.getIdSeller(), Seller::getIdSeller);
        selectById(kategoriCombo, it.getIdKategori(), KategoriItem::getIdKategori);
        selectById(platformCombo, it.getIdPlatform(), GamePlatform::getIdPlatform);
        selectById(rarityCombo, it.getIdRarity(), RarityItem::getIdRarity);
    }

    private <T> void selectById(JComboBox<T> combo, int targetId, java.util.function.ToIntFunction<T> idExtractor) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            T candidate = combo.getItemAt(i);
            if (candidate != null && idExtractor.applyAsInt(candidate) == targetId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    public JButton getSaveButton() { return saveButton; }

    public Item buildValidatedItem() {
        String kode = kodeField.getText().trim();
        String nama = namaField.getText().trim();
        String hargaStr = hargaDasarField.getText().trim();

        if (kode.isEmpty() || nama.isEmpty() || hargaStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Kode Item, Nama Item, dan Harga Dasar wajib diisi.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        Seller seller = (Seller) sellerCombo.getSelectedItem();
        KategoriItem kategori = (KategoriItem) kategoriCombo.getSelectedItem();
        GamePlatform platform = (GamePlatform) platformCombo.getSelectedItem();
        RarityItem rarity = (RarityItem) rarityCombo.getSelectedItem();

        if (seller == null || kategori == null || platform == null || rarity == null) {
            JOptionPane.showMessageDialog(this, "Pastikan Seller dan seluruh Master Referensi tersedia.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        try {
            double harga = Double.parseDouble(hargaStr.replace(',', '.'));
            if (!Double.isFinite(harga) || harga < 0) {
                JOptionPane.showMessageDialog(this, "Harga Dasar harus berupa angka non-negatif yang valid.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return null;
            }
            item.setKodeItem(kode);
            item.setNamaItem(nama);
            item.setIdSeller(seller.getIdSeller());
            item.setIdKategori(kategori.getIdKategori());
            item.setIdPlatform(platform.getIdPlatform());
            item.setIdRarity(rarity.getIdRarity());
            item.setHargaDasar(harga);
            item.setStok((Integer) stokSpinner.getValue());
            item.setStatus((String) statusCombo.getSelectedItem());
            return item;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Harga Dasar harus berupa angka yang valid.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }
}
