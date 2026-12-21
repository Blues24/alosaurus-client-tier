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

    public RoleChooserDialog(JFrame owner, List<Bidder> bidders) {
        super(owner, "ALOSAURUS — Pilih Mode / Ganti Role", true);
        if (bidders != null) {
            bidders.forEach(bidderCombo::addItem);
        }
        setupUI();
    }

    private void setupUI() {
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

        JButton userBtn = new JButton("Masuk Bidder");
        userBtn.setBackground(ModernColors.PRIMARY);
        userBtn.setForeground(Color.WHITE);
        userBtn.setFont(userBtn.getFont().deriveFont(Font.BOLD));
        userBtn.addActionListener(e -> {
            selectedBidder = (Bidder) bidderCombo.getSelectedItem();
            selectedRole = SelectedRole.USER;
            dispose();
        });

        userCard.add(userInfo, "left, growx");
        userCard.add(userBtn, "right, h 36!");
        userCard.add(new JLabel("Pilih Akun Bidder:"), "span 2, split 2, gaptop 8");
        userCard.add(bidderCombo, "growx");
        add(userCard, "growx");

        pack();
        setMinimumSize(new Dimension(560, 320));
        setLocationRelativeTo(getOwner());
    }

    public SelectedRole getSelectedRole() { return selectedRole; }
    public Bidder getSelectedBidder() { return selectedBidder; }
}
