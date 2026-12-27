package com.rhzl.parking.api.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 车主端：我的在场车辆信息
 */
@Data
public class MiniRecordDTO {

    private String plateNo;
    private String lotName;
    private String spaceNo;
    private LocalDateTime entryTime;
    private Integer durationMinutes;
    /** 当前预估费用 */
    private BigDecimal estimatedAmount;
    private String orderNo;
    private BigDecimal needPayAmount;
    private boolean onSite;

    /** 月卡到期日，无月卡为空 */
    private java.time.LocalDate cardEndDate;
    /** 是否已开通无感支付 */
    private boolean autoPay;
}
