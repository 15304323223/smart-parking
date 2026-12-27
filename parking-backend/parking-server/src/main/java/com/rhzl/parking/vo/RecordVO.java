package com.rhzl.parking.vo;

import com.rhzl.parking.entity.ParkingRecord;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 停车记录视图对象（列表展示用）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RecordVO extends ParkingRecord {

    private String lotName;
    private String spaceNo;
    /** 已停时长（分钟） */
    private Long durationMinutes;
    /** 预估费用（在场时） */
    private java.math.BigDecimal estimatedAmount;
}
