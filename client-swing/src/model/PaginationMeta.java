package model;

public class PaginationMeta {
    private int page;
    private int limit;
    private long total_records;
    private int total_pages;

    public int getPage() { return page; }
    public int getLimit() { return limit; }
    public long getTotalRecords() { return total_records; }
    public int getTotalPages() { return total_pages; }
}
