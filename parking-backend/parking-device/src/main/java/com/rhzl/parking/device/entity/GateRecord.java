package com.rhzl.parking.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开关闸记录
 */
@Data
@TableName("gate_record")
public class GateRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceCode;
    private Long lotId;
    private String plateNo;
    /** 1 入口 2 出口 */
    private Integer direction;
    /** 1 设备上报 2 后台手工 */
    private Integer source;
    /** 0 失败 1 成功 */
    private Integer result;
    private String message;
    private LocalDateTime createTime;
}
