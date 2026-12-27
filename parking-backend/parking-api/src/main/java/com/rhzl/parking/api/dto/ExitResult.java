package com.rhzl.parking.api.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 出场结果
 */
@Data
public class ExitResult {

    private boolean success;
    /** 是否直接开闸（免费车 / 已支付） */
    private boolean openGate;
    /** 是否需要在车主端支付 */
    private boolean needPay;
    private String plateNo;
    private Long recordId;
    private String orderNo;
    private Integer durationMinutes;
    private BigDecimal amount;
    private LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private String message;

    public static ExitResult free(String plateNo, Long recordId, int minutes, LocalDateTime entryTime,
                                  LocalDateTime exitTime, String message) {
        ExitResult result = new ExitResult();
        result.setSuccess(true);
        result.setOpenGate(true);
        result.setNeedPay(false);
        result.setPlateNo(plateNo);
        result.setRecordId(recordId);
        result.setDurationMinutes(minutes);
        result.setAmount(BigDecimal.ZERO);
        result.setEntryTime(entryTime);
        result.setExitTime(exitTime);
        result.setMessage(message);
        return result;
    }

    public static ExitResult needPay(String plateNo, Long recordId, String orderNo, int minutes,
                                     BigDecimal amount, LocalDateTime entryTime, LocalDateTime exitTime) {
        ExitResult result = new ExitResult();
        result.setSuccess(true);
        result.setOpenGate(false);
        result.setNeedPay(true);
        result.setPlateNo(plateNo);
        result.setRecordId(recordId);
        result.setOrderNo(orderNo);
        result.setDurationMinutes(minutes);
        result.setAmount(amount);
        result.setEntryTime(entryTime);
        result.setExitTime(exitTime);
        result.setMessage("生成待支付订单，请缴费后开闸");
        return result;
    }

    /**
     * 无感支付已完成，直接放行
     */
    public static ExitResult paid(String plateNo, Long recordId, String orderNo, int minutes,
                                  BigDecimal amount, LocalDateTime entryTime, LocalDateTime exitTime,
                                  String message) {
        ExitResult result = needPay(plateNo, recordId, orderNo, minutes, amount, entryTime, exitTime);
        result.setNeedPay(false);
        result.setOpenGate(true);
        result.setMessage(message);
        return result;
    }

    public static ExitResult fail(String plateNo, String message) {
        ExitResult result = new ExitResult();
        result.setSuccess(false);
        result.setOpenGate(false);
        result.setPlateNo(plateNo);
        result.setMessage(message);
        return result;
    }
}
