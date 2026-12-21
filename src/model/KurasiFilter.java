package model;

public class KurasiFilter {
    private int page = 1;
    private int limit = 100;
    private String search = "";
    private Integer idJalurPenjualan;
    private String statusKurasi;
    private String statusLot;

    public int getPage() { return page; }
    public void setPage(int page) { this.page = Math.max(1, page); }

    public int getLimit() { return limit; }
    public void setLimit(int limit) { this.limit = limit; }

    public String getSearch() { return search; }
    public void setSearch(String search) { this.search = search != null ? search.trim() : ""; }

    public Integer getIdJalurPenjualan() { return idJalurPenjualan; }
    public void setIdJalurPenjualan(Integer idJalurPenjualan) { this.idJalurPenjualan = idJalurPenjualan; }

    public String getStatusKurasi() { return statusKurasi; }
    public void setStatusKurasi(String statusKurasi) { this.statusKurasi = statusKurasi; }

    public String getStatusLot() { return statusLot; }
    public void setStatusLot(String statusLot) { this.statusLot = statusLot; }
}
