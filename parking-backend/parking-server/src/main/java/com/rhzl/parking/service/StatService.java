package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.OverviewDTO;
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
import java.util.List;

/**
 * 运营统计
 */
@Service
@RequiredArgsConstructor
public class StatService {

    private final ParkLotMapper lotMapper;
    private final ParkingRecordMapper recordMapper;
    private final ParkingOrderMapper orderMapper;

    public OverviewDTO overview() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime tomorrowStart = todayStart.plusDays(1);

        List<ParkLot> lots = lotMapper.selectList(null);
        OverviewDTO dto = new OverviewDTO();
        dto.setLotCount(lots.size());
        dto.setTotalSpace(lots.stream().mapToLong(l -> l.getTotalSpace() == null ? 0 : l.getTotalSpace()).sum());
        dto.setFreeSpace(lots.stream().mapToLong(l -> l.getFreeSpace() == null ? 0 : l.getFreeSpace()).sum());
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
        return dto;
    }
}
