package view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import model.Bidder;
import model.JenisPajak;
import model.MetodePembayaran;
import model.SesiLelang;
import net.miginfocom.swing.MigLayout;
import util.GsonFactory;
import util.RupiahFormatter;
import view.BidderPanel.BidderFormResult;
import view.BidderPanel.LoginCredentials;
import view.ui.ModernColors;

/**
 * Kumpulan dialog modal CRUD & autentikasi khusus Modul 3 & 4.
 * Dipisahkan dari panel utama agar setiap view tetap fokus pada tampilan & layout (SRP).
 */
final class Modul34Dialogs {
    private Modul34Dialogs() {}

    static LoginCredentials showLoginDialog(Component parent) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Login Sesi ALOSAURUS (Go Auth API)", true);
        dialog.getContentPane().setBackground(ModernColors.CANVAS_BG);
        dialog.setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]", "[]8[]8[]14[]"));

        JTextField idField = new JTextField(20);
        JTextField emailField = new JTextField(20);
        JPasswordField passField = new JPasswordField(20);
        idField.putClientProperty("JTextField.placeholderText", "contoh: 500005");
        emailField.putClientProperty("JTextField.placeholderText", "user@example.com");
        idField.getAccessibleContext().setAccessibleName("Bidder ID");
        emailField.getAccessibleContext().setAccessibleName("Email");
        passField.getAccessibleContext().setAccessibleName("Password");

        JLabel info = new JLabel("Ketiga field (bidderId, email, password) wajib diisi sesuai kontrak POST /api/v1/auth/login.");
        info.setFont(info.getFont().deriveFont(Font.PLAIN, 11.5f));
        info.setForeground(ModernColors.TEXT_MUTED);
        dialog.add(info, "span 2, wrap, gapbottom 6");

        addLabeledField(dialog, "Bidder ID *", idField);
        addLabeledField(dialog, "Email *", emailField);
        addLabeledField(dialog, "Password *", passField);

        final LoginCredentials[] result = { null };
        JButton cancelBtn = new JButton("Batal");
        JButton submitBtn = new JButton("Login");
        Modul34UiStyle.styleOutlineButton(cancelBtn);
        Modul34UiStyle.stylePrimaryButton(submitBtn);

        cancelBtn.addActionListener(e -> {
            passField.setText("");
            dialog.dispose();
        });
        submitBtn.addActionListener(e -> {
            String rawId = idField.getText().trim();
            String email = emailField.getText().trim();
            char[] passChars = passField.getPassword();
            String password = new String(passChars);
            Arrays.fill(passChars, '\0');
            if (rawId.isEmpty() || email.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(dialog,
                        "Bidder ID, email, dan password wajib diisi lengkap.",
                        "Validasi Login", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                long bidderId = Long.parseLong(rawId);
                if (bidderId <= 0 || bidderId > Integer.MAX_VALUE) {
                    throw new NumberFormatException();
                }
                result[0] = new LoginCredentials(bidderId, email, password);
                passField.setText("");
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog,
                        "Bidder ID harus berupa bilangan bulat antara 1 dan " + Integer.MAX_VALUE + ".",
                        "Validasi Login", JOptionPane.WARNING_MESSAGE);
            }
        });

        addDialogButtons(dialog, cancelBtn, submitBtn);
        Modul34UiStyle.wireDialogKeys(dialog, submitBtn);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(460, 230));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return result[0];
    }

    static BidderFormResult showBidderFormDialog(Component parent, Bidder existing) {
        boolean isEdit = existing != null;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner,
                isEdit ? "Edit Data Bidder #" + existing.getIdBidder() : "Tambah Bidder Baru", true);
        dialog.getContentPane().setBackground(ModernColors.CANVAS_BG);
        dialog.setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]"));

        JTextField namaField = new JTextField(isEdit ? existing.getNamaBidder() : "", 22);
        JTextField emailField = new JTextField(isEdit ? existing.getEmail() : "", 22);
        JPasswordField passField = new JPasswordField(22);
        JTextField saldoAvailField = new JTextField(isEdit ? String.valueOf(existing.getSaldoTersedia()) : "0", 16);
        JTextField saldoHoldField = new JTextField(isEdit ? String.valueOf(existing.getSaldoTertahan()) : "0", 16);
        JComboBox<String> statusCombo = new JComboBox<>(new String[] { "Aktif", "Nonaktif", "Dibekukan" });
        JComboBox<String> roleCombo = new JComboBox<>(new String[] { "bidder", "operator", "admin" });
        if (isEdit) {
            selectComboIgnoreCase(statusCombo, existing.getStatusAkun());
            selectComboIgnoreCase(roleCombo, existing.getRole());
        }

        addLabeledField(dialog, "Nama Bidder *", namaField);
        addLabeledField(dialog, "Email *", emailField);
        if (!isEdit) {
            addLabeledField(dialog, "Password *", passField);
        }
        addLabeledField(dialog, "Saldo Tersedia (Rp)", saldoAvailField);
        addLabeledField(dialog, "Saldo Tertahan (Rp)", saldoHoldField);
        addLabeledField(dialog, "Status Akun", statusCombo);
        addLabeledField(dialog, "Role", roleCombo);

        final BidderFormResult[] out = { null };
        JButton cancelBtn = new JButton("Batal");
        JButton saveBtn = new JButton(isEdit ? "Simpan Perubahan" : "Simpan Bidder");
        Modul34UiStyle.styleOutlineButton(cancelBtn);
        Modul34UiStyle.stylePrimaryButton(saveBtn);

        cancelBtn.addActionListener(e -> {
            passField.setText("");
            dialog.dispose();
        });
        saveBtn.addActionListener(e -> {
            String nama = namaField.getText().trim();
            String email = emailField.getText().trim();
            char[] passChars = passField.getPassword();
            String pass = new String(passChars);
            Arrays.fill(passChars, '\0');
            if (nama.isEmpty() || email.isEmpty() || (!isEdit && pass.isEmpty())) {
                JOptionPane.showMessageDialog(dialog,
                        "Nama, email" + (isEdit ? "" : ", dan password") + " wajib diisi.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                long avail = RupiahFormatter.parseStrict(saldoAvailField.getText());
                long hold = RupiahFormatter.parseStrict(saldoHoldField.getText());
                if (avail < 0 || hold < 0) {
                    JOptionPane.showMessageDialog(dialog,
                            "Saldo tidak boleh bernilai negatif.",
                            "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                Bidder target = new Bidder(
                        isEdit ? existing.getIdBidder() : 0,
                        nama, email, avail, hold,
                        (String) statusCombo.getSelectedItem(),
                        (String) roleCombo.getSelectedItem());
                out[0] = new BidderFormResult(target, pass);
                passField.setText("");
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog,
                        "Saldo harus berupa angka bulat IDR yang valid (tanpa desimal).",
                        "Validasi Nominal", JOptionPane.WARNING_MESSAGE);
            }
        });

        addDialogButtons(dialog, cancelBtn, saveBtn);
        Modul34UiStyle.wireDialogKeys(dialog, saveBtn);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(480, 340));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return out[0];
    }

    static SesiLelang showSesiFormDialog(Component parent, SesiLelang existing) {
        boolean isEdit = existing != null;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner,
                isEdit ? "Edit Sesi Lelang #" + existing.getId() : "Buat Sesi Lelang Baru", true);
        dialog.getContentPane().setBackground(ModernColors.CANVAS_BG);
        dialog.setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]"));

        JTextField lotIdField = new JTextField(isEdit ? String.valueOf(existing.getIdKurasiLot()) : "", 16);
        JTextField hargaAwalField = new JTextField(isEdit ? String.valueOf(existing.getHargaAwal()) : "100000", 16);
        JTextField kelipatanField = new JTextField(isEdit ? String.valueOf(existing.getKelipatanBid()) : "10000", 16);
        JTextField mulaiField = new JTextField(
                isEdit ? GsonFactory.formatInputWib(existing.getWaktuMulai())
                        : GsonFactory.formatInputWib(Instant.now().plus(Duration.ofMinutes(5))), 20);
        JTextField selesaiField = new JTextField(
                isEdit ? GsonFactory.formatInputWib(existing.getWaktuSelesai())
                        : GsonFactory.formatInputWib(Instant.now().plus(Duration.ofHours(2))), 20);
        JComboBox<String> statusCombo = new JComboBox<>(
                new String[] { "Terjadwal", "Berlangsung", "Selesai", "Dibatalkan" });
        if (isEdit) {
            selectComboIgnoreCase(statusCombo, existing.getStatusSesi());
        }

        addLabeledField(dialog, "ID Kurasi Lot *", lotIdField);
        addLabeledField(dialog, "Harga Awal (Rp) *", hargaAwalField);
        addLabeledField(dialog, "Kelipatan Bid (Rp) *", kelipatanField);
        addLabeledField(dialog, "Waktu Mulai (WIB) *", mulaiField);
        addLabeledField(dialog, "Waktu Selesai (WIB) *", selesaiField);
        addLabeledField(dialog, "Status Sesi", statusCombo);

        JLabel fmtHint = new JLabel("Format waktu: YYYY-MM-DD HH:MM:SS (Asia/Jakarta +07:00) atau RFC 3339.");
        fmtHint.setFont(fmtHint.getFont().deriveFont(Font.PLAIN, 11f));
        fmtHint.setForeground(ModernColors.TEXT_MUTED);
        dialog.add(fmtHint, "span 2, wrap, gaptop 2");

        final SesiLelang[] out = { null };
        JButton cancelBtn = new JButton("Batal");
        JButton saveBtn = new JButton(isEdit ? "Simpan Perubahan" : "Buat Sesi");
        Modul34UiStyle.styleOutlineButton(cancelBtn);
        Modul34UiStyle.stylePrimaryButton(saveBtn);

        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            try {
                long lotId = Long.parseLong(lotIdField.getText().trim());
                long hargaAwal = RupiahFormatter.parseStrict(hargaAwalField.getText());
                long kelipatan = RupiahFormatter.parseStrict(kelipatanField.getText());
                Instant mulai = GsonFactory.parseTimestamp(mulaiField.getText());
                Instant selesai = GsonFactory.parseTimestamp(selesaiField.getText());

                if (lotId <= 0 || hargaAwal <= 0 || kelipatan <= 0) {
                    JOptionPane.showMessageDialog(dialog,
                            "ID Lot, Harga Awal, dan Kelipatan Bid harus lebih besar dari 0.",
                            "Validasi Sesi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (mulai == null || selesai == null || !selesai.isAfter(mulai)) {
                    JOptionPane.showMessageDialog(dialog,
                            "Format waktu tidak valid atau Waktu Selesai harus setelah Waktu Mulai.",
                            "Validasi Waktu", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                // Salinan baru agar baris di tabel tidak termutasi sebelum PUT sukses.
                SesiLelang copy = new SesiLelang();
                if (isEdit) {
                    copy.setId(existing.getId());
                    copy.setHargaSaatIni(existing.getHargaSaatIni());
                    copy.setIdPemenangSementara(existing.getIdPemenangSementara());
                    copy.setExtendedUntilIfNonNull(existing.getExtendedUntil());
                    copy.setNamaItem(existing.getNamaItem());
                    copy.setKodeLot(existing.getKodeLot());
                }
                copy.setIdKurasiLot(lotId);
                copy.setHargaAwal(hargaAwal);
                if (!isEdit || copy.getHargaSaatIni() < hargaAwal) {
                    copy.setHargaSaatIni(hargaAwal);
                }
                copy.setKelipatanBid(kelipatan);
                copy.setWaktuMulai(mulai);
                copy.setWaktuSelesai(selesai);
                copy.setStatusSesi((String) statusCombo.getSelectedItem());
                out[0] = copy;
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog,
                        "Pastikan ID Lot, Harga Awal, dan Kelipatan Bid berupa bilangan bulat valid.",
                        "Validasi Nominal", JOptionPane.WARNING_MESSAGE);
            }
        });

        addDialogButtons(dialog, cancelBtn, saveBtn);
        Modul34UiStyle.wireDialogKeys(dialog, saveBtn);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(500, 320));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return out[0];
    }

    static JenisPajak showPajakFormDialog(Component parent, JenisPajak existing) {
        boolean isEdit = existing != null;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Jenis Pajak" : "Tambah Jenis Pajak", true);
        dialog.getContentPane().setBackground(ModernColors.CANVAS_BG);
        dialog.setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]"));

        JTextField kodeField = new JTextField(isEdit ? existing.getKodePajak() : "", 16);
        JTextField namaField = new JTextField(isEdit ? existing.getNamaPajak() : "", 22);
        JTextField tarifField = new JTextField(isEdit ? String.valueOf(existing.getPersentaseTarif()) : "11.0", 10);
        JComboBox<String> dasarCombo = new JComboBox<>(new String[] { "harga_terbentuk", "biaya_aplikasi" });
        JComboBox<String> statusCombo = new JComboBox<>(new String[] { "Aktif", "Nonaktif" });
        if (isEdit) {
            selectComboIgnoreCase(dasarCombo, existing.getDasarPengenaan());
            selectComboIgnoreCase(statusCombo, existing.getStatus());
        }

        addLabeledField(dialog, "Kode Pajak *", kodeField);
        addLabeledField(dialog, "Nama Pajak *", namaField);
        addLabeledField(dialog, "Tarif (%) *", tarifField);
        addLabeledField(dialog, "Dasar Pengenaan", dasarCombo);
        addLabeledField(dialog, "Status", statusCombo);

        final JenisPajak[] out = { null };
        JButton cancelBtn = new JButton("Batal");
        JButton saveBtn = new JButton("Simpan");
        Modul34UiStyle.styleOutlineButton(cancelBtn);
        Modul34UiStyle.stylePrimaryButton(saveBtn);
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            String kode = kodeField.getText().trim();
            String nama = namaField.getText().trim();
            if (kode.isEmpty() || nama.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Kode dan nama pajak wajib diisi.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                double tarif = Double.parseDouble(tarifField.getText().trim().replace(",", "."));
                if (Double.isNaN(tarif) || Double.isInfinite(tarif) || tarif < 0 || tarif > 100) {
                    JOptionPane.showMessageDialog(dialog, "Tarif pajak harus di antara 0% dan 100%.",
                            "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                out[0] = new JenisPajak(
                        isEdit ? existing.getId() : 0,
                        kode, nama, tarif,
                        (String) dasarCombo.getSelectedItem(),
                        (String) statusCombo.getSelectedItem());
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Tarif harus berupa angka desimal valid (contoh: 11.0).",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
            }
        });

        addDialogButtons(dialog, cancelBtn, saveBtn);
        Modul34UiStyle.wireDialogKeys(dialog, saveBtn);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(440, 260));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return out[0];
    }

    static MetodePembayaran showMetodeFormDialog(Component parent, MetodePembayaran existing) {
        boolean isEdit = existing != null;
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Metode Pembayaran" : "Tambah Metode Pembayaran", true);
        dialog.getContentPane().setBackground(ModernColors.CANVAS_BG);
        dialog.setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]"));

        JTextField namaField = new JTextField(isEdit ? existing.getNamaMetode() : "", 22);
        JComboBox<String> kategoriCombo = new JComboBox<>(
                new String[] { "Virtual Account", "E-Wallet", "QRIS", "Transfer Bank", "Escrow Balance" });
        JTextField biayaField = new JTextField(isEdit ? String.valueOf(existing.getBiayaLayananTetap()) : "2500", 14);
        JComboBox<String> statusCombo = new JComboBox<>(new String[] { "Aktif", "Nonaktif" });
        if (isEdit) {
            selectComboIgnoreCase(kategoriCombo, existing.getKategoriMetode());
            selectComboIgnoreCase(statusCombo, existing.getStatus());
        }

        addLabeledField(dialog, "Nama Metode *", namaField);
        addLabeledField(dialog, "Kategori", kategoriCombo);
        addLabeledField(dialog, "Biaya Layanan Tetap (Rp) *", biayaField);
        addLabeledField(dialog, "Status", statusCombo);

        final MetodePembayaran[] out = { null };
        JButton cancelBtn = new JButton("Batal");
        JButton saveBtn = new JButton("Simpan");
        Modul34UiStyle.styleOutlineButton(cancelBtn);
        Modul34UiStyle.stylePrimaryButton(saveBtn);
        cancelBtn.addActionListener(e -> dialog.dispose());
        saveBtn.addActionListener(e -> {
            String nama = namaField.getText().trim();
            if (nama.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Nama metode wajib diisi.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                long biaya = RupiahFormatter.parseStrict(biayaField.getText());
                if (biaya < 0) {
                    JOptionPane.showMessageDialog(dialog, "Biaya layanan tidak boleh negatif.",
                            "Validasi", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                out[0] = new MetodePembayaran(
                        isEdit ? existing.getId() : 0,
                        nama,
                        (String) kategoriCombo.getSelectedItem(),
                        biaya,
                        (String) statusCombo.getSelectedItem());
                dialog.dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Biaya layanan harus berupa bilangan bulat IDR valid.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
            }
        });

        addDialogButtons(dialog, cancelBtn, saveBtn);
        Modul34UiStyle.wireDialogKeys(dialog, saveBtn);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(450, 240));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return out[0];
    }

    private static void selectComboIgnoreCase(JComboBox<String> combo, String value) {
        if (value == null || value.isBlank()) return;
        String target = value.trim();
        for (int i = 0; i < combo.getItemCount(); i++) {
            String candidate = combo.getItemAt(i);
            if (candidate != null && candidate.equalsIgnoreCase(target)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private static void addLabeledField(JDialog dialog, String text, Component field) {
        JLabel label = new JLabel(text);
        label.setLabelFor(field);
        dialog.add(label);
        dialog.add(field, "wrap");
    }

    private static void addDialogButtons(JDialog dialog, JButton cancelBtn, JButton confirmBtn) {
        JPanel btnRow = new JPanel(new MigLayout("insets 0", "[]8[]"));
        btnRow.setOpaque(false);
        btnRow.add(cancelBtn, "h 34!");
        btnRow.add(confirmBtn, "h 34!");
        dialog.add(btnRow, "span 2, right, gaptop 10");
    }
}
