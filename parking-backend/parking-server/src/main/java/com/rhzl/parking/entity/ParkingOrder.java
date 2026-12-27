package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 停车订单
 */
@Data
@TableName("parking_order")
public class ParkingOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    private Long recordId;
    private Long lotId;
    private String plateNo;
    private LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private Integer durationMinutes;
    private BigDecimal receivableAmount;
    private BigDecimal discountAmount;
    private BigDecimal paidAmount;
    /** 0 待支付 1 已支付 2 已关闭 3 已退款 */
    private Integer status;
    private String payType;
    private LocalDateTime payTime;
    private LocalDateTime createTime;
}
