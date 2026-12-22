package com.community.property.common;

/**
     * 分页返回结构：总记录数、当前页、每页条数、列表数据
 */
public record PageResult<T>(long total, long page, long size, java.util.List<T> records) {

    public static <T> PageResult<T> of(com.baomidou.mybatisplus.core.metadata.IPage<T> page) {
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    public static <T> PageResult<T> of(long total, long page, long size, java.util.List<T> records) {
        return new PageResult<>(total, page, size, records);
    }
}
