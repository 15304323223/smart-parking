package com.rhzl.parking.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 设备（相机 / 道闸）
 */
@Data
@TableName("device")
public class Device {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceCode;
    private String deviceName;
    private Long lotId;
    /** 1 入口 2 出口 */
    private Integer direction;
    /** 1 相机 2 道闸 */
    private Integer dtype;
    private Integer status;
    private LocalDateTime lastHeartbeat;
}
