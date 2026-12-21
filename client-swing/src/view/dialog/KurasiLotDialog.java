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
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.UIManager;

import model.Item;
import model.JalurPenjualan;
import model.KurasiLot;
import model.Seller;
import net.miginfocom.swing.MigLayout;

public class KurasiLotDialog extends JDialog {
    private final KurasiLot kurasiLot;
    private final JComboBox<Seller> sellerCombo = new JComboBox<>();
    private final JComboBox<Item> itemCombo = new JComboBox<>();
    private final JComboBox<JalurPenjualan> jalurCombo = new JComboBox<>();
    private final JComboBox<String> statusKurasiCombo = new JComboBox<>(
            new String[] { "Menunggu", "Disetujui", "Ditolak" });
    private final JComboBox<String> statusLotCombo = new JComboBox<>(
            new String[] { "Pending", "Siap Tayang", "Terjadwal", "Berlangsung", "Selesai", "Batal" });
    private final JTextArea catatanArea = new JTextArea(3, 24);

    private final JButton saveButton = new JButton("Simpan Kurasi & Lot");
    private final JButton cancelButton = new JButton("Batal");

    public KurasiLotDialog(JFrame owner, KurasiLot toEdit,
                           List<Seller> sellers, List<Item> items, List<JalurPenjualan> jalurList) {
        super(owner, toEdit == null ? "Tambah Kurasi & Lot Baru" : "Proses Kurasi Lot #" + toEdit.getIdKurasiLot(), true);
        this.kurasiLot = toEdit != null ? toEdit : new KurasiLot();

        sellers.forEach(sellerCombo::addItem);
        items.forEach(itemCombo::addItem);
        jalurList.forEach(jalurCombo::addItem);

        if (toEdit == null) {
            itemCombo.addActionListener(e -> {
                Item selected = (Item) itemCombo.getSelectedItem();
                if (selected != null) {
                    selectSellerById(selected.getIdSeller());
                }
            });
        }

        setupUI();
        if (toEdit != null) {
            populate(toEdit);
        } else if (itemCombo.getItemCount() > 0) {
            Item first = itemCombo.getItemAt(0);
            if (first != null) selectSellerById(first.getIdSeller());
        }
    }

    private void setupUI() {
        setLayout(new MigLayout("fill, insets 20", "[right]15[grow, fill]"));

        add(new JLabel("Item *"));
        add(itemCombo, "wrap");

        add(new JLabel("Seller *"));
        add(sellerCombo, "wrap");

        add(new JLabel("Jalur Penjualan *"));
        add(jalurCombo, "wrap");

        add(new JLabel("Status Kurasi *"));
        add(statusKurasiCombo, "wrap");

        add(new JLabel("Status Lot *"));
        add(statusLotCombo, "wrap");

        catatanArea.setLineWrap(true);
        catatanArea.setWrapStyleWord(true);
        add(new JLabel("Catatan Kurator"), "top");
        add(new JScrollPane(catatanArea), "h 75!, wrap");

        saveButton.setBackground(UIManager.getColor("Button.default.background"));
        saveButton.setForeground(UIManager.getColor("Button.default.foreground"));
        saveButton.setFont(saveButton.getFont().deriveFont(Font.BOLD));

        JPanel btnPanel = new JPanel(new MigLayout("right", "[]10[]"));
        cancelButton.addActionListener(e -> dispose());
        btnPanel.add(cancelButton);
        btnPanel.add(saveButton);
        add(btnPanel, "span, right, gaptop 10");

        pack();
        setMinimumSize(new Dimension(540, 380));
        setLocationRelativeTo(getOwner());
    }

    private void populate(KurasiLot kl) {
        selectSellerById(kl.getIdSeller());
        for (int i = 0; i < itemCombo.getItemCount(); i++) {
            if (itemCombo.getItemAt(i).getIdItem() == kl.getIdItem()) {
                itemCombo.setSelectedIndex(i);
                break;
            }
        }
        if (itemCombo.getSelectedItem() == null || ((Item) itemCombo.getSelectedItem()).getIdItem() != kl.getIdItem()) {
            Item placeholder = new Item();
            placeholder.setIdItem(kl.getIdItem());
            placeholder.setKodeItem(kl.getKodeItem());
            placeholder.setNamaItem(kl.getNamaItem());
            placeholder.setIdSeller(kl.getIdSeller());
            itemCombo.addItem(placeholder);
            itemCombo.setSelectedItem(placeholder);
        }
        for (int i = 0; i < jalurCombo.getItemCount(); i++) {
            if (jalurCombo.getItemAt(i).getIdJalurPenjualan() == kl.getIdJalurPenjualan()) {
                jalurCombo.setSelectedIndex(i);
                break;
            }
        }
        statusKurasiCombo.setSelectedItem(kl.getStatusKurasi());
        statusLotCombo.setSelectedItem(kl.getStatusLot());
        catatanArea.setText(kl.getCatatanKurator() != null ? kl.getCatatanKurator() : "");
    }

    private void selectSellerById(int idSeller) {
        for (int i = 0; i < sellerCombo.getItemCount(); i++) {
            if (sellerCombo.getItemAt(i).getIdSeller() == idSeller) {
                sellerCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    public JButton getSaveButton() { return saveButton; }

    public KurasiLot buildValidated() {
        Seller seller = (Seller) sellerCombo.getSelectedItem();
        Item item = (Item) itemCombo.getSelectedItem();
        JalurPenjualan jalur = (JalurPenjualan) jalurCombo.getSelectedItem();

        if (seller == null || item == null || jalur == null) {
            JOptionPane.showMessageDialog(this, "Seller, Item, dan Jalur Penjualan wajib dipilih.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        String kurasi = (String) statusKurasiCombo.getSelectedItem();
        String lot = (String) statusLotCombo.getSelectedItem();
        if (!"Disetujui".equals(kurasi)
                && ("Siap Tayang".equals(lot) || "Terjadwal".equals(lot) || "Berlangsung".equals(lot))) {
            JOptionPane.showMessageDialog(this,
                    "Status Lot 'Siap Tayang / Terjadwal / Berlangsung' hanya boleh jika Status Kurasi = 'Disetujui'.",
                    "Aturan Kurasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        kurasiLot.setIdSeller(seller.getIdSeller());
        kurasiLot.setIdItem(item.getIdItem());
        kurasiLot.setIdJalurPenjualan(jalur.getIdJalurPenjualan());
        kurasiLot.setStatusKurasi(kurasi);
        kurasiLot.setStatusLot("Ditolak".equals(kurasi) ? "Batal" : lot);
        kurasiLot.setCatatanKurator(catatanArea.getText().trim());
        return kurasiLot;
    }
}
