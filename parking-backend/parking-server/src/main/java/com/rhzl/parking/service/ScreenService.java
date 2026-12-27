package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.ScreenStatDTO;
import com.rhzl.parking.common.enums.OrderStatus;
import com.rhzl.parking.common.enums.RecordStatus;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.ParkingOrder;
import com.rhzl.parking.entity.ParkingRecord;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkingOrderMapper;
import com.rhzl.parking.mapper.ParkingRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 大屏数据组装
 */
@Service
@RequiredArgsConstructor
public class ScreenService {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ParkLotMapper lotMapper;
    private final ParkingRecordMapper recordMapper;
    private final ParkingOrderMapper orderMapper;

    public ScreenStatDTO snapshot() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime tomorrowStart = todayStart.plusDays(1);

        List<ParkLot> lots = lotMapper.selectList(Wrappers.<ParkLot>lambdaQuery().orderByAsc(ParkLot::getId));
        List<ScreenStatDTO.LotStat> lotStats = new ArrayList<>();
        int total = 0;
        int free = 0;
        for (ParkLot lot : lots) {
            ScreenStatDTO.LotStat stat = new ScreenStatDTO.LotStat();
            stat.setLotId(lot.getId());
            stat.setLotName(lot.getLotName());
            int lotTotal = lot.getTotalSpace() == null ? 0 : lot.getTotalSpace();
            int lotFree = lot.getFreeSpace() == null ? 0 : lot.getFreeSpace();
            stat.setTotal(lotTotal);
            stat.setFree(lotFree);
            stat.setUsed(Math.max(0, lotTotal - lotFree));
            stat.setStatus(lot.getStatus() != null && lot.getStatus() == 1 ? "营业中" : "停业");
            stat.setUsagePercent(lotTotal == 0 ? 0 : (int) Math.round((lotTotal - lotFree) * 100.0 / lotTotal));
            lotStats.add(stat);
            total += lotTotal;
            free += lotFree;
        }

        ScreenStatDTO dto = new ScreenStatDTO();
        dto.setLots(lotStats);
        dto.setTotalSpace(total);
        dto.setFreeSpace(free);
        dto.setOnSiteCount(recordMapper.selectCount(Wrappers.<ParkingRecord>lambdaQuery()
                .eq(ParkingRecord::getStatus, RecordStatus.ON_SITE.getCode())));
        dto.setTodayEntryCount(recordMapper.selectCount(Wrappers.<ParkingRecord>lambdaQuery()
                .ge(ParkingRecord::getEntryTime, todayStart).lt(ParkingRecord::getEntryTime, tomorrowStart)));
        dto.setTodayExitCount(recordMapper.selectCount(Wrappers.<ParkingRecord>lambdaQuery()
                .eq(ParkingRecord::getStatus, RecordStatus.EXITED.getCode())
                .ge(ParkingRecord::getExitTime, todayStart).lt(ParkingRecord::getExitTime, tomorrowStart)));
        dto.setUnpaidOrderCount(orderMapper.selectCount(Wrappers.<ParkingOrder>lambdaQuery()
                .eq(ParkingOrder::getStatus, OrderStatus.UNPAID.getCode())));
        BigDecimal revenue = orderMapper.sumPaidAmount(todayStart, tomorrowStart);
        dto.setTodayRevenue(revenue == null ? BigDecimal.ZERO : revenue);
        dto.setRecentEvents(recentEvents());
        dto.setEntryByHour(hourly(recordMapper.countEntryByHour(todayStart, tomorrowStart)));
        dto.setExitByHour(hourly(recordMapper.countExitByHour(todayStart, tomorrowStart)));
        dto.setServerTime(LocalDateTime.now());
        return dto;
    }

    /**
     * 把 group by hour 的查询结果摊平成 0-23 点数组
     */
    private List<Integer> hourly(List<Map<String, Object>> rows) {
        Integer[] arr = new Integer[24];
        Arrays.fill(arr, 0);
        for (Map<String, Object> row : rows) {
            Object h = row.get("h");
            Object c = row.get("c");
            if (h == null || c == null) {
                continue;
            }
            int hour = ((Number) h).intValue();
            if (hour >= 0 && hour < 24) {
                arr[hour] = ((Number) c).intValue();
            }
        }
        return Arrays.asList(arr);
    }

    /**
     * 最近 12 条出入场动态
     */
    private List<String> recentEvents() {
        List<ParkingRecord> records = recordMapper.selectList(Wrappers.<ParkingRecord>lambdaQuery()
                .orderByDesc(ParkingRecord::getId)
                .last("limit 10"));
        List<String> events = new ArrayList<>();
        for (ParkingRecord record : records) {
            String time = record.getEntryTime() == null ? "" : record.getEntryTime().format(HM);
            events.add(record.getPlateNo() + " 入场 " + time);
            if (record.getExitTime() != null) {
                events.add(record.getPlateNo() + " 出场 " + record.getExitTime().format(HM));
            }
        }
        return events.size() > 12 ? events.subList(0, 12) : events;
    }
}
