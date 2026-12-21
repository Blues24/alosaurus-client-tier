package view.tablemodel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javax.swing.table.AbstractTableModel;

public class ReferensiTableModel<T> extends AbstractTableModel {
    private List<T> rows = new ArrayList<>();
    private final String[] columns;
    private final Function<T, Object[]> rowMapper;

    public ReferensiTableModel(String[] columns, Function<T, Object[]> rowMapper) {
        this.columns = columns;
        this.rowMapper = rowMapper;
    }

    public void setRows(List<T> rows) {
        this.rows = rows != null ? rows : new ArrayList<>();
        fireTableDataChanged();
    }

    public T getRowAt(int row) {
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
        Object[] mapped = rowMapper.apply(rows.get(rowIndex));
        return columnIndex < mapped.length ? mapped[columnIndex] : null;
    }
}
