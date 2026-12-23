package controller;

import api.Modul56ApiClient;
import model.LogReport;
import model.PengaturanSistem;
import worker.LiveDataWorker;
import worker.ReportExportWorker;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class PengaturanReportController {
    private final Modul56ApiClient apiClient;
    private ReportExportWorker activeExport;

    public PengaturanReportController(Modul56ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadPengaturan(Consumer<List<PengaturanSistem>> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(apiClient::getPengaturanSistem, onSuccess, onError).execute();
    }

    public void simpanPengaturan(PengaturanSistem setting, Consumer<PengaturanSistem> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.updatePengaturanSistem(setting), onSuccess, onError).execute();
    }

    public void loadLogReport(int limit, Consumer<List<LogReport>> onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> apiClient.getLogReport(limit), onSuccess, onError).execute();
    }

    public void hapusLogReport(int id, Runnable onSuccess, Consumer<Throwable> onError) {
        new LiveDataWorker<>(() -> {
            apiClient.deleteLogReport(id);
            return Boolean.TRUE;
        }, ok -> {
            if (onSuccess != null) onSuccess.run();
        }, onError).execute();
    }

    public boolean isExporting() {
        return activeExport != null && !activeExport.isDone();
    }

    public void exportLaporan(String jenisLaporan, String dibuatOleh,
                              Consumer<File> onSuccess, Consumer<Throwable> onError) {
        exportLaporan(jenisLaporan, dibuatOleh, null, onSuccess, onError);
    }

    public void exportLaporan(String jenisLaporan, String dibuatOleh,
                              IntConsumer onProgress,
                              Consumer<File> onSuccess, Consumer<Throwable> onError) {
        if (isExporting()) {
            if (onError != null) {
                onError.accept(new IllegalStateException("Proses export sebelumnya masih berjalan."));
            }
            return;
        }
        ReportExportWorker worker = new ReportExportWorker(
                apiClient,
                jenisLaporan,
                dibuatOleh,
                file -> {
                    activeExport = null;
                    if (onSuccess != null) onSuccess.accept(file);
                },
                err -> {
                    activeExport = null;
                    if (onError != null) onError.accept(err);
                });
        if (onProgress != null) {
            worker.addPropertyChangeListener(evt -> {
                if ("progress".equals(evt.getPropertyName()) && evt.getNewValue() instanceof Integer p) {
                    onProgress.accept(p);
                }
            });
        }
        activeExport = worker;
        worker.execute();
    }

    public static int getSettingInt(List<PengaturanSistem> list, String kunci, int defaultValue) {
        if (list == null || kunci == null) return defaultValue;
        for (PengaturanSistem p : list) {
            if (kunci.equals(p.getKunci()) && p.getNilai() != null) {
                try {
                    return Integer.parseInt(p.getNilai().trim());
                } catch (NumberFormatException ignored) {
                    return defaultValue;
                }
            }
        }
        return defaultValue;
    }
}