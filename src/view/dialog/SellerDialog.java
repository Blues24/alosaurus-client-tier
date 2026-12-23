package view.dialog;

import java.awt.Dimension;
import java.awt.Font;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;

import model.Seller;
import net.miginfocom.swing.MigLayout;

public class SellerDialog extends JDialog {
    private final JTextField namaField = new JTextField(24);
    private final JTextField kontakField = new JTextField(24);
    private final JComboBox<String> statusCombo = new JComboBox<>(
            new String[] { "Belum Verifikasi", "Terverifikasi", "Ditolak" });
    private final JTextField ratingField = new JTextField("5.0", 10);

    private final JButton saveButton = new JButton("Simpan Seller");
    private final JButton cancelButton = new JButton("Batal");

    private final Seller seller;

    public SellerDialog(JFrame owner, Seller sellerToEdit) {
        super(owner, sellerToEdit == null ? "Tambah Seller Baru" : "Edit Seller", true);
        this.seller = sellerToEdit != null ? sellerToEdit : new Seller();
        setupUI();
        if (sellerToEdit != null) {
            namaField.setText(sellerToEdit.getNamaSeller());
            kontakField.setText(sellerToEdit.getKontak());
            statusCombo.setSelectedItem(sellerToEdit.getStatusVerifikasi());
            ratingField.setText(String.format(Locale.ROOT, "%.1f", sellerToEdit.getRating()));
        }
    }

    private void setupUI() {
        setLayout(new MigLayout("fill, insets 20", "[right]15[grow, fill]"));
        add(new JLabel("Nama Seller *"));
        add(namaField, "wrap");
        add(new JLabel("Kontak (Email/WA) *"));
        add(kontakField, "wrap");
        add(new JLabel("Status Verifikasi"));
        add(statusCombo, "wrap");
        add(new JLabel("Rating (0.0 - 5.0)"));
        add(ratingField, "wrap");

        saveButton.setBackground(UIManager.getColor("Button.default.background"));
        saveButton.setForeground(UIManager.getColor("Button.default.foreground"));
        saveButton.setFont(saveButton.getFont().deriveFont(Font.BOLD));

        JPanel btnPanel = new JPanel(new MigLayout("right", "[]10[]"));
        cancelButton.addActionListener(e -> dispose());
        btnPanel.add(cancelButton);
        btnPanel.add(saveButton);
        add(btnPanel, "span, right, gaptop 10");

        pack();
        setMinimumSize(new Dimension(460, 280));
        setLocationRelativeTo(getOwner());
    }

    public JButton getSaveButton() { return saveButton; }

    public Seller buildValidatedSeller() {
        if (namaField.getText().trim().isEmpty() || kontakField.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama Seller dan Kontak wajib diisi.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        try {
            double rating = Double.parseDouble(ratingField.getText().trim().replace(',', '.'));
            if (!Double.isFinite(rating)) {
                throw new NumberFormatException("Non-finite rating");
            }
            seller.setNamaSeller(namaField.getText().trim());
            seller.setKontak(kontakField.getText().trim());
            seller.setStatusVerifikasi((String) statusCombo.getSelectedItem());
            seller.setRating(Math.max(0.0, Math.min(5.0, rating)));
            return seller;
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Rating harus berupa angka (contoh: 4.9).",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }
}
