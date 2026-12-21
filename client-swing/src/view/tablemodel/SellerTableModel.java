package view.tablemodel;

import java.util.ArrayList;
import java.util.List;

import javax.swing.table.AbstractTableModel;

import model.Seller;

public class SellerTableModel extends AbstractTableModel {
    private List<Seller> sellers = new ArrayList<>();
    private final String[] columns = {
        "ID Seller", "Nama Seller", "Kontak", "Status Verifikasi", "Rating"
    };

    public void setSellers(List<Seller> sellers) {
        this.sellers = sellers != null ? sellers : new ArrayList<>();
        fireTableDataChanged();
    }

    public Seller getSellerAt(int row) {
        return sellers.get(row);
    }

    @Override
    public int getRowCount() { return sellers.size(); }

    @Override
    public int getColumnCount() { return columns.length; }

    @Override
    public String getColumnName(int column) { return columns[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Seller s = sellers.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> s.getIdSeller();
            case 1 -> s.getNamaSeller();
            case 2 -> s.getKontak();
            case 3 -> s.getStatusVerifikasi();
            case 4 -> String.format("%.1f", s.getRating());
            default -> null;
        };
    }
}
