package controller;

import api.Modul56ApiClient;
import model.LogReport;
import model.PengaturanSistem;
import worker.LiveDataWorker;
import worker.ReportExportWorker;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;

public class PengaturanReportController {
    private final Modul56ApiClient apiClient;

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

    public void exportLaporan(String jenisLaporan, String dibuatOleh,
                              Consumer<File> onSuccess, Consumer<Throwable> onError) {
        new ReportExportWorker(apiClient, jenisLaporan, dibuatOleh, onSuccess, onError).execute();
    }
}