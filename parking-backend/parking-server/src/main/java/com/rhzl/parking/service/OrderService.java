package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.PayResult;
import com.rhzl.parking.common.enums.OrderStatus;
import com.rhzl.parking.common.enums.RecordStatus;
import com.rhzl.parking.common.exception.BizException;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.ParkingOrder;
import com.rhzl.parking.entity.ParkingRecord;
import com.rhzl.parking.event.VehicleExitEvent;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkSpaceMapper;
import com.rhzl.parking.mapper.ParkingOrderMapper;
import com.rhzl.parking.mapper.ParkingRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单：创建、支付、放行
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final DateTimeFormatter ORDER_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ParkingOrderMapper orderMapper;
    private final ParkingRecordMapper recordMapper;
    private final ParkSpaceMapper spaceMapper;
    private final ParkLotMapper lotMapper;
    private final ApplicationEventPublisher publisher;

    /**
     * 订单分页查询
     */
    public com.rhzl.parking.common.result.PageResult<ParkingOrder> page(long pageNum, long pageSize,
                                                                       String plateNo, Integer status, Long lotId) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ParkingOrder> wrapper =
                Wrappers.<ParkingOrder>lambdaQuery();
        if (org.springframework.util.StringUtils.hasText(plateNo)) {
            wrapper.like(ParkingOrder::getPlateNo, plateNo);
        }
        if (status != null) {
            wrapper.eq(ParkingOrder::getStatus, status);
        }
        if (lotId != null) {
            wrapper.eq(ParkingOrder::getLotId, lotId);
        }
        wrapper.orderByDesc(ParkingOrder::getId);
        var page = orderMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize), wrapper);
        return com.rhzl.parking.common.result.PageResult.of(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords());
    }

    /**
     * 创建停车订单
     */
    @Transactional(rollbackFor = Exception.class)
    public ParkingOrder createOrder(ParkingRecord record, LocalDateTime exitTime, int minutes, BigDecimal amount) {
        ParkingOrder order = new ParkingOrder();
        order.setOrderNo(generateOrderNo());
        order.setRecordId(record.getId());
        order.setLotId(record.getLotId());
        order.setPlateNo(record.getPlateNo());
        order.setEntryTime(record.getEntryTime());
        order.setExitTime(exitTime);
        order.setDurationMinutes(minutes);
        order.setReceivableAmount(amount);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setPaidAmount(BigDecimal.ZERO);
        order.setStatus(OrderStatus.UNPAID.getCode());
        order.setCreateTime(LocalDateTime.now());
        orderMapper.insert(order);

        recordMapper.update(null, Wrappers.<ParkingRecord>lambdaUpdate()
                .eq(ParkingRecord::getId, record.getId())
                .set(ParkingRecord::getOrderNo, order.getOrderNo()));
        return order;
    }

    /**
     * 支付（模拟支付渠道，幂等）
     */
    @Transactional(rollbackFor = Exception.class)
    public PayResult pay(String orderNo, String payType) {
        ParkingOrder order = orderMapper.selectOne(Wrappers.<ParkingOrder>lambdaQuery()
                .eq(ParkingOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException("订单不存在：" + orderNo);
        }
        if (order.getStatus() == OrderStatus.PAID.getCode()) {
            return PayResult.ok(orderNo, order.getPaidAmount(), true, "订单已支付，闸机放行");
        }
        if (order.getStatus() != OrderStatus.UNPAID.getCode()) {
            throw new BizException("订单当前状态不允许支付");
        }

        int updated = orderMapper.update(null, Wrappers.<ParkingOrder>lambdaUpdate()
                .eq(ParkingOrder::getOrderNo, orderNo)
                .eq(ParkingOrder::getStatus, OrderStatus.UNPAID.getCode())
                .set(ParkingOrder::getStatus, OrderStatus.PAID.getCode())
                .set(ParkingOrder::getPaidAmount, order.getReceivableAmount())
                .set(ParkingOrder::getPayType, payType)
                .set(ParkingOrder::getPayTime, LocalDateTime.now()));
        if (updated == 0) {
            // 并发支付，重新判定
            ParkingOrder latest = orderMapper.selectOne(Wrappers.<ParkingOrder>lambdaQuery()
                    .eq(ParkingOrder::getOrderNo, orderNo));
            if (latest != null && latest.getStatus() == OrderStatus.PAID.getCode()) {
                return PayResult.ok(orderNo, latest.getPaidAmount(), true, "订单已支付，闸机放行");
            }
            throw new BizException("订单支付失败，请重试");
        }

        ParkingRecord record = recordMapper.selectById(order.getRecordId());
        if (record != null) {
            release(record, order.getExitTime(), 2);
        }
        return PayResult.ok(orderNo, order.getReceivableAmount(), true, "支付成功，闸机已开");
    }

    /**
     * 免费车辆 / 免费时长内直接放行：不产生订单
     */
    @Transactional(rollbackFor = Exception.class)
    public void freeRelease(ParkingRecord record, LocalDateTime exitTime) {
        release(record, exitTime, 1);
    }

    /**
     * 后台免单放行
     */
    @Transactional(rollbackFor = Exception.class)
    public PayResult adminFreePass(String orderNo) {
        ParkingOrder order = orderMapper.selectOne(Wrappers.<ParkingOrder>lambdaQuery()
                .eq(ParkingOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException("订单不存在");
        }
        if (order.getStatus() == OrderStatus.UNPAID.getCode()) {
            orderMapper.update(null, Wrappers.<ParkingOrder>lambdaUpdate()
                    .eq(ParkingOrder::getId, order.getId())
                    .set(ParkingOrder::getStatus, OrderStatus.PAID.getCode())
                    .set(ParkingOrder::getDiscountAmount, order.getReceivableAmount())
                    .set(ParkingOrder::getPaidAmount, BigDecimal.ZERO)
                    .set(ParkingOrder::getPayType, "FREE")
                    .set(ParkingOrder::getPayTime, LocalDateTime.now()));
        }
        ParkingRecord record = recordMapper.selectById(order.getRecordId());
        if (record != null && record.getStatus() == RecordStatus.ON_SITE.getCode()) {
            release(record, order.getExitTime(), 0);
        }
        return PayResult.ok(orderNo, BigDecimal.ZERO, true, "已免单放行");
    }

    /**
     * 出场放行：更新记录、释放车位、回补余位
     */
    private void release(ParkingRecord record, LocalDateTime exitTime, int payType) {
        recordMapper.update(null, Wrappers.<ParkingRecord>lambdaUpdate()
                .eq(ParkingRecord::getId, record.getId())
                .eq(ParkingRecord::getStatus, RecordStatus.ON_SITE.getCode())
                .set(ParkingRecord::getExitTime, exitTime == null ? LocalDateTime.now() : exitTime)
                .set(ParkingRecord::getStatus, RecordStatus.EXITED.getCode())
                // 置 NULL 后才能再次入场（唯一索引依赖该字段）
                .set(ParkingRecord::getActiveFlag, null));

        int released = spaceMapper.releaseByPlate(record.getLotId(), record.getPlateNo());
        if (released > 0) {
            lotMapper.increaseFreeSpace(record.getLotId());
        }
        ParkLot lot = lotMapper.selectById(record.getLotId());
        publisher.publishEvent(new VehicleExitEvent(record.getPlateNo(),
                lot == null ? null : lot.getLotName(), exitTime));
        log.info("车辆出场放行: 车牌={}, 订单记录={}, 释放车位={}", record.getPlateNo(), record.getId(), released);
    }

    private String generateOrderNo() {
        return "P" + LocalDateTime.now().format(ORDER_NO_FORMAT)
                + ThreadLocalRandom.current().nextInt(1000, 9999);
    }
}
