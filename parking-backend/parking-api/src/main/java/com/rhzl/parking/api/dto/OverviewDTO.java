package com.rhzl.parking.api.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 运营概览
 */
@Data
public class OverviewDTO {

    private long lotCount;
    private long totalSpace;
    private long freeSpace;
    private long onSiteCount;
    private long todayEntryCount;
    private long todayExitCount;
    private long unpaidOrderCount;
    private BigDecimal todayRevenue;
}
