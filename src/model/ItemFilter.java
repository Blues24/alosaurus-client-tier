package model;

public class ItemFilter {
    private int page = 1;
    private int limit = 24;
    private String search = "";
    private Integer idKategori;
    private Integer idPlatform;
    private Integer idRarity;
    private String status;

    public int getPage() { return page; }
    public void setPage(int page) { this.page = Math.max(1, page); }

    public int getLimit() { return limit; }
    public void setLimit(int limit) { this.limit = limit; }

    public String getSearch() { return search; }
    public void setSearch(String search) { this.search = search != null ? search.trim() : ""; }

    public Integer getIdKategori() { return idKategori; }
    public void setIdKategori(Integer idKategori) { this.idKategori = idKategori; }

    public Integer getIdPlatform() { return idPlatform; }
    public void setIdPlatform(Integer idPlatform) { this.idPlatform = idPlatform; }

    public Integer getIdRarity() { return idRarity; }
    public void setIdRarity(Integer idRarity) { this.idRarity = idRarity; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
