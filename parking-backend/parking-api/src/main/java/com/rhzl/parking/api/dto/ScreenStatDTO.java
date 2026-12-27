package com.rhzl.parking.api.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 大屏实时数据（WebSocket 推送 / 轮询兜底）
 */
@Data
public class ScreenStatDTO {

    private List<LotStat> lots;
    private long onSiteCount;
    private long totalSpace;
    private long freeSpace;
    private long todayEntryCount;
    private long todayExitCount;
    private long unpaidOrderCount;
    private BigDecimal todayRevenue;
    /** 最近出入场动态 */
    private List<String> recentEvents;
    private LocalDateTime serverTime;

    /** 今日 0-23 点每小时入场车次 */
    private List<Integer> entryByHour;
    /** 今日 0-23 点每小时出场车次 */
    private List<Integer> exitByHour;

    @Data
    public static class LotStat {
        private Long lotId;
        private String lotName;
        private int total;
        private int free;
        private int used;
        private String status;
        private int usagePercent;
    }
}
