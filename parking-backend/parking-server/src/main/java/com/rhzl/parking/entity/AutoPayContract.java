package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 无感支付签约（免密代扣）
 */
@Data
@TableName("auto_pay_contract")
public class AutoPayContract {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String plateNo;
    /** WECHAT / ALIPAY */
    private String channel;
    /** 1 已签约 0 已解约 */
    private Integer status;
    private LocalDateTime signTime;
    private LocalDateTime cancelTime;
    private LocalDateTime createTime;
}
