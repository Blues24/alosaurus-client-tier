package view.dialog;

import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;

import net.miginfocom.swing.MigLayout;

public class ReferensiDialog extends JDialog {
    private final String type;
    private final Integer editId;
    private final JTextField namaField = new JTextField(24);
    private final JButton saveButton = new JButton("Simpan");
    private final JButton cancelButton = new JButton("Batal");

    public ReferensiDialog(JFrame owner, String type, String title, Integer editId, String currentNama) {
        super(owner, title, true);
        this.type = type;
        this.editId = editId;
        if (currentNama != null) {
            namaField.setText(currentNama);
        }
        setupUI();
    }

    private void setupUI() {
        setLayout(new MigLayout("fill, insets 20", "[right]15[grow, fill]"));

        String labelText = switch (type) {
            case "kategori" -> "Nama Kategori *";
            case "platform" -> "Nama Platform *";
            case "rarity" -> "Nama Rarity *";
            case "jalur" -> "Nama Jalur Penjualan *";
            default -> "Nama *";
        };
        add(new JLabel(labelText));
        add(namaField, "wrap");

        saveButton.setBackground(UIManager.getColor("Button.default.background"));
        saveButton.setForeground(UIManager.getColor("Button.default.foreground"));
        saveButton.setFont(saveButton.getFont().deriveFont(Font.BOLD));

        JPanel btnPanel = new JPanel(new MigLayout("right", "[]10[]"));
        cancelButton.addActionListener(e -> dispose());
        btnPanel.add(cancelButton);
        btnPanel.add(saveButton);
        add(btnPanel, "span, right, gaptop 10");

        pack();
        setMinimumSize(new Dimension(420, 170));
        setLocationRelativeTo(getOwner());
    }

    public JButton getSaveButton() { return saveButton; }
    public Integer getEditId() { return editId; }

    public Map<String, Object> buildValidatedPayload() {
        String nama = namaField.getText().trim();
        if (nama.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama tidak boleh kosong.",
                    "Validasi", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        Map<String, Object> map = new LinkedHashMap<>();
        String field = switch (type) {
            case "kategori" -> "nama_kategori";
            case "platform" -> "nama_platform";
            case "rarity" -> "nama_rarity";
            case "jalur" -> "nama_jalur";
            default -> "nama";
        };
        map.put(field, nama);
        return map;
    }
}
