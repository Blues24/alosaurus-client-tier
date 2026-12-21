package view.ui;

import java.awt.Component;
import java.awt.FlowLayout;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class BadgeCellRenderer implements TableCellRenderer {
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
            boolean hasFocus, int row, int column) {
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
        wrapper.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        String text = value != null ? value.toString() : "-";
        wrapper.add(StatusBadge.forSemantic(text));
        return wrapper;
    }
}
