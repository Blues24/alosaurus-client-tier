package view.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.JPanel;

public class RoundedPanel extends JPanel {
    private int arc = 14;
    private Color borderColor;

    public RoundedPanel(LayoutManager layout, Color bgColor, Color borderColor, int arc) {
        super(layout);
        this.borderColor = borderColor;
        this.arc = arc;
        setBackground(bgColor);
        setOpaque(false);
    }

    public RoundedPanel(Color bgColor, Color borderColor, int arc) {
        this.borderColor = borderColor;
        this.arc = arc;
        setBackground(bgColor);
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
