package view;

import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.Duration;
import java.time.Instant;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;

import view.ui.ModernColors;
import view.ui.StatusBadge;

/**
 * Helper styling, renderer tabel, badge semantik, dan komponen form bersama khusus Modul 3 & 4.
 * Memisahkan styling dari panel agar BidderPanel, SesiLelangPanel, dan TransaksiPajakPanel
 * tidak saling bergantung dan tetap selaras dengan desain Modul 1–2.
 */
final class Modul34UiStyle {
    static final Color ALT_ROW_BG = new Color(248, 250, 252);

    private Modul34UiStyle() {}

    static void stylePrimaryButton(JButton btn) {
        btn.setBackground(ModernColors.PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFont(btn.getFont().deriveFont(Font.BOLD, 12.5f));
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    static void styleOutlineButton(JButton btn) {
        btn.setBackground(Color.WHITE);
        btn.setForeground(ModernColors.TEXT_DARK);
        btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    static void styleDangerButton(JButton btn) {
        btn.setBackground(Color.WHITE);
        btn.setForeground(ModernColors.BADGE_RED_FG);
        btn.setFont(btn.getFont().deriveFont(Font.PLAIN, 12f));
        btn.putClientProperty("JButton.buttonType", "roundRect");
    }

    static void styleBaseTable(JTable table, int rowHeight) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(rowHeight);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ModernColors.BORDER_LIGHT);
        table.setBackground(Color.WHITE);
        table.getTableHeader().setFont(table.getTableHeader().getFont().deriveFont(Font.BOLD, 11f));
        table.getTableHeader().setForeground(ModernColors.TEXT_MUTED);
        table.getTableHeader().setBackground(ALT_ROW_BG);
        table.setFillsViewportHeight(true);
    }

    static void addFormRow(JPanel panel, String labelText, JComponent field) {
        JLabel label = new JLabel(labelText);
        label.setForeground(ModernColors.TEXT_DARK);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 12f));
        label.setLabelFor(field);
        panel.add(label);
        panel.add(field, "growx");
    }

    static void addKvRow(JPanel panel, String labelText, JLabel valueLbl, boolean emphasize, boolean accent) {
        JLabel key = new JLabel(labelText);
        key.setFont(key.getFont().deriveFont(emphasize ? Font.BOLD : Font.PLAIN, emphasize ? 12f : 11.5f));
        key.setForeground(emphasize ? ModernColors.TEXT_DARK : ModernColors.TEXT_MUTED);
        valueLbl.setFont(new Font(Font.MONOSPACED, emphasize || accent ? Font.BOLD : Font.PLAIN, emphasize ? 13 : 12));
        valueLbl.setForeground(accent ? ModernColors.PRIMARY : (emphasize ? ModernColors.BADGE_GREEN_FG : ModernColors.TEXT_DARK));
        panel.add(key);
        panel.add(valueLbl, "right");
    }

    static void wireDialogKeys(JDialog dialog, JButton defaultButton) {
        dialog.getRootPane().setDefaultButton(defaultButton);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    static Color getBadgeBg(String value) {
        String norm = value != null ? value.trim().toLowerCase() : "";
        return switch (norm) {
            case "aktif", "selesai", "lunas", "diserahkan", "terverifikasi", "disetujui" ->
                ModernColors.BADGE_GREEN_BG;
            case "berlangsung", "live", "terjadwal", "operator", "admin" ->
                ModernColors.BADGE_TEAL_BG;
            case "menunggu", "pending", "menunggu pembayaran", "diproses", "proses" ->
                ModernColors.BADGE_AMBER_BG;
            case "dibatalkan", "batal", "nonaktif", "dibekukan", "gagal", "ditolak", "expired" ->
                ModernColors.BADGE_RED_BG;
            case "bidder" ->
                ModernColors.BADGE_BLUE_BG;
            default ->
                ModernColors.BADGE_SLATE_BG;
        };
    }

    static Color getBadgeFg(String value) {
        String norm = value != null ? value.trim().toLowerCase() : "";
        return switch (norm) {
            case "aktif", "selesai", "lunas", "diserahkan", "terverifikasi", "disetujui" ->
                ModernColors.BADGE_GREEN_FG;
            case "berlangsung", "live", "terjadwal", "operator", "admin" ->
                ModernColors.BADGE_TEAL_FG;
            case "menunggu", "pending", "menunggu pembayaran", "diproses", "proses" ->
                ModernColors.BADGE_AMBER_FG;
            case "dibatalkan", "batal", "nonaktif", "dibekukan", "gagal", "ditolak", "expired" ->
                ModernColors.BADGE_RED_FG;
            case "bidder" ->
                ModernColors.BADGE_BLUE_FG;
            default ->
                ModernColors.BADGE_SLATE_FG;
        };
    }

    static StatusBadge createBadge(String value) {
        if (value == null || value.isBlank()) {
            return new StatusBadge("-", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
        }
        return new StatusBadge(value, getBadgeBg(value), getBadgeFg(value));
    }

    static String formatCountdown(Instant endTime) {
        if (endTime == null) return "-";
        long secs = Duration.between(Instant.now(), endTime).getSeconds();
        if (secs <= 0) return "Berakhir";
        long days = secs / 86400;
        long hrs = (secs % 86400) / 3600;
        long mins = (secs % 3600) / 60;
        long s = secs % 60;
        if (days > 0) {
            return String.format("%dh %02d:%02d:%02d", days, hrs, mins, s);
        }
        return String.format("%02d:%02d:%02d", hrs, mins, s);
    }

    static final class BadgeRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
            Color rowBg = (row % 2 == 1) ? ALT_ROW_BG : Color.WHITE;
            wrapper.setBackground(isSelected ? table.getSelectionBackground() : rowBg);
            wrapper.add(createBadge(value != null ? value.toString() : "-"));
            return wrapper;
        }
    }

    static final class StripedRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final boolean mono;
        private final boolean accentPrimary;

        StripedRenderer(int align, boolean mono, boolean accentPrimary) {
            this.mono = mono;
            this.accentPrimary = accentPrimary;
            setHorizontalAlignment(align);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            Color rowBg = (row % 2 == 1) ? ALT_ROW_BG : Color.WHITE;
            lbl.setBackground(isSelected ? table.getSelectionBackground() : rowBg);
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (mono) {
                lbl.setFont(new Font(Font.MONOSPACED, accentPrimary ? Font.BOLD : Font.PLAIN, 12));
            }
            if (!isSelected) {
                lbl.setForeground(accentPrimary ? ModernColors.PRIMARY : ModernColors.TEXT_DARK);
            }
            return lbl;
        }
    }

    static final class StripedBoldRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            Color rowBg = (row % 2 == 1) ? ALT_ROW_BG : Color.WHITE;
            lbl.setBackground(isSelected ? table.getSelectionBackground() : rowBg);
            lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12.5f));
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                lbl.setForeground(ModernColors.TEXT_DARK);
            }
            return lbl;
        }
    }
}
