package view.dialog;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import model.Bidder;
import net.miginfocom.swing.MigLayout;
import view.ui.ModernColors;
import view.ui.RoundedPanel;

public class RoleChooserDialog extends JDialog {
    public enum SelectedRole {
        NONE, ADMIN, USER
    }

    private SelectedRole selectedRole = SelectedRole.NONE;
    private Bidder selectedBidder;
    private final JComboBox<Bidder> bidderCombo = new JComboBox<>();
    private final JButton userBtn = new JButton("Masuk Bidder");
    private final JPanel bidderArea = new JPanel(new MigLayout("insets 0, fillx", "[][grow, fill]"));
    private String loadError;

    public RoleChooserDialog(JFrame owner) {
        this(owner, null, null, true);
    }

    public RoleChooserDialog(JFrame owner, List<Bidder> bidders) {
        this(owner, bidders, null, false);
    }

    public RoleChooserDialog(JFrame owner, List<Bidder> bidders, String loadError) {
        this(owner, bidders, loadError, false);
    }

    private RoleChooserDialog(JFrame owner, List<Bidder> bidders, String loadError, boolean loading) {
        super(owner, "ALOSAURUS — Pilih Mode / Ganti Role", true);
        setupUI(bidders, loadError, loading);
    }

    private void setupUI(List<Bidder> bidders, String loadError, boolean loading) {
        getContentPane().setBackground(ModernColors.CANVAS_BG);
        setLayout(new MigLayout("fill, insets 22, wrap 1", "[grow, fill]", "[]6[]16[]12[]"));

        JLabel title = new JLabel("Pilih Peran Sesi ALOSAURUS");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(ModernColors.TEXT_DARK);
        add(title);

        JLabel sub = new JLabel("Anda dapat berpindah antara Admin (Modul 1 & 2) dan User/Bidder kapan saja.");
        sub.setForeground(ModernColors.TEXT_MUTED);
        add(sub);

        // Card Admin
        RoundedPanel adminCard = new RoundedPanel(new MigLayout("fillx, insets 14", "[grow][]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 12);
        JPanel adminInfo = new JPanel(new MigLayout("insets 0, wrap 1"));
        adminInfo.setOpaque(false);
        JLabel aTitle = new JLabel("Admin / Operator (Hasbi - 2503025)");
        aTitle.setFont(aTitle.getFont().deriveFont(Font.BOLD, 14f));
        JLabel aSub = new JLabel("Modul 1 & 2: Master Referensi, Katalog 500k, Seller & Kurasi Lot");
        aSub.setForeground(ModernColors.TEXT_MUTED);
        adminInfo.add(aTitle);
        adminInfo.add(aSub);

        JButton adminBtn = new JButton("Masuk Admin");
        adminBtn.setBackground(ModernColors.SIDEBAR_BG);
        adminBtn.setForeground(Color.WHITE);
        adminBtn.setFont(adminBtn.getFont().deriveFont(Font.BOLD));
        adminBtn.addActionListener(e -> {
            selectedRole = SelectedRole.ADMIN;
            dispose();
        });
        adminCard.add(adminInfo, "left, growx");
        adminCard.add(adminBtn, "right, h 36!");
        add(adminCard, "growx");

        // Card User / Bidder
        RoundedPanel userCard = new RoundedPanel(new MigLayout("fillx, insets 14, wrap 2", "[grow][]"),
                Color.WHITE, ModernColors.BORDER_LIGHT, 12);
        JPanel userInfo = new JPanel(new MigLayout("insets 0, wrap 1"));
        userInfo.setOpaque(false);
        JLabel uTitle = new JLabel("User / Bidder Portal");
        uTitle.setFont(uTitle.getFont().deriveFont(Font.BOLD, 14f));
        JLabel uSub = new JLabel("Katalog Lot, Live Auction Room, Flash Sale, Top-Up & Mutasi Escrow");
        uSub.setForeground(ModernColors.TEXT_MUTED);
        userInfo.add(uTitle);
        userInfo.add(uSub);

        userBtn.setBackground(ModernColors.PRIMARY);
        userBtn.setForeground(Color.WHITE);
        userBtn.setFont(userBtn.getFont().deriveFont(Font.BOLD));
        userBtn.addActionListener(e -> {
            Bidder chosen = (Bidder) bidderCombo.getSelectedItem();
            if (chosen == null) {
                return;
            }
            selectedBidder = chosen;
            selectedRole = SelectedRole.USER;
            dispose();
        });

        userCard.add(userInfo, "left, growx");
        userCard.add(userBtn, "right, h 36!");

        bidderArea.setOpaque(false);
        userCard.add(bidderArea, "span 2, growx, gaptop 8");
        renderBidderState(bidders, loadError, loading);
        add(userCard, "growx");

        pack();
        setMinimumSize(new Dimension(560, 320));
        setLocationRelativeTo(getOwner());
    }

    public void setBidders(List<Bidder> bidders, String loadError) {
        renderBidderState(bidders, loadError, false);
    }

    private void renderBidderState(List<Bidder> bidders, String loadError, boolean loading) {
        this.loadError = loadError;
        bidderArea.removeAll();
        bidderCombo.removeAllItems();
        if (loading) {
            userBtn.setEnabled(false);
            userBtn.setToolTipText(null);
            JLabel loadingLabel = new JLabel("Memuat daftar bidder...");
            loadingLabel.setFont(loadingLabel.getFont().deriveFont(Font.PLAIN, 11.5f));
            loadingLabel.setForeground(ModernColors.TEXT_MUTED);
            bidderArea.add(loadingLabel, "span 2");
        } else if (bidders != null && !bidders.isEmpty()) {
            bidders.forEach(bidderCombo::addItem);
            userBtn.setEnabled(true);
            userBtn.setToolTipText(null);
            bidderArea.add(new JLabel("Pilih Akun Bidder:"));
            bidderArea.add(bidderCombo, "growx");
        } else {
            userBtn.setEnabled(false);
            String fullHint = loadError != null && !loadError.isBlank()
                    ? "Daftar bidder gagal dimuat (" + loadError + "). Pastikan server aktif."
                    : "Daftar bidder kosong dari server. Pastikan data bidder tersedia.";
            String displayHint = fullHint.length() > 95 ? fullHint.substring(0, 92) + "..." : fullHint;
            JLabel warnLabel = new JLabel(displayHint);
            warnLabel.setToolTipText(fullHint);
            userBtn.setToolTipText(fullHint);
            warnLabel.setFont(warnLabel.getFont().deriveFont(Font.PLAIN, 11.5f));
            warnLabel.setForeground(ModernColors.BADGE_AMBER_FG);
            bidderArea.add(warnLabel, "span 2");
        }
        bidderArea.revalidate();
        bidderArea.repaint();
    }

    public SelectedRole getSelectedRole() { return selectedRole; }
    public Bidder getSelectedBidder() { return selectedBidder; }
    public String getLoadError() { return loadError; }
}
