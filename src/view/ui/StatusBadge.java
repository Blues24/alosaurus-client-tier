package view.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

public class StatusBadge extends JLabel {
    private Color badgeBg;
    private int arc = 999;

    public StatusBadge(String text, Color bg, Color fg) {
        super(text);
        this.badgeBg = bg;
        setForeground(fg);
        setFont(getFont().deriveFont(Font.BOLD, 11f));
        setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        setOpaque(false);
    }

    public void updateBadge(String text, Color bg, Color fg) {
        setText(text);
        this.badgeBg = bg;
        setForeground(fg);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(badgeBg);
        int r = Math.min(arc, getHeight());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), r, r);
        g2.dispose();
        super.paintComponent(g);
    }

    public static StatusBadge forSemantic(String value) {
        if (value == null) return new StatusBadge("-", ModernColors.BADGE_SLATE_BG, ModernColors.BADGE_SLATE_FG);
        return switch (value) {
            case "Tersedia", "Terverifikasi", "Disetujui", "Siap Tayang", "Aktif" ->
                new StatusBadge(value, ModernColors.BADGE_GREEN_BG, ModernColors.BADGE_GREEN_FG);
            case "Berlangsung", "Terjadwal", "Live Auction" ->
                new StatusBadge(value, ModernColors.BADGE_TEAL_BG, ModernColors.BADGE_TEAL_FG);
            case "Menunggu", "Pending", "Belum Verifikasi", "Direct Flash Sale", "Outbid" ->
                new StatusBadge(value, ModernColors.BADGE_AMBER_BG, ModernColors.BADGE_AMBER_FG);
            case "Habis", "Ditolak", "Batal", "Nonaktif" ->
                new StatusBadge(value, ModernColors.BADGE_RED_BG, ModernColors.BADGE_RED_FG);
            default ->
                new StatusBadge(value, ModernColors.BADGE_BLUE_BG, ModernColors.BADGE_BLUE_FG);
        };
    }
}
