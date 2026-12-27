package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rhzl.parking.common.enums.RecordStatus;
import com.rhzl.parking.common.result.PageResult;
import com.rhzl.parking.entity.BillingRule;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.ParkSpace;
import com.rhzl.parking.entity.ParkingRecord;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkSpaceMapper;
import com.rhzl.parking.mapper.ParkingRecordMapper;
import com.rhzl.parking.vo.RecordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 停车记录查询
 */
@Service
@RequiredArgsConstructor
public class RecordService {

    private final ParkingRecordMapper recordMapper;
    private final ParkLotMapper lotMapper;
    private final ParkSpaceMapper spaceMapper;
    private final BillingService billingService;

    /**
     * 在场车辆
     */
    public PageResult<RecordVO> onSite(long pageNum, long pageSize, Long lotId, String keyword) {
        LambdaQueryWrapper<ParkingRecord> wrapper = Wrappers.<ParkingRecord>lambdaQuery()
                .eq(ParkingRecord::getStatus, RecordStatus.ON_SITE.getCode())
                .eq(lotId != null, ParkingRecord::getLotId, lotId);
        if (StringUtils.hasText(keyword)) {
            wrapper.like(ParkingRecord::getPlateNo, keyword);
        }
        wrapper.orderByDesc(ParkingRecord::getEntryTime);
        IPage<ParkingRecord> page = recordMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<RecordVO> records = toVO(page.getRecords(), true);
        return PageResult.of(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 历史记录
     */
    public PageResult<RecordVO> history(long pageNum, long pageSize, Long lotId, String keyword) {
        LambdaQueryWrapper<ParkingRecord> wrapper = Wrappers.<ParkingRecord>lambdaQuery()
                .eq(lotId != null, ParkingRecord::getLotId, lotId);
        if (StringUtils.hasText(keyword)) {
            wrapper.like(ParkingRecord::getPlateNo, keyword);
        }
        wrapper.orderByDesc(ParkingRecord::getEntryTime);
        IPage<ParkingRecord> page = recordMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<RecordVO> records = toVO(page.getRecords(), false);
        return PageResult.of(page.getTotal(), page.getCurrent(), page.getSize(), records);
    }

    /**
     * 车主端：查出该车牌的在场记录
     */
    public ParkingRecord findOnSite(String plateNo) {
        return recordMapper.selectOne(Wrappers.<ParkingRecord>lambdaQuery()
                .eq(ParkingRecord::getPlateNo, plateNo)
                .eq(ParkingRecord::getStatus, RecordStatus.ON_SITE.getCode())
                .last("limit 1"));
    }

    private List<RecordVO> toVO(List<ParkingRecord> records, boolean calcFee) {
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> lotIds = records.stream().map(ParkingRecord::getLotId).distinct().toList();
        Map<Long, String> lotNames = lotMapper.selectBatchIds(lotIds).stream()
                .collect(Collectors.toMap(ParkLot::getId, ParkLot::getLotName, (a, b) -> a));
        Map<Long, BillingRule> rules = new HashMap<>();
        List<ParkSpace> spaces = spaceMapper.selectList(Wrappers.<ParkSpace>lambdaQuery()
                .in(ParkSpace::getLotId, lotIds)
                .isNotNull(ParkSpace::getPlateNo));
        Map<String, String> spaceByPlate = spaces.stream()
                .collect(Collectors.toMap(s -> s.getLotId() + ":" + s.getPlateNo(),
                        ParkSpace::getSpaceNo, (a, b) -> a));

        return records.stream().map(record -> {
            RecordVO vo = new RecordVO();
            BeanUtils.copyProperties(record, vo);
            vo.setLotName(lotNames.getOrDefault(record.getLotId(), "-"));
            vo.setSpaceNo(spaceByPlate.get(record.getLotId() + ":" + record.getPlateNo()));
            LocalDateTime end = record.getExitTime() == null ? LocalDateTime.now() : record.getExitTime();
            long minutes = Math.max(0, Duration.between(record.getEntryTime(), end).toMinutes());
            vo.setDurationMinutes(minutes);
            if (calcFee) {
                BillingRule rule = rules.computeIfAbsent(record.getLotId(), billingService::getRule);
                vo.setEstimatedAmount(billingService.calculate(rule, minutes));
            }
            return vo;
        }).toList();
    }
}
