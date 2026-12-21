package view.tablemodel;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.table.AbstractTableModel;

import model.KurasiLot;

public class KurasiLotTableModel extends AbstractTableModel {
    private List<KurasiLot> rows = new ArrayList<>();
    private final String[] columns = {
        "ID Lot", "Kode Item", "Nama Item", "Seller", "Harga Dasar", "Jalur Penjualan", "Status Kurasi", "Status Lot", "Catatan Kurator"
    };
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public void setRows(List<KurasiLot> rows) {
        this.rows = rows != null ? rows : new ArrayList<>();
        fireTableDataChanged();
    }

    public KurasiLot getRowAt(int row) {
        return rows.get(row);
    }

    @Override
    public int getRowCount() { return rows.size(); }

    @Override
    public int getColumnCount() { return columns.length; }

    @Override
    public String getColumnName(int column) { return columns[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        KurasiLot kl = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> kl.getIdKurasiLot();
            case 1 -> kl.getKodeItem();
            case 2 -> kl.getNamaItem();
            case 3 -> kl.getNamaSeller();
            case 4 -> rupiahFormat.format(kl.getHargaDasar());
            case 5 -> kl.getNamaJalur();
            case 6 -> kl.getStatusKurasi();
            case 7 -> kl.getStatusLot();
            case 8 -> kl.getCatatanKurator() != null ? kl.getCatatanKurator() : "-";
            default -> null;
        };
    }
}
