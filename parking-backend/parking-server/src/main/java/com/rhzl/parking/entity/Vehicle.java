package com.rhzl.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 车辆档案
 */
@Data
@TableName("vehicle")
public class Vehicle {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String plateNo;
    private String plateColor;
    private String ownerName;
    private String phone;
    /** 1 普通 2 月租 3 免费（公务/内部） */
    private Integer vtype;
    /** 1 正常 0 禁用 */
    private Integer status;
    private LocalDateTime createTime;
}
