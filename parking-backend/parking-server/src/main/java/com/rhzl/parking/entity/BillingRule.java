package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 计费规则
 */
@Data
@TableName("billing_rule")
public class BillingRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long lotId;
    /** 免费分钟数 */
    private Integer freeMinutes;
    /** 首段分钟数 */
    private Integer baseMinutes;
    /** 首段价格 */
    private BigDecimal basePrice;
    /** 续费单位分钟数 */
    private Integer extraUnitMinutes;
    /** 每个续费单位价格 */
    private BigDecimal extraUnitPrice;
    /** 每 24 小时封顶 */
    private BigDecimal dailyCap;
    private Integer enabled;
    private LocalDateTime createTime;
}
