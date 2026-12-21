package model;

import java.util.List;

public class PageResult<T> {
    private List<T> items;
    private PaginationMeta pagination;

    public List<T> getItems() { return items; }
    public PaginationMeta getPagination() { return pagination; }
}
