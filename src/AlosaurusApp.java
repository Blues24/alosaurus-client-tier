import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

import com.formdev.flatlaf.intellijthemes.FlatLightFlatIJTheme;

import api.UserApiClient;
import config.Modul34Config;
import controller.MainController;
import controller.UserController;
import model.Bidder;
import view.MainFrame;
import view.dialog.RoleChooserDialog;
import view.dialog.RoleChooserDialog.SelectedRole;
import view.user.UserFrame;

public class AlosaurusApp {
    private static final AtomicBoolean OPENING_CHOOSER = new AtomicBoolean(false);

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("[ALOSAURUS] Tidak ada display grafis (DISPLAY belum diset / environment headless). "
                    + "Di Wayland, pastikan XWayland aktif dan variabel DISPLAY tersedia.");
            System.exit(1);
        }
        try {
            UIManager.setLookAndFeel(new FlatLightFlatIJTheme());
        } catch (Exception ex) {
            System.err.println("Gagal mengatur tema FlatLaf: " + ex.getMessage());
        }

        SwingUtilities.invokeLater(() -> openRoleChooser(null));
    }

    public static void openRoleChooser(JFrame currentFrame) {
        if (!OPENING_CHOOSER.compareAndSet(false, true)) {
            return;
        }
        try {
            RoleChooserDialog chooser = new RoleChooserDialog(currentFrame);
            SwingWorker<List<Bidder>, Void> loader = new SwingWorker<>() {
                @Override
                protected List<Bidder> doInBackground() throws Exception {
                    return new UserApiClient().getBidders();
                }

                @Override
                protected void done() {
                    if (isCancelled() || !chooser.isDisplayable()) {
                        return;
                    }
                    try {
                        List<Bidder> result = get();
                        chooser.setBidders(result != null ? result : List.of(), null);
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        String err = cause.getMessage() != null && !cause.getMessage().isBlank()
                                ? cause.getMessage()
                                : cause.getClass().getSimpleName();
                        System.err.println("[ALOSAURUS] Gagal memuat daftar bidder dari "
                                + Modul34Config.API_BASE_URL + "/user/bidders: " + err);
                        chooser.setBidders(List.of(), err);
                    }
                }
            };
            loader.execute();
            // Tampilkan dialog dulu agar AWTAutoShutdown tidak mematikan JVM saat menunggu API
            chooser.setVisible(true);
            loader.cancel(true);

            if (chooser.getSelectedRole() == SelectedRole.ADMIN) {
                if (currentFrame != null) currentFrame.dispose();
                MainFrame adminFrame = new MainFrame();
                new MainController(adminFrame, () -> openRoleChooser(adminFrame));
                adminFrame.setVisible(true);
            } else if (chooser.getSelectedRole() == SelectedRole.USER) {
                Bidder bidder = chooser.getSelectedBidder();
                if (bidder == null) {
                    String err = chooser.getLoadError();
                    String detail = err != null ? "\nDetail: " + err : "";
                    JOptionPane.showMessageDialog(currentFrame,
                            "Data bidder belum termuat dari " + Modul34Config.API_BASE_URL
                                    + "/user/bidders.\nPastikan server Go API & MySQL aktif."
                                    + detail,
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
        } catch (Throwable fatal) {
            System.err.println("[ALOSAURUS] Gagal membuka jendela: " + fatal.getMessage());
            fatal.printStackTrace(System.err);
            if (currentFrame == null) System.exit(1);
        } finally {
            OPENING_CHOOSER.set(false);
        }
    }
}
