package view.user;

import java.awt.Color;
import java.awt.Font;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;

import model.UserTransaction;
import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;
import view.ui.RoundedPanel;

public class UserTransaksiPanel extends JPanel {
    private final TrxTableModel tableModel = new TrxTableModel();
    private final JTable table = new JTable(tableModel);
    private final JButton refreshButton = new JButton("Refresh");
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public UserTransaksiPanel() {
        setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 16 20 14 20", "[grow, 0::]", "[]12[grow]"));

        JPanel header = new JPanel(new MigLayout("fillx, insets 0", "[grow][]"));
        header.setOpaque(false);
        JLabel title = new JLabel("Riwayat Transaksi & Serah Terima Aset");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(ModernColors.TEXT_DARK);
        header.add(title, "left");
        header.add(refreshButton, "right");
        add(header, "growx, wrap");

        RoundedPanel card = new RoundedPanel(new MigLayout("fill, insets 14", "[grow]", "[grow]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 14);
        table.setRowHeight(38);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ModernColors.BORDER_LIGHT);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        table.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        table.getTableHeader().setBackground(new Color(248, 250, 252));

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(ModernColors.BORDER_LIGHT));
        sp.getViewport().setBackground(Color.WHITE);
        card.add(sp, "grow");
        add(card, "grow");
    }

    public void setTransactions(List<UserTransaction> list) {
        tableModel.setRows(list);
    }

    public JButton getRefreshButton() { return refreshButton; }

    private class TrxTableModel extends AbstractTableModel {
        private List<UserTransaction> rows = new ArrayList<>();
        private final String[] cols = {
            "KODE TRX", "WAKTU", "METODE", "HARGA", "BIAYA+PAJAK", "TOTAL BAYAR", "STATUS SERAH TERIMA"
        };

        public void setRows(List<UserTransaction> rows) {
            this.rows = rows != null ? rows : new ArrayList<>();
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override
        public Object getValueAt(int r, int c) {
            UserTransaction t = rows.get(r);
            return switch (c) {
                case 0 -> t.getKodeTransaksi();
                case 1 -> t.getWaktuTransaksi();
                case 2 -> t.getNamaMetode() != null ? t.getNamaMetode() : "Dompet ALOSAURUS";
                case 3 -> rupiahFormat.format(t.getHargaTerbentuk());
                case 4 -> rupiahFormat.format(t.getBiayaAplikasi() + t.getNominalPajak());
                case 5 -> rupiahFormat.format(t.getTotalBayarBidder());
                case 6 -> t.getStatusSerahTerima();
                default -> null;
            };
        }
    }
}
