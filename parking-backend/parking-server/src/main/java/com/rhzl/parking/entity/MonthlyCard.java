package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 月卡（按有效期判断是否免费）
 */
@Data
@TableName("monthly_card")
public class MonthlyCard {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long lotId;
    private String plateNo;
    private LocalDate startDate;
    /** 到期日期（含当天） */
    private LocalDate endDate;
    private Integer months;
    private BigDecimal amount;
    /** 1 有效 0 停用 */
    private Integer status;
    private String remark;
    private LocalDateTime createTime;
}
