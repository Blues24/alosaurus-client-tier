package view.dialog;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;

public class TopUpDialog extends JDialog {
    private final JTextField nominalField = new JTextField("1000000", 18);
    private final JComboBox<String> metodeCombo = new JComboBox<>(
            new String[] { "BCA Virtual Account", "QRIS Instant", "Mandiri Virtual Account", "GoPay / DANA" });
    private final JButton confirmButton = new JButton("Konfirmasi Top-Up");
    private final JButton cancelButton = new JButton("Batal");

    private Long confirmedNominal;
    private String confirmedMetode;

    public TopUpDialog(JFrame owner) {
        super(owner, "Top-Up Saldo Dompet ALOSAURUS", true);
        setupUI();
    }

    private void setupUI() {
        setLayout(new MigLayout("fill, insets 20", "[right]12[grow, fill]"));

        add(new JLabel("Nominal Top-Up (Rp) *"));
        add(nominalField, "wrap");

        JPanel presets = new JPanel(new MigLayout("insets 0", "[]6[]6[]6[]"));
        presets.setOpaque(false);
        addPresetBtn(presets, "+500rb", 500_000L);
        addPresetBtn(presets, "+1jt", 1_000_000L);
        addPresetBtn(presets, "+5jt", 5_000_000L);
        addPresetBtn(presets, "+10jt", 10_000_000L);
        add(new JLabel("Pilih Cepat:"));
        add(presets, "wrap");

        add(new JLabel("Metode Pembayaran"));
        add(metodeCombo, "wrap");

        confirmButton.setBackground(ModernColors.PRIMARY);
        confirmButton.setForeground(Color.WHITE);
        confirmButton.setFont(confirmButton.getFont().deriveFont(Font.BOLD));
        confirmButton.addActionListener(e -> onConfirm());
        cancelButton.addActionListener(e -> dispose());

        JPanel btnPanel = new JPanel(new MigLayout("right", "[]10[]"));
        btnPanel.add(cancelButton);
        btnPanel.add(confirmButton);
        add(btnPanel, "span, right, gaptop 10");

        pack();
        setMinimumSize(new Dimension(460, 230));
        setLocationRelativeTo(getOwner());
    }

    private void addPresetBtn(JPanel panel, String label, long amount) {
        JButton b = new JButton(label);
        b.addActionListener(e -> nominalField.setText(String.valueOf(amount)));
        panel.add(b);
    }

    private void onConfirm() {
        try {
            long val = Long.parseLong(nominalField.getText().trim());
            if (val < 10_000) {
                JOptionPane.showMessageDialog(this, "Minimal top-up adalah Rp 10.000.", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmedNominal = val;
            confirmedMetode = (String) metodeCombo.getSelectedItem();
            dispose();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Nominal harus berupa angka.", "Validasi", JOptionPane.WARNING_MESSAGE);
        }
    }

    public Long getConfirmedNominal() { return confirmedNominal; }
    public String getConfirmedMetode() { return confirmedMetode; }
}
