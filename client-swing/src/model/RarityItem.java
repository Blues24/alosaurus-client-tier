package model;

public class RarityItem {
    private int id_rarity;
    private String nama_rarity;

    public RarityItem() {
    }

    public RarityItem(int id_rarity, String nama_rarity) {
        this.id_rarity = id_rarity;
        this.nama_rarity = nama_rarity;
    }

    public int getIdRarity() { return id_rarity; }
    public void setIdRarity(int id_rarity) { this.id_rarity = id_rarity; }

    public String getNamaRarity() { return nama_rarity; }
    public void setNamaRarity(String nama_rarity) { this.nama_rarity = nama_rarity; }

    @Override
    public String toString() {
        return nama_rarity != null ? nama_rarity : "";
    }
}
