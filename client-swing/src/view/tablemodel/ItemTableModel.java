package view.tablemodel;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.table.AbstractTableModel;

import model.Item;

public class ItemTableModel extends AbstractTableModel {
    private List<Item> items = new ArrayList<>();
    private final String[] columns = {
        "ID", "Kode Item", "Seller", "Kategori", "Platform", "Rarity", "Nama Item", "Harga Dasar", "Stok", "Status"
    };
    private final NumberFormat rupiahFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));

    public void setItems(List<Item> items) {
        this.items = items != null ? items : new ArrayList<>();
        fireTableDataChanged();
    }

    public Item getItemAt(int row) {
        return items.get(row);
    }

    @Override
    public int getRowCount() { return items.size(); }

    @Override
    public int getColumnCount() { return columns.length; }

    @Override
    public String getColumnName(int column) { return columns[column]; }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Item item = items.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> item.getIdItem();
            case 1 -> item.getKodeItem();
            case 2 -> item.getNamaSeller();
            case 3 -> item.getNamaKategori();
            case 4 -> item.getNamaPlatform();
            case 5 -> item.getNamaRarity();
            case 6 -> item.getNamaItem();
            case 7 -> rupiahFormat.format(item.getHargaDasar());
            case 8 -> item.getStok();
            case 9 -> item.getStatus();
            default -> null;
        };
    }
}
