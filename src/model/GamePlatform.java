package model;

public class GamePlatform {
    private int id_platform;
    private String nama_platform;

    public GamePlatform() {
    }

    public GamePlatform(int id_platform, String nama_platform) {
        this.id_platform = id_platform;
        this.nama_platform = nama_platform;
    }

    public int getIdPlatform() { return id_platform; }
    public void setIdPlatform(int id_platform) { this.id_platform = id_platform; }

    public String getNamaPlatform() { return nama_platform; }
    public void setNamaPlatform(String nama_platform) { this.nama_platform = nama_platform; }

    @Override
    public String toString() {
        return nama_platform != null ? nama_platform : "";
    }
}
