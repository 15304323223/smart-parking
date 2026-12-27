package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 停车场
 */
@Data
@TableName("park_lot")
public class ParkLot {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属租户（插入时由租户插件自动补齐） */
    private Long tenantId;
    private String lotCode;
    private String lotName;
    private String address;
    private java.math.BigDecimal lng;
    private java.math.BigDecimal lat;
    private Integer totalSpace;
    /** 剩余车位，用条件更新保证不超卖 */
    private Integer freeSpace;
    /** 1 营业 0 停业 */
    private Integer status;
    private String openTime;
    private String closeTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
