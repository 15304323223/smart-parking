package com.rhzl.parking.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.rhzl.parking.api.dto.CardCreateDTO;
import com.rhzl.parking.api.dto.MiniRecordDTO;
import com.rhzl.parking.api.dto.PayResult;
import com.rhzl.parking.common.enums.OrderStatus;
import com.rhzl.parking.common.tenant.TenantContext;
import com.rhzl.parking.common.util.PlateUtil;
import com.rhzl.parking.common.util.TokenUtil;
import com.rhzl.parking.entity.AutoPayContract;
import com.rhzl.parking.entity.BillingRule;
import com.rhzl.parking.entity.MonthlyCard;
import com.rhzl.parking.entity.ParkLot;
import com.rhzl.parking.entity.ParkSpace;
import com.rhzl.parking.entity.ParkingOrder;
import com.rhzl.parking.entity.ParkingRecord;
import com.rhzl.parking.mapper.ParkLotMapper;
import com.rhzl.parking.mapper.ParkSpaceMapper;
import com.rhzl.parking.mapper.ParkingOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 车主端（微信小程序）服务
 */
@Service
@RequiredArgsConstructor
public class MiniService {

    private final RecordService recordService;
    private final ParkingOrderMapper orderMapper;
    private final ParkLotMapper lotMapper;
    private final ParkSpaceMapper spaceMapper;
    private final BillingService billingService;
    private final OrderService orderService;
    private final MonthlyCardService cardService;
    private final AutoPayService autoPayService;
    private final LotRouter lotRouter;

    /**
     * 车牌登录：真实项目用 wxCode 换 openid 并绑定手机号，这里简化为车牌即身份
     */
    public String login(String plateNo) {
        String plate = PlateUtil.normalize(plateNo);
        // token 里固化车主所在租户，后续小程序请求不用每次带租户头
        return TokenUtil.create(0L, TenantContext.currentOrDefault(), TenantContext.SCOPE_TENANT);
    }

    /**
     * 我的车辆当前状态
     */
    public MiniRecordDTO myInfo(String plateNo) {
        String plate = PlateUtil.normalize(plateNo);
        MiniRecordDTO dto = new MiniRecordDTO();
        dto.setPlateNo(plate);
        dto.setOnSite(false);

        // 月卡与无感支付状态（车主端首页展示）
        var card = cardService.latestByPlate(plate);
        if (card != null) {
            dto.setCardEndDate(card.getEndDate());
        }
        dto.setAutoPay(autoPayService.isSigned(plate));

        ParkingRecord record = recordService.findOnSite(plate);
        if (record != null) {
            dto.setOnSite(true);
            dto.setEntryTime(record.getEntryTime());
            ParkLot lot = lotMapper.selectById(record.getLotId());
            dto.setLotName(lot == null ? "-" : lot.getLotName());
            ParkSpace space = spaceMapper.selectOne(Wrappers.<ParkSpace>lambdaQuery()
                    .eq(ParkSpace::getLotId, record.getLotId())
                    .eq(ParkSpace::getPlateNo, plate).last("limit 1"));
            dto.setSpaceNo(space == null ? null : space.getSpaceNo());
            long minutes = Math.max(0, Duration.between(record.getEntryTime(), LocalDateTime.now()).toMinutes());
            dto.setDurationMinutes((int) minutes);
            BillingRule rule = billingService.getRule(record.getLotId());
            dto.setEstimatedAmount(billingService.calculate(rule, minutes));
        }

        // 待支付订单（已出场未缴费 / 已生成订单）
        List<ParkingOrder> unpaid = orderMapper.selectList(Wrappers.<ParkingOrder>lambdaQuery()
                .eq(ParkingOrder::getPlateNo, plate)
                .eq(ParkingOrder::getStatus, OrderStatus.UNPAID.getCode())
                .orderByDesc(ParkingOrder::getId)
                .last("limit 1"));
        if (!unpaid.isEmpty()) {
            ParkingOrder order = unpaid.get(0);
            dto.setOrderNo(order.getOrderNo());
            dto.setNeedPayAmount(order.getReceivableAmount());
        }
        return dto;
    }

    /**
     * 我的月卡（最近一张）
     */
    public MonthlyCard myCard(String plateNo) {
        return cardService.latestByPlate(plateNo);
    }

    /**
     * 我的停车记录
     */
    public List<ParkingOrder> myOrders(String plateNo) {
        String plate = PlateUtil.normalize(plateNo);
        return orderMapper.selectList(Wrappers.<ParkingOrder>lambdaQuery()
                .eq(ParkingOrder::getPlateNo, plate)
                .orderByDesc(ParkingOrder::getId)
                .last("limit 20"));
    }

    /**
     * 在线支付（模拟微信支付回调成功）
     */
    public PayResult pay(String orderNo) {
        return orderService.pay(orderNo, "WECHAT_MOCK");
    }

    /**
     * 在线办理月卡（模拟支付成功后生效）
     */
    public MonthlyCard buyCard(String plateNo, int months) {
        ParkLot lot = lotRouter.current();
        Long lotId = lot == null ? null : lot.getId();
        CardCreateDTO dto = new CardCreateDTO();
        dto.setPlateNo(PlateUtil.normalize(plateNo));
        dto.setLotId(lotId);
        dto.setMonths(months);
        dto.setRemark("车主端在线办理");
        return cardService.create(dto);
    }

    /**
     * 开通无感支付
     */
    public AutoPayContract signAutoPay(String plateNo) {
        return autoPayService.sign(PlateUtil.normalize(plateNo), "WECHAT");
    }

    public void cancelAutoPay(String plateNo) {
        autoPayService.cancel(plateNo);
    }

    /**
     * 预估费用（出场前查询）
     */
    public BigDecimal estimate(String plateNo) {
        ParkingRecord record = recordService.findOnSite(PlateUtil.normalize(plateNo));
        if (record == null) {
            return BigDecimal.ZERO;
        }
        long minutes = Math.max(0, Duration.between(record.getEntryTime(), LocalDateTime.now()).toMinutes());
        return billingService.calculate(billingService.getRule(record.getLotId()), minutes);
    }
}
