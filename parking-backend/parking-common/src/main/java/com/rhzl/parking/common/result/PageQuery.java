package com.rhzl.parking.common.result;

import lombok.Data;

/**
 * 通用分页查询入参
 */
@Data
public class PageQuery {

    private long pageNum = 1;
    private long pageSize = 10;

    public long getPageNum() {
        return pageNum <= 0 ? 1 : pageNum;
    }

    public long getPageSize() {
        if (pageSize <= 0) {
            return 10;
        }
        return Math.min(pageSize, 200);
    }
}
