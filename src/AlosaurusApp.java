import java.util.List;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

import com.formdev.flatlaf.intellijthemes.FlatLightFlatIJTheme;

import api.UserApiClient;
import controller.MainController;
import controller.UserController;
import model.Bidder;
import view.MainFrame;
import view.dialog.RoleChooserDialog;
import view.dialog.RoleChooserDialog.SelectedRole;
import view.user.UserFrame;

public class AlosaurusApp {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(new FlatLightFlatIJTheme());
        } catch (Exception ex) {
            System.err.println("Gagal mengatur tema FlatLaf: " + ex.getMessage());
        }

        SwingUtilities.invokeLater(() -> openRoleChooser(null));
    }

    public static void openRoleChooser(JFrame currentFrame) {
        new SwingWorker<List<Bidder>, Void>() {
            @Override
            protected List<Bidder> doInBackground() throws Exception {
                return new UserApiClient().getBidders();
            }

            @Override
            protected void done() {
                List<Bidder> bidders = List.of();
                try {
                    bidders = get();
                } catch (Exception ignored) {
                }

                RoleChooserDialog chooser = new RoleChooserDialog(currentFrame, bidders);
                chooser.setVisible(true);

                if (chooser.getSelectedRole() == SelectedRole.ADMIN) {
                    if (currentFrame != null) currentFrame.dispose();
                    MainFrame adminFrame = new MainFrame();
                    new MainController(adminFrame, () -> openRoleChooser(adminFrame));
                    adminFrame.setVisible(true);
                } else if (chooser.getSelectedRole() == SelectedRole.USER) {
                    Bidder bidder = chooser.getSelectedBidder();
                    if (bidder == null) {
                        JOptionPane.showMessageDialog(currentFrame,
                                "Data bidder belum termuat. Pastikan Apache & MySQL Laragon aktif.",
                                "Perhatian", JOptionPane.WARNING_MESSAGE);
                        if (currentFrame == null) System.exit(0);
                        return;
                    }
                    if (currentFrame != null) currentFrame.dispose();
                    UserFrame userFrame = new UserFrame();
                    new UserController(userFrame, bidder, () -> openRoleChooser(userFrame));
                    userFrame.setVisible(true);
                } else if (currentFrame == null) {
                    System.exit(0);
                }
            }
        }.execute();
    }
}
