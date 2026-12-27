package com.rhzl.parking.common.result;

import lombok.Data;

/**
 * 分页返回结果
 */
@Data
public class PageResult<T> {

    private long total;
    private long pageNum;
    private long pageSize;
    private java.util.List<T> records;

    public static <T> PageResult<T> of(long total, long pageNum, long pageSize, java.util.List<T> records) {
        PageResult<T> result = new PageResult<>();
        result.setTotal(total);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        result.setRecords(records);
        return result;
    }
}
