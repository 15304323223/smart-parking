package com.rhzl.parking.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.EntryCommand;
import com.rhzl.parking.api.dto.EntryResult;
import com.rhzl.parking.api.dto.ExitCommand;
import com.rhzl.parking.api.dto.ExitResult;
import com.rhzl.parking.api.service.ParkingGatewayService;
import com.rhzl.parking.common.enums.RecordStatus;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.common.util.PlateUtil;
import com.rhzl.parking.entity.BillingRule;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.ParkSpace;
import com.rhzl.parking.entity.ParkingRecord;
import com.rhzl.parking.entity.Vehicle;
import com.rhzl.parking.event.VehicleEntryEvent;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkSpaceMapper;
import com.rhzl.parking.mapper.ParkingRecordMapper;
import com.rhzl.parking.mapper.VehicleMapper;
import com.rhzl.parking.service.AutoPayService;
import com.rhzl.parking.service.LotRouter;
import com.rhzl.parking.service.BillingService;
import com.rhzl.parking.service.MonthlyCardService;
import com.rhzl.parking.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 停车业务网关实现：入场的幂等、车位并发、计费、订单都在这里收口
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParkingGatewayServiceImpl implements ParkingGatewayService {

    private final ParkLotMapper lotMapper;
    private final ParkSpaceMapper spaceMapper;
    private final ParkingRecordMapper recordMapper;
    private final VehicleMapper vehicleMapper;
    private final BillingService billingService;
    private final OrderService orderService;
    private final MonthlyCardService monthlyCardService;
    private final AutoPayService autoPayService;
    private final ApplicationEventPublisher publisher;
    private final LotRouter lotRouter;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EntryResult entry(EntryCommand command) {
        String plate = PlateUtil.normalize(command.getPlateNo());
        if (plate == null || plate.isEmpty()) {
            return EntryResult.reject(command.getPlateNo(), "车牌号为空");
        }
        ParkLot lot = getLot(command.getLotCode());
        if (lot == null) {
            return EntryResult.reject(plate, "车场不存在：" + command.getLotCode());
        }
        if (lot.getStatus() != null && lot.getStatus() == 0) {
            return EntryResult.reject(plate, "车场已停业，禁止入场");
        }

        // 幂等：同一车牌已有在场记录，直接放行
        ParkingRecord onSite = recordMapper.selectOne(Wrappers.<ParkingRecord>lambdaQuery()
                .eq(ParkingRecord::getPlateNo, plate)
                .eq(ParkingRecord::getStatus, RecordStatus.ON_SITE.getCode())
                .last("limit 1"));
        if (onSite != null) {
            return EntryResult.ok(plate, onSite.getId(), null, onSite.getEntryTime(), "车辆已在场，直接放行");
        }

        // 分配空闲车位
        List<ParkSpace> freeSpaces = spaceMapper.selectList(Wrappers.<ParkSpace>lambdaQuery()
                .eq(ParkSpace::getLotId, lot.getId())
                .eq(ParkSpace::getStatus, 0)
                .orderByAsc(ParkSpace::getSpaceNo)
                .last("limit 1"));
        if (freeSpaces.isEmpty()) {
            return EntryResult.reject(plate, "车位已满");
        }
        ParkSpace space = freeSpaces.get(0);
        if (spaceMapper.occupy(space.getId(), plate) == 0) {
            throw new BizException("车位被并发占用，请重试");
        }
        if (lotMapper.decreaseFreeSpace(lot.getId()) == 0) {
            throw new BizException("余位不足，请重试");
        }

        ParkingRecord record = new ParkingRecord();
        record.setLotId(lot.getId());
        record.setPlateNo(plate);
        record.setEntryTime(LocalDateTime.now());
        record.setEntryChannel(command.getDeviceCode() == null ? "SIMULATOR" : command.getDeviceCode());
        record.setStatus(RecordStatus.ON_SITE.getCode());
        record.setActiveFlag(1);
        record.setCreateTime(LocalDateTime.now());
        try {
            recordMapper.insert(record);
        } catch (DuplicateKeyException e) {
            // 唯一索引 (plate_no, active_flag) 兜底并发重复入场
            throw new BizException("该车辆正在入场，请勿重复上报");
        }

        publisher.publishEvent(new VehicleEntryEvent(plate, lot.getLotName(), space.getSpaceNo(), record.getEntryTime()));
        log.info("车辆入场: 车牌={}, 车场={}, 车位={}", plate, lot.getLotName(), space.getSpaceNo());
        boolean monthly = monthlyCardService.isValid(plate, lot.getId());
        String message = monthly ? "月卡车辆，入场成功，闸机已开" : "入场成功，闸机已开";
        return EntryResult.ok(plate, record.getId(), space.getSpaceNo(), record.getEntryTime(), message);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExitResult exit(ExitCommand command) {
        String plate = PlateUtil.normalize(command.getPlateNo());
        if (plate == null || plate.isEmpty()) {
            return ExitResult.fail(command.getPlateNo(), "车牌号为空");
        }
        ParkLot lot = getLot(command.getLotCode());
        if (lot == null) {
            return ExitResult.fail(plate, "车场不存在：" + command.getLotCode());
        }

        ParkingRecord record = recordMapper.selectOne(Wrappers.<ParkingRecord>lambdaQuery()
                .eq(ParkingRecord::getPlateNo, plate)
                .eq(ParkingRecord::getStatus, RecordStatus.ON_SITE.getCode())
                .last("limit 1"));
        if (record == null) {
            return ExitResult.fail(plate, "该车牌无在场记录");
        }

        LocalDateTime exitTime = LocalDateTime.now();
        int minutes = (int) Math.max(0, Duration.between(record.getEntryTime(), exitTime).toMinutes());

        // 免费判定优先级：月卡（有效期内）> 免费车（公务/内部）
        boolean freeCard = monthlyCardService.isValid(plate, lot.getId());
        Vehicle vehicle = vehicleMapper.selectOne(Wrappers.<Vehicle>lambdaQuery()
                .eq(Vehicle::getPlateNo, plate).last("limit 1"));
        boolean freeVehicle = vehicle != null && vehicle.getVtype() != null && vehicle.getVtype() == 3;

        BillingRule rule = billingService.getRule(lot.getId());
        BigDecimal amount = (freeCard || freeVehicle) ? BigDecimal.ZERO : billingService.calculate(rule, minutes);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            orderService.freeRelease(record, exitTime);
            String msg = freeCard ? "月卡有效，直接放行" : (freeVehicle ? "内部免费车辆，直接放行" : "免费时长内，直接放行");
            return ExitResult.free(plate, record.getId(), minutes, record.getEntryTime(), exitTime, msg);
        }

        var order = orderService.createOrder(record, exitTime, minutes, amount);

        // 无感支付：已签约则自动扣款并直接放行
        if (autoPayService.isSigned(plate)) {
            orderService.pay(order.getOrderNo(), "AUTO_PAY");
            return ExitResult.paid(plate, record.getId(), order.getOrderNo(), minutes, amount,
                    record.getEntryTime(), exitTime,
                    "无感支付成功，扣款 ¥" + amount + "，闸机已开");
        }

        return ExitResult.needPay(plate, record.getId(), order.getOrderNo(), minutes, amount,
                record.getEntryTime(), exitTime);
    }

    @Override
    public Long resolveLotId(String lotCode) {
        ParkLot lot = lotRouter.find(lotCode);
        return lot == null ? null : lot.getId();
    }

    /**
     * 车场编码是租户内的业务主键，先跨租户找到车场，再绑定上下文，后续查询都在该租户内
     */
    private ParkLot getLot(String lotCode) {
        return lotRouter.bind(lotCode);
    }
}
